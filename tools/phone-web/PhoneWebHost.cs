using System;
using System.Collections.Generic;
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
        private readonly int lifetime;
        private readonly WebView2 web=new WebView2();
        private readonly Queue<WebCommand> commands=new Queue<WebCommand>();
        private readonly Queue<byte[]> statuses=new Queue<byte[]>();
        private readonly object outputLock=new object();
        private readonly System.Windows.Forms.Timer timer=new System.Windows.Forms.Timer();
        private readonly JavaScriptSerializer json=new JavaScriptSerializer{MaxJsonLength=WebPolicy.MaxCommand,RecursionLimit=4};
        private byte[] latest;
        private bool stopped,ready,busy;
        private long lastInput=DateTime.UtcNow.Ticks;
        private DateTime started=DateTime.UtcNow,nextCapture=DateTime.MinValue;
        private CoreWebView2Environment environment;
        private const int WS_EX_NOACTIVATE=0x08000000,WS_EX_TOOLWINDOW=0x00000080;
        [DllImport("user32.dll")] private static extern bool SetProcessDPIAware();
        protected override bool ShowWithoutActivation{get{return true;}}
        protected override CreateParams CreateParams{get{var p=base.CreateParams;p.ExStyle|=WS_EX_NOACTIVATE|WS_EX_TOOLWINDOW;return p;}}
        private PhoneWebHost(string app,string profile,int lifetime){
            this.app=app;this.profile=profile;this.lifetime=lifetime;
            AutoScaleMode=AutoScaleMode.None;FormBorderStyle=FormBorderStyle.None;ClientSize=new Size(WebPolicy.Width,WebPolicy.Height);StartPosition=FormStartPosition.Manual;Location=new Point(-32000,-32000);ShowInTaskbar=false;Text="Pulse phone web";
            web.Dock=DockStyle.Fill;web.DefaultBackgroundColor=Color.FromArgb(255,22,29,36);Controls.Add(web);
            timer.Interval=50;timer.Tick+=Tick;
            Shown+=async delegate{new Thread(Writer){IsBackground=true,Name="Pulse web output"}.Start();new Thread(Reader){IsBackground=true,Name="Pulse web input"}.Start();timer.Start();await Initialize();};
            FormClosing+=delegate{stopped=true;timer.Stop();try{web.Dispose();}catch{}lock(outputLock){Monitor.PulseAll(outputLock);}};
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
        private async Task Initialize(){
            try{
                var options=new CoreWebView2EnvironmentOptions();options.AllowSingleSignOnUsingOSPrimaryAccount=false;
                environment=await CoreWebView2Environment.CreateAsync(null,profile,options);await web.EnsureCoreWebView2Async(environment);
                web.ZoomFactor=WebPolicy.Zoom;
                var core=web.CoreWebView2;var settings=core.Settings;
                settings.AreHostObjectsAllowed=false;settings.IsWebMessageEnabled=false;settings.AreDevToolsEnabled=false;settings.AreDefaultContextMenusEnabled=false;settings.AreBrowserAcceleratorKeysEnabled=false;settings.IsStatusBarEnabled=false;settings.AreDefaultScriptDialogsEnabled=false;settings.IsPasswordAutosaveEnabled=false;settings.IsGeneralAutofillEnabled=false;
                core.IsMuted=true;
                core.ScreenCaptureStarting+=delegate(object sender,CoreWebView2ScreenCaptureStartingEventArgs e){e.Cancel=true;e.Handled=true;Status("blocked","screen-capture-disabled");};
                core.PermissionRequested+=delegate(object sender,CoreWebView2PermissionRequestedEventArgs e){e.State=CoreWebView2PermissionState.Deny;e.SavesInProfile=false;};
                core.DownloadStarting+=delegate(object sender,CoreWebView2DownloadStartingEventArgs e){e.Cancel=true;Status("blocked","downloads-disabled");};
                core.NewWindowRequested+=delegate(object sender,CoreWebView2NewWindowRequestedEventArgs e){e.Handled=true;Status("blocked","external-window-disabled");};
                core.LaunchingExternalUriScheme+=delegate(object sender,CoreWebView2LaunchingExternalUriSchemeEventArgs e){e.Cancel=true;};
                core.ClientCertificateRequested+=delegate(object sender,CoreWebView2ClientCertificateRequestedEventArgs e){e.Cancel=true;};
                core.BasicAuthenticationRequested+=delegate(object sender,CoreWebView2BasicAuthenticationRequestedEventArgs e){e.Cancel=true;};
                core.ServerCertificateErrorDetected+=delegate(object sender,CoreWebView2ServerCertificateErrorDetectedEventArgs e){e.Action=CoreWebView2ServerCertificateErrorAction.Cancel;Status("blocked","certificate-rejected");};
                core.SaveAsUIShowing+=delegate(object sender,CoreWebView2SaveAsUIShowingEventArgs e){e.SuppressDefaultDialog=true;e.Cancel=true;};
                core.NavigationStarting+=delegate(object sender,CoreWebView2NavigationStartingEventArgs e){if(!WebPolicy.TopLevel(app,e.Uri)){e.Cancel=true;Status("blocked","official-pages-only");}else Status("loading","official-site");};
                core.FrameNavigationStarting+=delegate(object sender,CoreWebView2NavigationStartingEventArgs e){if(e.Uri!="about:blank"&&!WebPolicy.PublicHttps(e.Uri)&&!(e.Uri.StartsWith("blob:https://",StringComparison.Ordinal)&&WebPolicy.TopLevel(app,e.Uri.Substring(5))))e.Cancel=true;};
                core.NavigationCompleted+=delegate(object sender,CoreWebView2NavigationCompletedEventArgs e){Status(e.IsSuccess?"ready":"error",e.IsSuccess?"official-site":"site-load-failed");nextCapture=DateTime.MinValue;};
                core.ProcessFailed+=delegate{Status("error","browser-process-stopped");Close();};
                core.AddWebResourceRequestedFilter("*",CoreWebView2WebResourceContext.All,CoreWebView2WebResourceRequestSourceKinds.All);
                core.WebResourceRequested+=Resource;
                await core.CallDevToolsProtocolMethodAsync("Page.setInterceptFileChooserDialog","{\"enabled\":true}");
                core.GetDevToolsProtocolEventReceiver("Page.fileChooserOpened").DevToolsProtocolEventReceived+=FileChooser;
                await core.CallDevToolsProtocolMethodAsync("Browser.setPermission","{\"permission\":{\"name\":\"clipboard-read\"},\"setting\":\"denied\"}");
                await core.CallDevToolsProtocolMethodAsync("Browser.setPermission","{\"permission\":{\"name\":\"clipboard-write\"},\"setting\":\"denied\"}");
                await core.CallDevToolsProtocolMethodAsync("Emulation.setFocusEmulationEnabled","{\"enabled\":true}");
                ready=true;Status("loading","official-site");core.Navigate(WebPolicy.Home(app));
            }catch(Exception failure){Status("error",FailureCode("runtime",failure));Thread.Sleep(150);Close();}
        }
        private async void FileChooser(object sender,CoreWebView2DevToolsProtocolEventReceivedEventArgs e){
            try{var data=json.DeserializeObject(e.ParameterObjectAsJson) as Dictionary<string,object>;object raw;if(data!=null&&data.TryGetValue("backendNodeId",out raw)&&raw is int&&(int)raw>0)await web.CoreWebView2.CallDevToolsProtocolMethodAsync("DOM.setFileInputFiles","{\"files\":[],\"backendNodeId\":"+(int)raw+"}");Status("blocked","file-uploads-disabled");}catch{Status("blocked","file-uploads-disabled");}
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
            try{Stream stream=Console.OpenStandardInput();while(!stopped){byte[] frame=WebWire.Read(stream);if(frame==null)break;WebCommand cmd=WebCommand.Parse(frame);Interlocked.Exchange(ref lastInput,DateTime.UtcNow.Ticks);if(cmd.Name=="ping")continue;if(cmd.Name=="quit"){BeginInvoke(new Action(Close));return;}lock(commands){if(commands.Count>=32)throw new InvalidDataException("Input queue full");commands.Enqueue(cmd);}}}
            catch{Status("error","input-closed");}finally{try{BeginInvoke(new Action(Close));}catch{}}
        }
        private async void Tick(object sender,EventArgs e){
            if(stopped)return;if(DateTime.UtcNow.Ticks-Interlocked.Read(ref lastInput)>TimeSpan.FromSeconds(12).Ticks||lifetime>0&&(DateTime.UtcNow-started).TotalSeconds>lifetime){Close();return;}
            if(!ready||busy)return;busy=true;
            try{
                for(int i=0;i<8;i++){WebCommand command=null;lock(commands){if(commands.Count>0)command=commands.Dequeue();}if(command==null)break;await HandleCommand(command);}
                if(DateTime.UtcNow>=nextCapture){nextCapture=DateTime.UtcNow.AddMilliseconds(125);using(var image=new BoundedImageStream()){await web.CoreWebView2.CapturePreviewAsync(CoreWebView2CapturePreviewImageFormat.Png,image);byte[] frame=image.ToArray();if(frame.Length>16){lock(outputLock){latest=frame;Monitor.PulseAll(outputLock);}}}}
            }catch{Status("error","browser-command-failed");}
            finally{busy=false;}
        }
        private async Task HandleCommand(WebCommand command){
            var core=web.CoreWebView2;
            switch(command.Name){
                case "back":if(core.CanGoBack)core.GoBack();break;
                case "reload":core.Reload();break;
                case "route":core.Navigate(WebPolicy.Route(app,command.Text));break;
                case "mute":core.IsMuted=command.Value;break;
                case "text":case "key":case "click":case "wheel":await WebInput.Apply(core,command);break;
            }nextCapture=DateTime.MinValue;
        }
        private void Status(string state,string code){byte[] value=Encoding.UTF8.GetBytes("{\"state\":\""+state+"\",\"code\":\""+code+"\"}");lock(outputLock){while(statuses.Count>=12)statuses.Dequeue();statuses.Enqueue(value);Monitor.PulseAll(outputLock);}}
        private void Writer(){
            try{var output=Console.OpenStandardOutput();while(!stopped){byte[] body=null;byte kind=1;lock(outputLock){while(!stopped&&statuses.Count==0&&latest==null)Monitor.Wait(outputLock,1000);if(statuses.Count>0){kind=2;body=statuses.Dequeue();}else if(latest!=null){body=latest;latest=null;}}if(body!=null)WebWire.Write(output,kind,body);}}
            catch{try{BeginInvoke(new Action(Close));}catch{}}
        }
        private sealed class BoundedImageStream:MemoryStream {
            public override void Write(byte[] b,int offset,int count){if(Position+count>WebPolicy.MaxFrame-1)throw new IOException("Image limit");base.Write(b,offset,count);}
            public override void WriteByte(byte value){if(Position>=WebPolicy.MaxFrame-1)throw new IOException("Image limit");base.WriteByte(value);}
        }
    }
}



