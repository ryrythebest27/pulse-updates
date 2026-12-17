using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Runtime.InteropServices;
using System.Text;
using System.Threading;
using System.Threading.Tasks;
using System.Web.Script.Serialization;
using System.Windows.Forms;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace Pulse.PhoneWeb {
    internal sealed class PhoneWebHost:Form {
        private readonly string app,profile;
        private bool fullWebsite;private string desktopUserAgent;private string requestedPage="";private ulong pageNavigationId;private bool requestedPageReady;private long pageGesture=-1;
        private readonly WebUpload upload=new WebUpload();private readonly PhotoSelection photo=new PhotoSelection();private Func<Task<string>> photoSelector=null;private long documentEpoch,lastGesture=-1;
        private readonly int lifetime;
        private readonly WebView2 web=new WebView2();
        private readonly Queue<WebCommand> commands=new Queue<WebCommand>();
        private readonly Queue<byte[]> statuses=new Queue<byte[]>();
        private readonly object outputLock=new object();
        private readonly System.Windows.Forms.Timer timer=new System.Windows.Forms.Timer();
        private readonly Stopwatch captureClock=Stopwatch.StartNew();
        private readonly WebCaptureBudget captureBudget=new WebCaptureBudget();
        private readonly JavaScriptSerializer json=new JavaScriptSerializer{MaxJsonLength=WebPolicy.MaxCommand,RecursionLimit=4};
        private byte[] latest;
        private bool stopped,ready,busy,imageWriting;
        private bool fastScreenshot=true,closing,ackRunner,audible;
        private readonly WebStreamState stream=new WebStreamState();
        private readonly Queue<int> acknowledgments=new Queue<int>();
        private CoreWebView2DevToolsProtocolEventReceiver streamEvents;
        private string lastState="loading",lastCode="starting-browser";private long lastStatus,nextOutput;
        private long lastInput=DateTime.UtcNow.Ticks;
        private DateTime started=DateTime.UtcNow;
        private CoreWebView2Environment environment;
        private const int WS_EX_NOACTIVATE=0x08000000,WS_EX_TOOLWINDOW=0x00000080;
        [DllImport("user32.dll")] private static extern bool SetProcessDPIAware();
        protected override bool ShowWithoutActivation{get{return true;}}
        protected override CreateParams CreateParams{get{var p=base.CreateParams;p.ExStyle|=WS_EX_NOACTIVATE|WS_EX_TOOLWINDOW;return p;}}
        private PhoneWebHost(string app,string profile,int lifetime){
            this.app=app;this.profile=profile;this.lifetime=lifetime;
            AutoScaleMode=AutoScaleMode.None;FormBorderStyle=FormBorderStyle.None;ClientSize=new Size(WebPolicy.Width,WebPolicy.Height);StartPosition=FormStartPosition.Manual;Location=new Point(-32000,-32000);ShowInTaskbar=false;Text="Pulse phone web";
            web.Dock=DockStyle.Fill;web.DefaultBackgroundColor=Color.FromArgb(255,22,29,36);Controls.Add(web);
            timer.Interval=10;timer.Tick+=Tick;
            Shown+=async delegate{new Thread(Writer){IsBackground=true,Name="Pulse web output"}.Start();new Thread(Reader){IsBackground=true,Name="Pulse web input"}.Start();timer.Start();await Initialize();};
            FormClosing+=delegate(object sender,FormClosingEventArgs e){if(!closing){e.Cancel=true;RequestClose();return;}stopped=true;stream.Close(false);UnsubscribeStream();timer.Stop();try{web.Dispose();}catch{}lock(outputLock){latest=null;Monitor.PulseAll(outputLock);}};
        }
        [STAThread] public static int Main(string[] args){
            try{
                if(args.Length!=3)throw new InvalidDataException("Expected app, isolated profile and lifetime");string app=args[0];WebPolicy.Home(app);int seconds;if(!int.TryParse(args[2],out seconds)||seconds<0||seconds>300)throw new InvalidDataException("Lifetime");string profile=WebPolicy.Profile(args[1],app);
                SetProcessDPIAware();Application.EnableVisualStyles();Application.SetCompatibleTextRenderingDefault(false);Application.Run(new PhoneWebHost(app,profile,seconds));return 0;
            }catch(Exception failure){try{WebWire.Write(Console.OpenStandardOutput(),2,Encoding.UTF8.GetBytes("{\"state\":\"error\",\"code\":\""+FailureCode("startup",failure)+"\"}"));}catch{}return 1;}
        }
        private static string FailureCode(string stage,Exception error){
            for(int i=0;i<5&&error.InnerException!=null;i++)error=error.InnerException;
            string code=stage+"-"+error.GetType().Name.ToLowerInvariant()+"-"+unchecked((uint)error.HResult).ToString("x8");
            return code.Length>64?code.Substring(0,64):code;
        }
        private static bool NavigationCanceled(bool success,CoreWebView2WebErrorStatus status){return !success&&status==CoreWebView2WebErrorStatus.OperationCanceled;}
        private async Task Initialize(){
            try{
                var options=new CoreWebView2EnvironmentOptions();options.AllowSingleSignOnUsingOSPrimaryAccount=false;
                environment=await CoreWebView2Environment.CreateAsync(null,profile,options);await web.EnsureCoreWebView2Async(environment);
                web.ZoomFactor=WebPolicy.ZoomFor(app);
                var core=web.CoreWebView2;var settings=core.Settings;desktopUserAgent=settings.UserAgent;
                settings.AreHostObjectsAllowed=false;settings.IsWebMessageEnabled=false;settings.AreDevToolsEnabled=false;settings.AreDefaultContextMenusEnabled=false;settings.AreBrowserAcceleratorKeysEnabled=false;settings.IsStatusBarEnabled=false;settings.AreDefaultScriptDialogsEnabled=false;settings.IsPasswordAutosaveEnabled=false;settings.IsGeneralAutofillEnabled=false;
                core.IsMuted=true;
                if(app=="tiktok")await core.AddScriptToExecuteOnDocumentCreatedAsync(TikTokAudioBridgeScript);
                core.ScreenCaptureStarting+=delegate(object sender,CoreWebView2ScreenCaptureStartingEventArgs e){e.Cancel=true;e.Handled=true;Status("blocked","screen-capture-disabled");};
                core.PermissionRequested+=delegate(object sender,CoreWebView2PermissionRequestedEventArgs e){e.State=WebPolicy.AllowPermission(app,core.Source,e.Uri,(int)e.PermissionKind)?CoreWebView2PermissionState.Allow:CoreWebView2PermissionState.Deny;e.SavesInProfile=false;};
                core.DownloadStarting+=delegate(object sender,CoreWebView2DownloadStartingEventArgs e){e.Cancel=true;Status("blocked","downloads-disabled");};
                core.NewWindowRequested+=NewWindowRequested;
                core.LaunchingExternalUriScheme+=delegate(object sender,CoreWebView2LaunchingExternalUriSchemeEventArgs e){e.Cancel=true;};
                core.ClientCertificateRequested+=delegate(object sender,CoreWebView2ClientCertificateRequestedEventArgs e){e.Cancel=true;};
                core.BasicAuthenticationRequested+=delegate(object sender,CoreWebView2BasicAuthenticationRequestedEventArgs e){e.Cancel=true;};
                core.ServerCertificateErrorDetected+=delegate(object sender,CoreWebView2ServerCertificateErrorDetectedEventArgs e){e.Action=CoreWebView2ServerCertificateErrorAction.Cancel;Status("blocked","certificate-rejected");};
                core.SaveAsUIShowing+=delegate(object sender,CoreWebView2SaveAsUIShowingEventArgs e){e.SuppressDefaultDialog=true;e.Cancel=true;};
                core.SourceChanged+=SourceChanged;
                core.NavigationStarting+=NavigationStarting;
                core.FrameNavigationStarting+=delegate(object sender,CoreWebView2NavigationStartingEventArgs e){if(e.Uri!="about:blank"&&!WebPolicy.PublicHttps(e.Uri)&&!(e.Uri.StartsWith("blob:https://",StringComparison.Ordinal)&&WebPolicy.TopLevel(app,e.Uri.Substring(5))))e.Cancel=true;};
                core.NavigationCompleted+=async delegate(object sender,CoreWebView2NavigationCompletedEventArgs e){if(closing||stopped)return;if(!e.IsSuccess){if(NavigationCanceled(e.IsSuccess,e.WebErrorStatus))return;Fatal("site-load-failed");return;}CompleteNavigation(e.NavigationId);captureBudget.RequestRefresh(captureClock.ElapsedMilliseconds);if(app=="tiktok")await SyncTikTokAudio();await StartStream();};
                core.ProcessFailed+=delegate{Status("error","browser-process-stopped");RequestClose();};
                core.AddWebResourceRequestedFilter("*",CoreWebView2WebResourceContext.All,CoreWebView2WebResourceRequestSourceKinds.All);
                core.WebResourceRequested+=Resource;
                await core.CallDevToolsProtocolMethodAsync("Page.setInterceptFileChooserDialog","{\"enabled\":true}");
                core.GetDevToolsProtocolEventReceiver("Page.fileChooserOpened").DevToolsProtocolEventReceived+=FileChooser;
                await core.CallDevToolsProtocolMethodAsync("Browser.setPermission","{\"permission\":{\"name\":\"clipboard-read\"},\"setting\":\"denied\"}");
                await core.CallDevToolsProtocolMethodAsync("Browser.setPermission","{\"permission\":{\"name\":\"clipboard-write\"},\"setting\":\"denied\"}");
                await core.CallDevToolsProtocolMethodAsync("Emulation.setFocusEmulationEnabled","{\"enabled\":true}");
                if(app=="tiktok")await ConfigureTikTokMobile(core,environment.BrowserVersionString);
                ready=true;Status("loading",PageCode());core.Navigate(WebPolicy.Home(app));
            }catch(Exception failure){Status("error",FailureCode("runtime",failure));RequestClose();}
        }
        /** Standard mobile-browser presentation. Authentication, website dialogs and resource policy stay unchanged. */
        internal static async Task ConfigureTikTokMobile(CoreWebView2 core,string browserVersion){
            if(core==null||string.IsNullOrEmpty(browserVersion))throw new InvalidDataException("Browser version unavailable");string major=browserVersion.Split('.')[0];
            if(major.Length<2||major.Length>4)throw new InvalidDataException("Browser major version");foreach(char digit in major)if(digit<'0'||digit>'9')throw new InvalidDataException("Browser major version");
            string agent="Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/"+major+".0.0.0 Mobile Safari/537.36";
            var hints=new Dictionary<string,object>{{"brands",new object[]{new Dictionary<string,object>{{"brand","Chromium"},{"version",major}}}},{"platform","Android"},{"platformVersion","14.0.0"},{"architecture",""},{"model",""},{"mobile",true}};
            var arguments=new Dictionary<string,object>{{"userAgent",agent},{"platform","Linux armv8l"},{"userAgentMetadata",hints}};
            string parameters=new JavaScriptSerializer{MaxJsonLength=2048,RecursionLimit=8}.Serialize(arguments);
            await core.CallDevToolsProtocolMethodAsync("Emulation.setUserAgentOverride",parameters);
            await core.CallDevToolsProtocolMethodAsync("Emulation.setTouchEmulationEnabled","{\"enabled\":true,\"maxTouchPoints\":1}");
        }
        internal const string TikTokAudioBridgeScript=@"(()=>{
'use strict';
if(location.protocol!=='https:'||(location.port&&location.port!=='443')||!['tiktok.com','www.tiktok.com','m.tiktok.com'].includes(location.hostname.toLowerCase()))return;
const key='__pulsePhoneAudioV1';if(Object.prototype.hasOwnProperty.call(window,key))return;
let enabled=false,seen=new WeakSet(),pending=false;
const media=e=>e&&(e.tagName==='VIDEO'||e.tagName==='AUDIO');
function scan(){
 pending=false;if(!enabled)return;
 let best=null,area=0,nodes=document.querySelectorAll('video,audio');
 for(let i=0;i<Math.min(nodes.length,64);i++){
  const e=nodes[i],s=getComputedStyle(e);if(s.display==='none'||s.visibility==='hidden'||Number(s.opacity)===0)continue;
  const r=e.getBoundingClientRect(),w=Math.max(0,Math.min(r.right,innerWidth)-Math.max(r.left,0)),h=Math.max(0,Math.min(r.bottom,innerHeight)-Math.max(r.top,0));
  if(w*h>area){area=w*h;best=e;}
 }
 if(best&&!seen.has(best)){seen.add(best);best.muted=false;}
}
function queue(){if(!enabled||pending)return;pending=true;setTimeout(scan,75);}
function set(value){const next=value===true;if(next&&!enabled)seen=new WeakSet();enabled=next;if(enabled)queue();}
Object.defineProperty(window,key,{value:Object.freeze({set:set}),writable:false,configurable:false});
document.addEventListener('play',e=>{if(media(e.target))queue();},true);
document.addEventListener('loadedmetadata',e=>{if(media(e.target)){seen.delete(e.target);queue();}},true);
new MutationObserver(queue).observe(document,{childList:true,subtree:true});
})();";
        private async Task SyncTikTokAudio(){
            if(app!="tiktok"||closing||stopped)return;
            try{await web.CoreWebView2.ExecuteScriptAsync("(()=>{const b=window.__pulsePhoneAudioV1;if(b&&typeof b.set==='function')b.set("+(audible?"true":"false")+");})()");}catch{}
        }
        private void PageIntent(string value){requestedPage=value;pageNavigationId=0;requestedPageReady=false;pageGesture=-1;}
        private string OpeningCode(){return requestedPage.Length==0?PageCode():requestedPage+"-opening";}
        private void PageZoom(string source){if(app=="tiktok")web.ZoomFactor=WebPolicy.PageZoom(app,fullWebsite?"full":"phone",source);}
        private void SourceChanged(object sender,CoreWebView2SourceChangedEventArgs e){
            InvalidateUpload();if(closing||stopped)return;var core=web.CoreWebView2;PageZoom(core.Source);
            if(!e.IsNewDocument&&requestedPage.Length!=0&&pageNavigationId!=0){
                long now=captureClock.ElapsedMilliseconds;bool recent=pageGesture>=0&&now>=pageGesture&&now-pageGesture<=750;
                if(requestedPageReady&&recent&&WebPolicy.PageIntent(app,core.Source)!=requestedPage&&!WebPolicy.LoginPage(app,core.Source)){PageIntent("");Status("ready",PageCode());}
                else{requestedPageReady=WebPolicy.PageIntent(app,core.Source)==requestedPage;Status("ready",WebPolicy.RouteOutcome(app,requestedPage,core.Source));}
            }
        }
        private void NavigationStarting(object sender,CoreWebView2NavigationStartingEventArgs e){
            InvalidateUpload();if(!WebPolicy.TopLevel(app,e.Uri)){e.Cancel=true;Status("blocked","official-pages-only");return;}
            if(requestedPageReady&&e.IsUserInitiated&&!e.IsRedirected&&WebPolicy.PageIntent(app,e.Uri)!=requestedPage&&!WebPolicy.LoginPage(app,e.Uri))PageIntent("");
            PageZoom(e.Uri);if(requestedPage.Length!=0&&(pageNavigationId!=0||WebPolicy.PageIntent(app,e.Uri)==requestedPage))pageNavigationId=e.NavigationId;Status("loading",OpeningCode());
        }
        private void CompleteNavigation(ulong id){
            if(requestedPage.Length!=0){if(pageNavigationId==0||id!=pageNavigationId)return;requestedPageReady=WebPolicy.PageIntent(app,web.CoreWebView2.Source)==requestedPage;Status("ready",WebPolicy.RouteOutcome(app,requestedPage,web.CoreWebView2.Source));}
            else Status("ready",PageCode());
        }
        private string PageCode(){return app=="tiktok"?(fullWebsite?"official-full":"official-phone"):"official-site";}
        private async Task SetTikTokView(string view,bool navigate){
            WebPolicy.ViewZoom(app,view);var core=web.CoreWebView2;string target=navigate?WebPolicy.ViewTarget(app,view,core.Source):null;
            fullWebsite=view=="full";web.ZoomFactor=WebPolicy.PageZoom(app,view,target??core.Source);
            if(fullWebsite)await ConfigureTikTokDesktop(core,environment.BrowserVersionString,desktopUserAgent);else await ConfigureTikTokMobile(core,environment.BrowserVersionString);
            if(navigate){PageIntent(view=="full"?WebPolicy.PageIntent(app,target):"");Status("loading",OpeningCode());core.Navigate(target);}
        }
        internal static async Task ConfigureTikTokDesktop(CoreWebView2 core,string browserVersion,string originalUserAgent){
            if(core==null||string.IsNullOrEmpty(browserVersion)||string.IsNullOrEmpty(originalUserAgent)||originalUserAgent.Length>1024)throw new InvalidDataException("Desktop browser presentation unavailable");
            string major=browserVersion.Split('.')[0];if(major.Length<2||major.Length>4)throw new InvalidDataException("Browser major version");foreach(char digit in major)if(digit<'0'||digit>'9')throw new InvalidDataException("Browser major version");
            var hints=new Dictionary<string,object>{{"brands",new object[]{new Dictionary<string,object>{{"brand","Chromium"},{"version",major}}}},{"platform","Windows"},{"platformVersion","10.0.0"},{"architecture","x86"},{"model",""},{"mobile",false}};
            var arguments=new Dictionary<string,object>{{"userAgent",originalUserAgent},{"platform","Win32"},{"userAgentMetadata",hints}};
            await core.CallDevToolsProtocolMethodAsync("Emulation.setUserAgentOverride",new JavaScriptSerializer{MaxJsonLength=4096,RecursionLimit=8}.Serialize(arguments));
            await core.CallDevToolsProtocolMethodAsync("Emulation.setTouchEmulationEnabled","{\"enabled\":false}");
        }
        private void InvalidateUpload(){documentEpoch++;lastGesture=-1;photo.Cancel();if(upload.Pending){upload.Clear();Status("ready","upload-canceled");}}
        private async void NewWindowRequested(object sender,CoreWebView2NewWindowRequestedEventArgs e){
            e.Handled=true;long now=captureClock.ElapsedMilliseconds;bool recent=lastGesture>=0&&now>=lastGesture&&now-lastGesture<=500;lastGesture=-1;
            try{string frame=e.OriginalSourceFrameInfo==null?null:e.OriginalSourceFrameInfo.Source;
                if(!recent||!WebPolicy.AllowPopup(app,web.CoreWebView2.Source,frame,e.Uri,e.IsUserInitiated)){Status("blocked","external-window-disabled");return;}
                string target=e.Uri;await Task.Yield();if(closing||stopped)return;await SetTikTokView("full",false);web.CoreWebView2.Navigate(target);
            }catch{Status("blocked","external-window-disabled");}
        }
        private async Task ClearFileInput(int node){try{if(node>0&&web.CoreWebView2!=null)await web.CoreWebView2.CallDevToolsProtocolMethodAsync("DOM.setFileInputFiles",json.Serialize(new Dictionary<string,object>{{"files",new string[0]},{"backendNodeId",node}}));}catch{}}
        private async Task<bool> EligibleInput(int node,string frame){
            var core=web.CoreWebView2;string tree=await core.CallDevToolsProtocolMethodAsync("Page.getFrameTree","{}");if(!WebUpload.OfficialFrame(tree,frame))return false;
            string description=await core.CallDevToolsProtocolMethodAsync("DOM.describeNode",json.Serialize(new Dictionary<string,object>{{"backendNodeId",node},{"depth",0}}));return WebUpload.VideoInput(description,node);
        }
        private async Task<bool> EligiblePhotoInput(int node,string frame){
            var core=web.CoreWebView2;string tree=await core.CallDevToolsProtocolMethodAsync("Page.getFrameTree","{}");if(!PhotoSelection.OfficialFrame(tree,frame))return false;
            string description=await core.CallDevToolsProtocolMethodAsync("DOM.describeNode",json.Serialize(new Dictionary<string,object>{{"backendNodeId",node},{"depth",0}}));return PhotoSelection.ImageInput(description,node);
        }
        private bool PhotoContext(long lease,long epoch,string document){return !closing&&!stopped&&photo.Current(lease)&&documentEpoch==epoch&&web.CoreWebView2!=null&&web.CoreWebView2.Source==document&&WebPolicy.MessagesPage(app,document);}
        private async Task SelectPhoto(int node,string frame,string document,long epoch){
            long lease=photo.Begin();
            try{
                if(!await EligiblePhotoInput(node,frame)||!PhotoContext(lease,epoch,document)||upload.Pending)throw new InvalidDataException("Manual image selection required");
                Status("ready","photo-selecting");string selected=photoSelector==null?photo.SelectDialog(lease):await photoSelector();
                if(!PhotoContext(lease,epoch,document))return;
                if(string.IsNullOrEmpty(selected)){Status("ready","photo-canceled");return;}
                string path;FileStream image;
                try{image=PhotoSelection.OpenImage(selected,out path);}catch{if(PhotoContext(lease,epoch,document))Status("blocked","photo-invalid-image");return;}
                using(image){
                    if(!await EligiblePhotoInput(node,frame)||!PhotoContext(lease,epoch,document)||upload.Pending)throw new InvalidDataException("Photo document changed");
                    await web.CoreWebView2.CallDevToolsProtocolMethodAsync("DOM.setFileInputFiles",json.Serialize(new Dictionary<string,object>{{"files",new[]{path}},{"backendNodeId",node}}));
                }if(PhotoContext(lease,epoch,document))Status("ready","photo-selected");
            }catch{if(PhotoContext(lease,epoch,document))Status("blocked","photo-selection-unavailable");}
            finally{photo.Finish(lease);}
        }
        private async void FileChooser(object sender,CoreWebView2DevToolsProtocolEventReceivedEventArgs e){
            int node=0;bool accepted=false,messages=false;
            try{string document=web.CoreWebView2.Source;messages=WebPolicy.MessagesPage(app,document);string frame;WebUpload.Chooser(e.ParameterObjectAsJson,out node,out frame);long epoch=documentEpoch,now=captureClock.ElapsedMilliseconds;
                if(closing||stopped||app!="tiktok"||upload.Pending||photo.Active||(!messages&&!WebPolicy.UploadPage(app,document))||!WebUpload.RecentGesture(now,lastGesture))throw new InvalidDataException("Manual file selection required");lastGesture=-1;
                if(messages){await SelectPhoto(node,frame,document,epoch);accepted=true;return;}
                if(!await EligibleInput(node,frame)||epoch!=documentEpoch||document!=web.CoreWebView2.Source||photo.Active||upload.Pending)throw new InvalidDataException("Upload document changed");
                string ticket=upload.Issue(node,frame,document,epoch,captureClock.ElapsedMilliseconds);Status("ready","upload-"+ticket);accepted=true;
            }catch{Status("blocked",messages?"photo-selection-unavailable":"upload-selection-unavailable");}
            if(!accepted&&!messages)await ClearFileInput(node);
        }
        private async Task SelectUpload(WebCommand command){
            var core=web.CoreWebView2;var request=upload.Take(command.Ticket,core.Source,documentEpoch,captureClock.ElapsedMilliseconds);
            if(request==null){Status("blocked","upload-expired");return;}
            if(command.Text.Length==0){await ClearFileInput(request.Node);Status("ready","upload-canceled");return;}
            bool selected=false;try{if(!await EligibleInput(request.Node,request.Frame)||request.Epoch!=documentEpoch||request.Document!=core.Source)throw new InvalidDataException("Upload document changed");
                string path;using(var video=WebUpload.OpenVideo(profile,command.Text,out path)){
                    if(request.Epoch!=documentEpoch||request.Document!=core.Source)throw new InvalidDataException("Upload document changed");
                    await core.CallDevToolsProtocolMethodAsync("DOM.setFileInputFiles",json.Serialize(new Dictionary<string,object>{{"files",new[]{path}},{"backendNodeId",request.Node}}));
                }selected=true;
            }catch{}
            if(selected)Status("ready","upload-selected");else{await ClearFileInput(request.Node);Status("blocked","upload-invalid-video");}
        }
        private async void Resource(object sender,CoreWebView2WebResourceRequestedEventArgs e){
            var deferral=e.GetDeferral();
            try{
                string uri=e.Request.Uri;
                bool embedded=uri.StartsWith("data:image/",StringComparison.OrdinalIgnoreCase)||uri.StartsWith("blob:https://",StringComparison.OrdinalIgnoreCase)&&WebPolicy.TopLevel(app,uri.Substring(5));
                if(!embedded&&!await WebPolicy.PublicNetworkAsync(uri))e.Response=environment.CreateWebResourceResponse(new MemoryStream(new byte[0]),403,"Blocked","Content-Type: text/plain\r\n");
            }catch{try{e.Response=environment.CreateWebResourceResponse(new MemoryStream(new byte[0]),403,"Blocked","Content-Type: text/plain\r\n");}catch{}}
            finally{try{deferral.Complete();}catch{}}
        }
        private void Reader(){
            try{Stream stream=Console.OpenStandardInput();while(!stopped){byte[] frame=WebWire.Read(stream);if(frame==null)break;WebCommand cmd=WebCommand.Parse(frame);Interlocked.Exchange(ref lastInput,DateTime.UtcNow.Ticks);if(cmd.Name=="ping")continue;if(cmd.Name=="quit"){BeginInvoke(new Action(RequestClose));return;}lock(commands){if(commands.Count>=32)throw new InvalidDataException("Input queue full");commands.Enqueue(cmd);}}}
            catch{Status("error","input-closed");}finally{try{BeginInvoke(new Action(RequestClose));}catch{}}
        }
        private async void Tick(object sender,EventArgs e){
            if(stopped)return;if(DateTime.UtcNow.Ticks-Interlocked.Read(ref lastInput)>TimeSpan.FromSeconds(12).Ticks||lifetime>0&&(DateTime.UtcNow-started).TotalSeconds>lifetime){RequestClose();return;}
            if(upload.Expire(captureClock.ElapsedMilliseconds))Status("ready","upload-expired");
            Heartbeat();
            if(stream.TimedOut(captureClock.ElapsedMilliseconds)){Fatal("screencast-timeout");return;}
            if(closing||!ready||busy)return;busy=true;
            try{
                for(int i=0;i<8;i++){WebCommand command=null;lock(commands){if(commands.Count>0)command=commands.Dequeue();}if(command==null)break;await HandleCommand(command);}
                bool outputPending;lock(outputLock){outputPending=latest!=null||imageWriting;}
                if(stream.Unsupported&&captureBudget.TryBegin(captureClock.ElapsedMilliseconds,outputPending)){
                    try{using(var image=new BoundedImageStream()){
                        await CapturePng(image);
                        if(!stopped&&!closing&&!IsDisposed){byte[] frame=WebPolicy.DecodePng(Convert.ToBase64String(image.ToArray()));lock(outputLock){latest=frame;Monitor.PulseAll(outputLock);}}
                    }}finally{captureBudget.Complete(captureClock.ElapsedMilliseconds);}
                }
            }catch{Fatal("browser-command-failed");}
            finally{busy=false;}
        }
        private async Task HandleCommand(WebCommand command){
            var core=web.CoreWebView2;
            if(photo.Active&&(command.Name=="text"||command.Name=="key"||command.Name=="click"||command.Name=="wheel"))return;
            if(command.Name=="click"||command.Name=="key"&&command.Text=="ENTER"){lastGesture=captureClock.ElapsedMilliseconds;if(requestedPageReady)pageGesture=lastGesture;}
            switch(command.Name){
                case "back":PageIntent("");if(core.CanGoBack)core.GoBack();break;
                case "reload":PageIntent(WebPolicy.PageIntent(app,core.Source));Status("loading",OpeningCode());core.Reload();break;
                case "route":{string target=WebPolicy.Route(app,command.Text);PageIntent("");if(command.Text=="upload"||command.Text=="messages"||command.Text=="following"||command.Text=="account")await SetTikTokView("full",false);PageIntent(command.Text=="messages"||command.Text=="account"?command.Text:"");Status("loading",OpeningCode());core.Navigate(target);break;}
                case "upload":await SelectUpload(command);break;
                case "view":PageIntent("");await SetTikTokView(command.Text,true);break;
                case "search":{string target=WebPolicy.Search(app,command.Text);PageIntent("");await SetTikTokView("full",false);Status("loading",PageCode());core.Navigate(target);break;}
                case "mute":core.IsMuted=command.Value;audible=!command.Value;if(app=="tiktok")await SyncTikTokAudio();break;
                case "wheel":if(app=="tiktok"&&!fullWebsite)await WebInput.Swipe(core,command,web.ZoomFactor);else await WebInput.Apply(core,command,web.ZoomFactor);break;
                case "text":case "key":case "click":await WebInput.Apply(core,command,web.ZoomFactor);break;
            }captureBudget.RequestRefresh(captureClock.ElapsedMilliseconds);
        }
        private void Status(string state,string code){byte[] value=Encoding.UTF8.GetBytes("{\"state\":\""+state+"\",\"code\":\""+code+"\"}");lock(outputLock){lastState=state;lastCode=code;lastStatus=captureClock.ElapsedMilliseconds;while(statuses.Count>=12)statuses.Dequeue();statuses.Enqueue(value);Monitor.PulseAll(outputLock);}}
        private void Heartbeat(){lock(outputLock){long now=captureClock.ElapsedMilliseconds;if(!WebStreamState.HeartbeatDue(now,lastStatus))return;byte[] value=Encoding.UTF8.GetBytes("{\"state\":\""+lastState+"\",\"code\":\""+lastCode+"\"}");lastStatus=now;while(statuses.Count>=12)statuses.Dequeue();statuses.Enqueue(value);Monitor.PulseAll(outputLock);}}
        private void UnsubscribeStream(){if(streamEvents!=null){try{streamEvents.DevToolsProtocolEventReceived-=ScreencastFrame;}catch{}streamEvents=null;}}
        private async void RequestClose(){
            if(closing)return;InvalidateUpload();closing=true;ready=false;stream.Close(false);UnsubscribeStream();
            lock(acknowledgments){acknowledgments.Clear();}
            try{if(web.CoreWebView2!=null){Task stop=web.CoreWebView2.CallDevToolsProtocolMethodAsync("Page.stopScreencast","{}");Task stopObserver=stop.ContinueWith(t=>{var ignored=t.Exception;},TaskContinuationOptions.OnlyOnFaulted);await Task.WhenAny(stop,Task.Delay(300));}}catch{}
            try{await Task.Delay(50);Close();}catch{}
        }
        private void Fatal(string code){stream.Close(true);Status("error",code);RequestClose();}
        private async Task StartStream(){
            if(closing||stopped||!stream.Begin(captureClock.ElapsedMilliseconds))return;
            try{streamEvents=web.CoreWebView2.GetDevToolsProtocolEventReceiver("Page.screencastFrame");streamEvents.DevToolsProtocolEventReceived+=ScreencastFrame;await web.CoreWebView2.CallDevToolsProtocolMethodAsync("Page.enable","{}");if(closing)return;
                await web.CoreWebView2.CallDevToolsProtocolMethodAsync("Page.startScreencast","{\"format\":\"png\",\"maxWidth\":560,\"maxHeight\":936,\"everyNthFrame\":1,\"maxFramesInFlight\":1}");
                stream.Started();
            }catch(Exception error){if(closing)return;if(WebPolicy.UnsupportedApi(error)){try{stream.UseFallback();UnsubscribeStream();captureBudget.RequestRefresh(captureClock.ElapsedMilliseconds);}catch{Fatal("screencast-invalid-state");}}else Fatal("screencast-start-failed");}
        }
        private void ScreencastFrame(object sender,CoreWebView2DevToolsProtocolEventReceivedEventArgs e){
            if(closing||stopped||stream.Closed||stream.Unsupported)return;
            try{if(!stream.CanAccept)throw new InvalidDataException("Stream backpressure");var frame=WebPolicy.DecodeScreencast(e.ParameterObjectAsJson);if(stream.Publish(frame))lock(outputLock){Monitor.PulseAll(outputLock);}}
            catch{Fatal("screencast-invalid-frame");}
        }
        private void QueueAck(int session){
            if(stopped||closing)return;
            lock(acknowledgments){if(acknowledgments.Count>=2){try{BeginInvoke(new Action(()=>Fatal("screencast-ack-bound")));}catch{}return;}acknowledgments.Enqueue(session);if(ackRunner)return;ackRunner=true;}
            try{BeginInvoke(new Action(DrainAcks));}catch{}
        }
        private async void DrainAcks(){
            try{for(;;){int session;lock(acknowledgments){if(closing||stopped||acknowledgments.Count==0){ackRunner=false;return;}session=acknowledgments.Dequeue();}
                stream.BeginAck(captureClock.ElapsedMilliseconds);
                try{await web.CoreWebView2.CallDevToolsProtocolMethodAsync("Page.screencastFrameAck","{\"sessionId\":"+session+"}");}
                finally{stream.EndAck();}
            }}catch{lock(acknowledgments){ackRunner=false;}if(!closing)Fatal("screencast-ack-failed");}
        }
        private void Writer(){
            try{var output=Console.OpenStandardOutput();while(!stopped){byte[] body=null;byte kind=1;WebScreencastFrame frame=null;
                lock(outputLock){while(!stopped&&statuses.Count==0&&latest==null&&!stream.HasPending)Monitor.Wait(outputLock,1000);if(stopped)return;
                    if(statuses.Count>0){kind=2;body=statuses.Dequeue();}
                    else if(stream.Take(out frame)){body=frame.Png;}
                    else if(latest!=null){body=latest;latest=null;imageWriting=true;}}
                if(body==null)continue;
                try{
                    if(kind==1){while(!stopped&&!closing&&captureClock.ElapsedMilliseconds<nextOutput)Thread.Sleep((int)Math.Max(1,Math.Min(34,nextOutput-captureClock.ElapsedMilliseconds)));if(stopped||closing)return;}
                    WebWire.Write(output,kind,body);
                    if(kind==1){nextOutput=captureClock.ElapsedMilliseconds+34;if(frame!=null)QueueAck(frame.Session);}
                }finally{if(frame!=null)stream.Written();if(kind==1)lock(outputLock){imageWriting=false;}}
            }}catch{try{BeginInvoke(new Action(()=>Fatal("browser-output-failed")));}catch{}}
        }
        private async Task CapturePng(Stream image){
            if(fastScreenshot){
                string reply=null;bool unsupported=false;
                try{reply=await web.CoreWebView2.CallDevToolsProtocolMethodAsync("Page.captureScreenshot","{\"format\":\"png\",\"fromSurface\":true,\"captureBeyondViewport\":false,\"optimizeForSpeed\":true}");}
                catch(ArgumentException){unsupported=true;}
                catch(NotImplementedException){unsupported=true;}
                catch(COMException failure){uint code=unchecked((uint)failure.HResult);if(code==0x80004001||code==0x80004002||code==0x80070032||code==0x80070057)unsupported=true;else throw;}
                if(!unsupported){byte[] bytes=WebPolicy.DecodeScreenshot(reply);image.Write(bytes,0,bytes.Length);return;}
                fastScreenshot=false;
            }
            await web.CoreWebView2.CapturePreviewAsync(CoreWebView2CapturePreviewImageFormat.Png,image);
        }
        private sealed class BoundedImageStream:MemoryStream {
            public override void Write(byte[] b,int offset,int count){if(Position+count>WebPolicy.MaxFrame-1)throw new IOException("Image limit");base.Write(b,offset,count);}
            public override void WriteByte(byte value){if(Position>=WebPolicy.MaxFrame-1)throw new IOException("Image limit");base.WriteByte(value);}
        }
    }
}



