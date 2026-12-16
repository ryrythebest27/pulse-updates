using System;
using System.Collections.Generic;
using System.Drawing;
using System.IO;
using System.Runtime.InteropServices;
using System.Text;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using System.Web.Script.Serialization;
using System.Windows.Forms;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace Pulse.PhoneWeb {
    /** Test-only local document, with no links, forms, network requests or account state. */
    internal sealed class WebInputChecks:Form {
        [DllImport("user32.dll")] private static extern bool SetProcessDPIAware();
        private WebView2 view=new WebView2();
        private readonly string profile;
        private int checks;
        private static bool passed;
        private readonly JavaScriptSerializer json=new JavaScriptSerializer();
        private readonly System.Windows.Forms.Timer deadline=new System.Windows.Forms.Timer();
        protected override bool ShowWithoutActivation{get{return true;}}
        protected override CreateParams CreateParams{get{var p=base.CreateParams;p.ExStyle|=0x08000080;return p;}}
        private void Check(bool b,string message){if(!b)throw new InvalidDataException(message);checks++;}
        private WebInputChecks(string folder){profile=folder;AutoScaleMode=AutoScaleMode.None;FormBorderStyle=FormBorderStyle.None;ClientSize=new Size(560,936);StartPosition=FormStartPosition.Manual;Location=new Point(-32000,-32000);ShowInTaskbar=false;view.Dock=DockStyle.Fill;Controls.Add(view);deadline.Interval=20000;deadline.Tick+=delegate{Console.WriteLine("WEB LOCAL INPUT TIMEOUT");Close();};Shown+=async delegate{deadline.Start();await Run();};FormClosing+=delegate{deadline.Stop();view.Dispose();};}
        [STAThread] public static int Main(string[] args){SetProcessDPIAware();Application.EnableVisualStyles();Application.SetCompatibleTextRenderingDefault(false);Application.Run(new WebInputChecks(args[0]));return passed?0:1;}
        private async Task<string> Html(string selector){
            var doc=(Dictionary<string,object>)json.DeserializeObject(await view.CoreWebView2.CallDevToolsProtocolMethodAsync("DOM.getDocument","{}"));var root=(Dictionary<string,object>)doc["root"];
            var match=(Dictionary<string,object>)json.DeserializeObject(await view.CoreWebView2.CallDevToolsProtocolMethodAsync("DOM.querySelector",json.Serialize(new Dictionary<string,object>{{"nodeId",root["nodeId"]},{"selector",selector}})));
            var node=(Dictionary<string,object>)json.DeserializeObject(await view.CoreWebView2.CallDevToolsProtocolMethodAsync("DOM.getOuterHTML",json.Serialize(new Dictionary<string,object>{{"nodeId",match["nodeId"]}})));return (string)node["outerHTML"];
        }
        private Task Input(string text){return WebInput.Apply(view.CoreWebView2,WebCommand.Parse(Encoding.UTF8.GetBytes(text)),view.ZoomFactor);}
        private async Task Run(){
            try{
                var env=await CoreWebView2Environment.CreateAsync(null,profile,new CoreWebView2EnvironmentOptions());await view.EnsureCoreWebView2Async(env);view.ZoomFactor=WebPolicy.ZoomFor("krillion");var core=view.CoreWebView2;
                core.PermissionRequested+=delegate(object sender,CoreWebView2PermissionRequestedEventArgs e){e.State=CoreWebView2PermissionState.Deny;};core.ScreenCaptureStarting+=delegate(object sender,CoreWebView2ScreenCaptureStartingEventArgs e){e.Cancel=true;e.Handled=true;};core.NewWindowRequested+=delegate(object sender,CoreWebView2NewWindowRequestedEventArgs e){e.Handled=true;};core.AddWebResourceRequestedFilter("*",CoreWebView2WebResourceContext.All,CoreWebView2WebResourceRequestSourceKinds.All);core.WebResourceRequested+=delegate(object sender,CoreWebView2WebResourceRequestedEventArgs e){e.Response=env.CreateWebResourceResponse(new MemoryStream(new byte[0]),403,"Blocked","");};
                await core.CallDevToolsProtocolMethodAsync("Emulation.setFocusEmulationEnabled","{\"enabled\":true}");
                var done=new TaskCompletionSource<bool>();core.NavigationCompleted+=delegate{done.TrySetResult(true);};
                core.NavigateToString("<!doctype html><html><head><style>html,body{margin:0;background:#eff8f5;font:20px sans-serif;height:2400px}input{position:absolute;left:20px;top:300px;width:230px;height:40px;font-size:20px}#echo{position:fixed;left:10px;top:15px}#scroll{position:fixed;left:10px;top:65px}</style></head><body><div id='echo'>empty</div><div id='scroll'>0</div><input id='target' autocomplete='off'><script>document.getElementById('target').addEventListener('input',function(){document.getElementById('echo').textContent=this.value});window.addEventListener('scroll',function(){document.getElementById('scroll').textContent=String(window.scrollY)})</script></body></html>");
                if(await Task.WhenAny(done.Task,Task.Delay(10000))!=done.Task)throw new IOException("Fixture navigation timeout");await Task.Delay(250);
                await Input("{\"cmd\":\"click\",\"x\":140,\"y\":560}");await Input("{\"cmd\":\"text\",\"text\":\"PulseFixture7\"}");await Input("{\"cmd\":\"key\",\"key\":\"BACKSPACE\"}");await Task.Delay(150);
                Check((await Html("#echo")).Contains(">PulseFixture</div>"),"Zoomed click, typing and backspace reach only the local input");
                await Input("{\"cmd\":\"key\",\"key\":\"SELECTALL\"}");await Input("{\"cmd\":\"text\",\"text\":\"Replacement\"}");await Task.Delay(100);Check((await Html("#echo")).Contains(">Replacement</div>"),"Select all replaces the focused input");
                await Input("{\"cmd\":\"wheel\",\"x\":270,\"y\":500,\"delta\":550}");await Task.Delay(350);string html=await Html("#scroll");var number=Regex.Match(html,">([0-9.]+)</div>");Check(number.Success&&double.Parse(number.Groups[1].Value,System.Globalization.CultureInfo.InvariantCulture)>100,"Wheel input scrolls the local document: "+html);
                using(var png=new MemoryStream()){await core.CapturePreviewAsync(CoreWebView2CapturePreviewImageFormat.Png,png);using(var image=Image.FromStream(new MemoryStream(png.ToArray()))){Check(image.Width==560&&image.Height==936,"Native image dimensions stay exact at readable zoom");}File.WriteAllBytes(Path.Combine(Path.GetDirectoryName(profile),"web-local-input.png"),png.ToArray());}
                passed=true;Console.WriteLine("WEB LOCAL INPUT CHECKS="+checks+" PASS");
            }catch(Exception e){Console.WriteLine("WEB LOCAL INPUT FAILED "+e.GetType().Name+": "+e.Message);}
            finally{Close();}
        }
    }
}
