using System;
using System.IO;
using System.Net;
using System.Text;

namespace Pulse.PhoneWeb {
    internal static class WebPolicyChecks {
        private static int checks;
        private static void Check(bool value,string label){if(!value)throw new Exception(label);checks++;}
        private static void Reject(Action action,string label){bool failed=false;try{action();}catch{failed=true;}Check(failed,label);}
        public static int Main(string[] args){
            foreach(string address in new[]{"127.0.0.1","0.0.0.0","10.1.2.3","172.16.0.1","172.31.255.1","192.168.1.1","169.254.169.254","100.64.0.1","224.0.0.1","255.255.255.255","::1","::","fc00::1","fe80::1","::ffff:127.0.0.1"})Check(!WebPolicy.PublicAddress(IPAddress.Parse(address)),"Private address rejected");
            foreach(string address in new[]{"8.8.8.8","1.1.1.1","2606:4700:4700::1111"})Check(WebPolicy.PublicAddress(IPAddress.Parse(address)),"Public address accepted");
            foreach(string url in new[]{"file:///C:/secret","http://krillion.io/","https://localhost/","https://local/","https://pc.local/","https://pc.internal/","https://192.168.1.2/","https://127.1/","https://[::1]/","https://user:secret@krillion.io/","https://krillion.io:444/","javascript:alert(1)","data:text/html,x","ms-settings:privacy"})Check(!WebPolicy.PublicHttps(url),"Unsafe URL rejected");
            Check(WebPolicy.ZoomFor("tiktok")==1.0,"TikTok fits full host width");Check(WebPolicy.ZoomFor("krillion")==1.75,"Krillion keeps existing zoom");Reject(()=>WebPolicy.ZoomFor("unknown"),"Unknown app cannot select a presentation mode");
            Check(WebPolicy.TopLevel("tiktok","https://www.tiktok.com/explore"),"Official TikTok accepted");Check(WebPolicy.TopLevel("krillion","https://krillion.io/party"),"Official Puffer Party accepted");
            var feed=WebCommand.Parse(Encoding.UTF8.GetBytes("{\"cmd\":\"route\",\"route\":\"home\"}"));
            string landing=WebPolicy.Route("tiktok",feed.Text);var feedUri=new Uri(landing);
            Check(feed.Name=="route"&&feed.Text=="home","Existing fixed home command drives Feed navigation");
            Check(feedUri.AbsolutePath=="/foryou"&&feedUri.Host=="www.tiktok.com","Feed entry requests the video feed rather than an informational root redirect");
            Check(feedUri.Scheme=="https"&&feedUri.IsDefaultPort&&feedUri.UserInfo.Length==0&&feedUri.Query.Length==0&&feedUri.Fragment.Length==0&&WebPolicy.TopLevel("tiktok",landing),"Feed target stays on fixed credential-free official HTTPS");
            Check(WebPolicy.Home("tiktok")==landing,"Startup and the Feed recovery button use the same target");
            Check(WebPolicy.Route("krillion","home")==WebPolicy.Home("krillion"),"Other app home routing is unchanged");
            Check(WebPolicy.TopLevel("tiktok","https://www.tiktok.com/about"),"Official information pages are still legal ordinary navigation");
            Reject(()=>WebPolicy.Route("tiktok","party"),"Feed command cannot cross into another app route");
            Reject(()=>WebPolicy.Route("tiktok","https://www.tiktok.com/about"),"Received routes cannot supply arbitrary official URLs");
            Reject(()=>WebCommand.Parse(Encoding.UTF8.GetBytes("{\"cmd\":\"route\",\"route\":\"about\"}")),"About is not an injected fixed command");
            Reject(()=>WebPolicy.Home("unknown"),"Unknown apps cannot select a home URL");
            foreach(string url in new[]{"https://krillion.io.evil.example/","https://evil.example/?site=krillion.io","https://www.tiktok.com.evil.example/","https://accounts.google.com/","https://shop.krillion.io/"})Check(!WebPolicy.TopLevel("krillion",url)&&!WebPolicy.TopLevel("tiktok",url),"External navigation rejected");
            Check(WebPolicy.Route("krillion","party")=="https://krillion.io/party","Fixed route selected");Reject(()=>WebPolicy.Route("tiktok","party"),"Cross-app route rejected");Reject(()=>WebPolicy.Route("krillion","https://evil.example/"),"Arbitrary URL command rejected");
            foreach(string command in new[]{"{\"cmd\":\"ping\"}","{\"cmd\":\"click\",\"x\":5,\"y\":8}","{\"cmd\":\"wheel\",\"x\":0,\"y\":935,\"delta\":-500}","{\"cmd\":\"text\",\"text\":\"hello \\u2764\"}","{\"cmd\":\"key\",\"key\":\"BACKSPACE\"}","{\"cmd\":\"mute\",\"value\":true}","{\"cmd\":\"route\",\"route\":\"party\"}"})Check(WebCommand.Parse(Encoding.UTF8.GetBytes(command))!=null,"Fixed command parses");
            foreach(string command in new[]{"[]","{\"cmd\":\"ping\",\"cmd\":\"quit\"}","{\"cmd\":\"ping\",\"extra\":1}","{\"cmd\":\"click\",\"x\":560,\"y\":0}","{\"cmd\":\"click\",\"x\":1.5,\"y\":0}","{\"cmd\":\"text\",\"text\":\"\\u0000\"}","{\"cmd\":\"script\",\"text\":\"alert(1)\"}","{\"cmd\":\"key\",\"key\":\"CTRLV\"}","{\"cmd\":\"route\",\"route\":\"file:///secret\"}","{\"cmd\":\"text\",\"text\":{\"nested\":1}}","{\"c\\u006dd\":\"ping\"}"})Reject(()=>WebCommand.Parse(Encoding.UTF8.GetBytes(command)),"Malformed command rejected");
            Reject(()=>WebCommand.Parse(new byte[]{255}),"Invalid UTF8 rejected");Reject(()=>WebCommand.Parse(new byte[WebPolicy.MaxCommand+1]),"Oversize command rejected");
            using(var ms=new MemoryStream()){WebWire.Write(ms,2,new byte[]{65,66});byte[] data=ms.ToArray();Check(data.Length==7&&data[3]==3&&data[4]==2,"Big-endian output framing");}
            foreach(byte[] packet in new[]{new byte[]{0,0,0,0},new byte[]{0,0,16,1},new byte[]{0,0,0,3,1}})Reject(()=>WebWire.Read(new MemoryStream(packet)),"Truncated/oversize frame rejected");
            Reject(()=>WebPolicy.Profile(Path.Combine(args[0],"wrong"),"krillion"),"Profile cannot be an arbitrary folder");
            Console.WriteLine("WEB POLICY CHECKS="+checks+" PASS");return 0;
        }
    }
}
