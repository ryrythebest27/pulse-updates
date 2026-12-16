using System;
using System.IO;
using System.Net;
using System.Text;

namespace Pulse.PhoneWeb {
    internal static class WebPolicyChecks {
        private static int checks;
        private static void Check(bool value,string label){if(!value)throw new Exception(label);checks++;}
        private static void Reject(Action action,string label){bool failed=false;try{action();}catch{failed=true;}Check(failed,label);}
        private static WebCommand SearchCommand(string text){return WebCommand.Parse(Encoding.UTF8.GetBytes(text));}
        private static void ViewChecks(){
            Check(WebPolicy.ViewZoom("tiktok","phone")==1.25&&WebPolicy.ViewZoom("tiktok","full")==1.0,"Phone and full website use their bounded readable zooms");
            string current="https://www.tiktok.com/search?q=minecraft";
            Check(WebPolicy.ViewTarget("tiktok","full",current)==current,"Full website preserves current official search");
            Check(WebPolicy.ViewTarget("tiktok","full","https://www.tiktok.com/@example")=="https://www.tiktok.com/@example","Full website preserves an official profile page");
            Check(WebPolicy.ViewTarget("tiktok","phone",current)==WebPolicy.Home("tiktok"),"Phone feed returns to the fixed official feed");
            foreach(string value in new[]{null,"","about:blank","https://evil.example/","https://www.tiktok.com.evil.example/","https://www.tiktok.com:444/","https://user:secret@www.tiktok.com/","file:///C:/secret","javascript:alert(1)"})Check(WebPolicy.ViewTarget("tiktok","full",value)==WebPolicy.Home("tiktok"),"View fallback cannot leave official navigation policy");
            foreach(string view in new[]{null,"","desktop","FULL","phone ","https://www.tiktok.com/"})Reject(()=>WebPolicy.ViewZoom("tiktok",view),"Unknown view enum rejected");
            foreach(string app in new[]{"krillion","unknown",null})Reject(()=>WebPolicy.ViewTarget(app,"full",current),"Another app cannot select TikTok presentation");
            foreach(string view in new[]{"phone","full"})Check(SearchCommand("{\"cmd\":\"view\",\"text\":\""+view+"\"}").Text==view,"Fixed view IPC parses");
            foreach(string command in new[]{"{\"cmd\":\"view\"}","{\"cmd\":\"view\",\"text\":null}","{\"cmd\":\"view\",\"text\":true}","{\"cmd\":\"view\",\"text\":\"desktop\"}","{\"cmd\":\"view\",\"text\":\"full\",\"url\":\"https://evil.example/\"}","{\"cmd\":\"view\",\"text\":\"phone\",\"text\":\"full\"}"})Reject(()=>SearchCommand(command),"Malformed view IPC rejected");
            Check(WebPolicy.ZoomFor("krillion")==1.75&&WebPolicy.Route("krillion","party")=="https://krillion.io/party","Krillion presentation and fixed routes stay unchanged");
        }
        private static void SearchChecks(){
            const string prefix="https://www.tiktok.com/search?q=";
            Check(WebPolicy.Search("tiktok","redstone builds")==prefix+"redstone%20builds","Search spaces use one encoded term");
            Check(WebPolicy.Search("tiktok","  redstone  ")==prefix+"redstone","Search trims normal surrounding whitespace");
            Check(WebPolicy.Search("tiktok","a&b?x=1#frag+20%")==prefix+"a%26b%3Fx%3D1%23frag%2B20%25","Search separators cannot inject a second parameter or fragment");
            Check(WebPolicy.Search("tiktok","caf\u00e9 \u96ea \ud83d\udc8e")==prefix+"caf%C3%A9%20%E9%9B%AA%20%F0%9F%92%8E","Search Unicode is escaped as UTF8 including supplementary characters");
            string enteredUrl="https://evil.example/a?q=x&next=https://other.example/#frag";
            var target=new Uri(WebPolicy.Search("tiktok",enteredUrl));
            Check(target.Scheme=="https"&&target.Host=="www.tiktok.com"&&target.AbsolutePath=="/search"&&target.IsDefaultPort&&target.UserInfo.Length==0&&target.Fragment.Length==0,"A URL entered as a term keeps the fixed official target");
            Check(target.Query.StartsWith("?q=")&&Uri.UnescapeDataString(target.Query.Substring(3))==enteredUrl&&WebPolicy.TopLevel("tiktok",target.AbsoluteUri),"Normal URL searches are encoded terms rather than forbidden or navigated");
            string injection="\"</script><script>alert(1)</script>";
            Check(WebPolicy.Search("tiktok",injection)==prefix+Uri.EscapeDataString(injection)&&!WebPolicy.Search("tiktok",injection).Contains("<"),"Markup is encoded into the term without interpretation");
            Check(WebPolicy.Search("tiktok",new string('a',96))==prefix+new string('a',96),"Exactly96UTF16 units accepted");
            Check(WebPolicy.Search("tiktok",new string('a',94)+"\ud83d\udc8e").EndsWith("%F0%9F%92%8E"),"A complete surrogate pair fits the96unit boundary");
            foreach(string app in new[]{"krillion","unknown","TikTok","",null})Reject(()=>WebPolicy.Search(app,"redstone"),"Search rejects cross/unknown apps");
            foreach(string term in new[]{null,""," ","\u2003\u2003",new string('a',97),new string('a',95)+"\ud83d\udc8e","\ud800","\udc00","\ud800x","\ud800\ud800","x\udc00"})Reject(()=>WebPolicy.Search("tiktok",term),"Search rejects empty/oversized/incomplete Unicode");
            foreach(char control in new[]{'\0','\t','\r','\n','\u007f','\u0085','\u009f'})Reject(()=>WebPolicy.Search("tiktok","x"+control+"y"),"Search rejects controls before trimming");
            var parsed=SearchCommand("{\"cmd\":\"search\",\"text\":\"  redstone \\u96ea  \"}");
            Check(parsed.Name=="search"&&WebPolicy.Search("tiktok",parsed.Text)==prefix+"redstone%20%E9%9B%AA","Fixed search IPC reaches the encoded official route");
            Check(SearchCommand("{\"cmd\":\"search\",\"text\":\""+new string('a',96)+"\"}").Text.Length==96,"Search IPC accepts exact96unit bound");
            Check(SearchCommand("{\"cmd\":\"search\",\"text\":\"\\ud83d\\udc8e\"}").Text=="\ud83d\udc8e","Search IPC retains valid supplementary Unicode");
            Check(WebPolicy.Search("tiktok",SearchCommand("{\"cmd\":\"search\",\"text\":\"\\\\ud800\"}").Text)==prefix+"%5Cud800","Literal escaped backslash plus u is normal searchable text");
            Check(WebCommand.Parse(Encoding.UTF8.GetBytes("{\"cmd\":\"text\",\"text\":\"\\ud800\"}"))!=null,"Ordinary text parser normalization is unchanged by strict search validation");
            foreach(string command in new[]{"{\"cmd\":\"search\"}","{\"cmd\":\"search\",\"text\":\"\"}","{\"cmd\":\"search\",\"text\":\" \"}","{\"cmd\":\"search\",\"text\":null}","{\"cmd\":\"search\",\"text\":5}","{\"cmd\":\"search\",\"text\":{\"nested\":1}}","{\"cmd\":\"search\",\"text\":\"x\",\"url\":\"https://evil.example/\"}","{\"cmd\":\"search\",\"text\":\"x\",\"text\":\"y\"}","{\"cmd\":\"search\",\"cmd\":\"route\",\"text\":\"x\"}","{\"cmd\":\"search\",\"te\\u0078t\":\"x\"}","{\"cmd\":\"search\",\"text\":\"\\nredstone\"}","{\"cmd\":\"search\",\"text\":\"\\u0000\"}","{\"cmd\":\"search\",\"text\":\"\\ud800\"}","{\"cmd\":\"search\",\"text\":\"\\udc00\"}","{\"cmd\":\"search\",\"text\":\"\\ud800x\"}","{\"cmd\":\"search\",\"text\":\""+new string('a',97)+"\"}"})Reject(()=>SearchCommand(command),"Malformed search IPC rejected: "+command);
            Check(WebCommand.Parse(Encoding.UTF8.GetBytes("{\"cmd\":\"text\",\"text\":\""+new string('a',256)+"\"}")).Text.Length==256,"Ordinary text retains its256unit bound");
            Check(WebCommand.Parse(Encoding.UTF8.GetBytes("{\"cmd\":\"route\",\"route\":\"party\"}")).Text=="party","Ordinary fixed routes unchanged");
            using(var packet=new MemoryStream()){
                byte[] body=Encoding.UTF8.GetBytes("{\"cmd\":\"search\",\"text\":\"snow & builds\"}");
                packet.WriteByte(0);packet.WriteByte(0);packet.WriteByte((byte)(body.Length>>8));packet.WriteByte((byte)body.Length);packet.Write(body,0,body.Length);packet.Position=0;
                Check(WebPolicy.Search("tiktok",WebCommand.Parse(WebWire.Read(packet)).Text)==prefix+"snow%20%26%20builds","Real length-framed search IPC has exact encoded output");
            }
        }
        public static int Main(string[] args){
            SearchChecks();
            ViewChecks();
            foreach(string address in new[]{"127.0.0.1","0.0.0.0","10.1.2.3","172.16.0.1","172.31.255.1","192.168.1.1","169.254.169.254","100.64.0.1","224.0.0.1","255.255.255.255","::1","::","fc00::1","fe80::1","::ffff:127.0.0.1"})Check(!WebPolicy.PublicAddress(IPAddress.Parse(address)),"Private address rejected");
            foreach(string address in new[]{"8.8.8.8","1.1.1.1","2606:4700:4700::1111"})Check(WebPolicy.PublicAddress(IPAddress.Parse(address)),"Public address accepted");
            foreach(string url in new[]{"file:///C:/secret","http://krillion.io/","https://localhost/","https://local/","https://pc.local/","https://pc.internal/","https://192.168.1.2/","https://127.1/","https://[::1]/","https://user:secret@krillion.io/","https://krillion.io:444/","javascript:alert(1)","data:text/html,x","ms-settings:privacy"})Check(!WebPolicy.PublicHttps(url),"Unsafe URL rejected");
            Check(WebPolicy.ZoomFor("tiktok")==1.25,"TikTok fits full host width");Check(WebPolicy.ZoomFor("krillion")==1.75,"Krillion keeps existing zoom");Reject(()=>WebPolicy.ZoomFor("unknown"),"Unknown app cannot select a presentation mode");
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
