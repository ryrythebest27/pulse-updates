using System;
using System.Collections.Generic;
using System.IO;
using System.Net;
using System.Threading.Tasks;
using System.Text.RegularExpressions;
using System.Web.Script.Serialization;
using System.Runtime.InteropServices;

namespace Pulse.PhoneWeb {
    internal static class WebPolicy {
        internal const int Width=560,Height=936,MaxCommand=4096,MaxFrame=4*1024*1024;
        internal static double ZoomFor(string app) { if(app=="tiktok")return 1.25;if(app=="krillion")return 1.75;throw new InvalidDataException("Unknown web app"); }
        internal static string Home(string app) { if(app=="tiktok")return "https://www.tiktok.com/foryou";if(app=="krillion")return "https://krillion.io/";throw new InvalidDataException("Unknown web app"); }
        internal static string Route(string app,string route) { if(route=="home")return Home(app);if(app=="krillion"&&route=="party")return "https://krillion.io/party";if(app=="tiktok"&&route=="upload")return "https://www.tiktok.com/upload";if(app=="tiktok"&&route=="account")return "https://www.tiktok.com/setting";if(app=="tiktok"&&route=="messages")return "https://www.tiktok.com/messages";if(app=="tiktok"&&route=="following")return "https://www.tiktok.com/following";throw new InvalidDataException("Unknown page"); }
        /** Fixed official search route. A URL entered as a term is encoded, never navigated. */
        internal static string Search(string app,string query) {
            if(app!="tiktok")throw new InvalidDataException("Search is unavailable for this app");
            if(query==null||query.Length<1||query.Length>96)throw new InvalidDataException("Search text bounds");
            for(int i=0;i<query.Length;i++) {
                char c=query[i];if(char.IsControl(c))throw new InvalidDataException("Search control text");
                if(char.IsHighSurrogate(c)){if(i+1>=query.Length||!char.IsLowSurrogate(query[i+1]))throw new InvalidDataException("Search Unicode");i++;}
                else if(char.IsLowSurrogate(c))throw new InvalidDataException("Search Unicode");
            }
            string term=query.Trim();if(term.Length==0)throw new InvalidDataException("Empty search text");
            return "https://www.tiktok.com/search?q="+Uri.EscapeDataString(term);
        }
        internal static double ViewZoom(string app,string view){if(app!="tiktok")throw new InvalidDataException("View unavailable for this app");if(view=="phone")return 1.25;if(view=="full")return 1.0;throw new InvalidDataException("Unknown website view");}
        internal static string ViewTarget(string app,string view,string current){ViewZoom(app,view);return view=="phone"||!TopLevel(app,current)?Home(app):current;}
        internal static bool PublicAddress(IPAddress address) {
            if(IPAddress.IsLoopback(address))return false;
            if(address.IsIPv4MappedToIPv6)address=address.MapToIPv4();
            byte[] b=address.GetAddressBytes();
            if(b.Length==4)return b[0]!=0&&b[0]!=10&&b[0]!=127&&b[0]<224&&!(b[0]==169&&b[1]==254)&&!(b[0]==172&&b[1]>=16&&b[1]<=31)&&!(b[0]==192&&(b[1]==168||b[1]==0))&&!(b[0]==100&&b[1]>=64&&b[1]<=127)&&!(b[0]==198&&(b[1]==18||b[1]==19));
            return b.Length==16&&!address.IsIPv6LinkLocal&&!address.IsIPv6SiteLocal&&!address.IsIPv6Multicast&&b[0]!=0&&(b[0]&0xfe)!=0xfc;
        }
        internal static bool PublicHttps(string text) {
            Uri u;if(text==null||text.Length>8192||!Uri.TryCreate(text,UriKind.Absolute,out u)||u.Scheme!="https"||!u.IsDefaultPort||u.UserInfo.Length!=0)return false;
            string host=u.DnsSafeHost.TrimEnd('.').ToLowerInvariant();IPAddress ip;
            if(IPAddress.TryParse(host,out ip))return PublicAddress(ip);
            if(host.IndexOf('.')<0||host=="localhost"||host.EndsWith(".localhost")||host.EndsWith(".local")||host.EndsWith(".internal")||host.EndsWith(".lan")||host.EndsWith(".home"))return false;
            return true;
        }
        internal static bool TopLevel(string app,string text) {
            if(!PublicHttps(text))return false;string h=new Uri(text).DnsSafeHost.ToLowerInvariant();
            return app=="tiktok"&&(h=="www.tiktok.com"||h=="m.tiktok.com"||h=="tiktok.com")||app=="krillion"&&(h=="krillion.io"||h=="www.krillion.io");
        }
        internal static bool AllowPopup(string app,string current,string frame,string target,bool userInitiated){return app=="tiktok"&&userInitiated&&TopLevel(app,current)&&TopLevel(app,frame)&&TopLevel(app,target);}
        internal static bool UploadPage(string app,string text){
            if(app!="tiktok"||!TopLevel(app,text))return false;var uri=new Uri(text);return uri.Host=="www.tiktok.com"&&(uri.AbsolutePath=="/upload"||uri.AbsolutePath=="/upload/"||uri.AbsolutePath=="/tiktokstudio/upload"||uri.AbsolutePath=="/tiktokstudio/upload/");
        }
        internal static bool MessagesPage(string app,string text){if(app!="tiktok"||!TopLevel(app,text))return false;string path=new Uri(text).AbsolutePath;return path=="/messages"||path.StartsWith("/messages/",StringComparison.Ordinal);}
        internal static bool LoginPage(string app,string text){if(app!="tiktok"||!TopLevel(app,text))return false;string path=new Uri(text).AbsolutePath;return path=="/login"||path.StartsWith("/login/",StringComparison.Ordinal);}
        internal static bool AccountPage(string app,string text){if(app!="tiktok"||!TopLevel(app,text))return false;string path=new Uri(text).AbsolutePath;return path=="/setting"||path=="/setting/";}
        internal static string PageIntent(string app,string text){return MessagesPage(app,text)?"messages":AccountPage(app,text)?"account":"";}
        /** Route classification only: this never asserts account access or delivery. */
        internal static string RouteOutcome(string app,string intent,string text){if(app!="tiktok"||(intent!="messages"&&intent!="account"))throw new InvalidDataException("Unknown page intent");bool match=intent=="messages"?MessagesPage(app,text):AccountPage(app,text);return match?intent+"-ready":LoginPage(app,text)?intent+"-login-required":intent+"-redirected";}
        internal static string MessagesOutcome(string app,string text){return RouteOutcome(app,"messages",text);}
        internal static double PageZoom(string app,string view,string source){double zoom=ViewZoom(app,view);return view=="full"&&PageIntent(app,source).Length!=0?.5:zoom;}
        /** Autoplay is a presentation permission, never a grant for a device or external frame. */
        internal static bool AllowAutoplay(string app,string currentPageUri,string requestUri) {
            return TopLevel(app,currentPageUri)&&TopLevel(app,requestUri);
        }
        // CoreWebView2PermissionKind.Autoplay is the stable SDK value 9.
        internal const int AutoplayPermission=9;
        internal static bool AllowPermission(string app,string currentPageUri,string requestUri,int permission) {
            return permission==AutoplayPermission&&AllowAutoplay(app,currentPageUri,requestUri);
        }
        /** Fixed host screenshot reply; no page-supplied method, selector or image dimensions. */
        internal static byte[] DecodeScreenshot(string reply){
            int maximum=((MaxFrame-1+2)/3)*4;
            if(reply==null||reply.Length>maximum+128)throw new InvalidDataException("Screenshot reply bound");
            var match=Regex.Match(reply,@"\A[ \t\r\n]*\{[ \t\r\n]*""data""[ \t\r\n]*:[ \t\r\n]*""([A-Za-z0-9+/]*={0,2})""[ \t\r\n]*\}[ \t\r\n]*\z",RegexOptions.CultureInvariant,TimeSpan.FromSeconds(1));
            if(!match.Success)throw new InvalidDataException("Screenshot reply fields");string text=match.Groups[1].Value;
            return DecodePng(text);
        }
        internal static byte[] DecodePng(string text){
            int maximum=((MaxFrame-1+2)/3)*4;
            if(text==null||text.Length>maximum||text.Length%4!=0)throw new InvalidDataException("Screenshot base64 bound");
            byte[] bytes;try{bytes=Convert.FromBase64String(text);}catch(FormatException){throw new InvalidDataException("Screenshot base64");}
            if(bytes.Length<33||bytes.Length>MaxFrame-1||Convert.ToBase64String(bytes)!=text)throw new InvalidDataException("Screenshot bytes");
            byte[] signature={137,80,78,71,13,10,26,10};for(int i=0;i<signature.Length;i++)if(bytes[i]!=signature[i])throw new InvalidDataException("Screenshot PNG");
            if(bytes[8]!=0||bytes[9]!=0||bytes[10]!=0||bytes[11]!=13||bytes[12]!=73||bytes[13]!=72||bytes[14]!=68||bytes[15]!=82)throw new InvalidDataException("Screenshot IHDR");
            int width=(bytes[16]<<24)|(bytes[17]<<16)|(bytes[18]<<8)|bytes[19],height=(bytes[20]<<24)|(bytes[21]<<16)|(bytes[22]<<8)|bytes[23];
            if(width!=Width||height!=Height)throw new InvalidDataException("Screenshot dimensions");return bytes;
        }

        internal const int StreamEventMaximum=((MaxFrame-1+2)/3)*4+4096;
        internal static bool UnsupportedApi(Exception error){
            if(error is ArgumentException||error is NotImplementedException)return true;
            var com=error as COMException;if(com==null)return false;uint code=unchecked((uint)com.HResult);
            return code==0x80004001||code==0x80004002||code==0x80070032||code==0x80070057;
        }
        /** Core CDP is the source, not page messages. Bound JSON first and reject
         * duplicate/escaped keys before the framework parser can erase evidence. */
        internal static WebScreencastFrame DecodeScreencast(string reply){
            if(reply==null||reply.Length>StreamEventMaximum)throw new InvalidDataException("Stream event bound");
            var objects=new Stack<HashSet<string>>();int nodes=0;
            for(int i=0;i<reply.Length;i++){
                char c=reply[i];
                if(c=='['||c==']')throw new InvalidDataException("Stream arrays");
                if(c=='{'){if(objects.Count>=4||++nodes>64)throw new InvalidDataException("Stream depth");objects.Push(new HashSet<string>());}
                else if(c=='}'){if(objects.Count==0)throw new InvalidDataException("Stream object");objects.Pop();}
                else if(c=='"'){
                    int begin=++i;bool escaped=false,ended=false;
                    for(;i<reply.Length;i++){char part=reply[i];if(part<' ')throw new InvalidDataException("Stream text");if(part=='\\'){escaped=true;i++;continue;}if(part=='"'){ended=true;break;}}
                    if(!ended)throw new InvalidDataException("Stream string");int next=i+1;while(next<reply.Length&&char.IsWhiteSpace(reply[next]))next++;
                    if(next<reply.Length&&reply[next]==':'){if(escaped||i-begin>64||objects.Count==0||!objects.Peek().Add(reply.Substring(begin,i-begin)))throw new InvalidDataException("Stream duplicate key");}
                }
            }
            if(objects.Count!=0)throw new InvalidDataException("Stream incomplete");
            var parser=new JavaScriptSerializer{MaxJsonLength=StreamEventMaximum,RecursionLimit=6};
            var body=parser.DeserializeObject(reply) as Dictionary<string,object>;
            if(body==null||body.Count!=3||!body.ContainsKey("data")||!body.ContainsKey("sessionId")||!body.ContainsKey("metadata")||!(body["data"] is string)||!(body["sessionId"] is int)||(int)body["sessionId"]<0)throw new InvalidDataException("Stream fields");
            var metadata=body["metadata"] as Dictionary<string,object>;if(metadata==null||metadata.Count>16)throw new InvalidDataException("Stream metadata");
            foreach(var value in metadata.Values){if(!(value is int)&&!(value is long)&&!(value is double)&&!(value is decimal))throw new InvalidDataException("Stream metadata value");double number=Convert.ToDouble(value);if(double.IsNaN(number)||double.IsInfinity(number))throw new InvalidDataException("Stream metadata number");}
            return new WebScreencastFrame(DecodePng((string)body["data"]),(int)body["sessionId"]);
        }
        private sealed class Entry {internal bool Allowed;internal DateTime At;}
        private static readonly Dictionary<string,Entry> DnsCache=new Dictionary<string,Entry>();
        internal static async Task<bool> PublicNetworkAsync(string text) {
            if(!PublicHttps(text))return false;string host=new Uri(text).DnsSafeHost;
            lock(DnsCache){Entry old;if(DnsCache.TryGetValue(host,out old)&&DateTime.UtcNow-old.At<TimeSpan.FromMinutes(2))return old.Allowed;}
            bool allowed=false;
            try {Task<IPAddress[]> dns=Dns.GetHostAddressesAsync(host);if(await Task.WhenAny(dns,Task.Delay(2000))==dns){IPAddress[] values=await dns;allowed=values.Length>0;foreach(var value in values)if(!PublicAddress(value))allowed=false;}}
            catch {allowed=false;}
            lock(DnsCache){if(DnsCache.Count>=512)DnsCache.Clear();DnsCache[host]=new Entry{Allowed=allowed,At=DateTime.UtcNow};}return allowed;
        }
        internal static string Profile(string text,string app) {
            string full=Path.GetFullPath(text);DirectoryInfo leaf=new DirectoryInfo(full);Guid account;
            if(leaf.Name!=app||leaf.Parent==null||!Guid.TryParseExact(leaf.Parent.Name,"D",out account)||leaf.Parent.Parent==null||leaf.Parent.Parent.Name!="pulse-web")throw new InvalidDataException("Unexpected browser profile");
            for(DirectoryInfo d=leaf;d!=null;d=d.Parent)if(d.Exists&&(d.Attributes&FileAttributes.ReparsePoint)!=0)throw new InvalidDataException("Linked browser profile");
            Directory.CreateDirectory(full);return full;
        }
    }


    internal sealed class WebScreencastFrame {
        internal readonly byte[] Png;internal readonly int Session;
        internal WebScreencastFrame(byte[] png,int session){Png=png;Session=session;}
    }
    /** One pending image plus a current writer. Closed state cannot
     * publish late callbacks; fallback is selected only by UnsupportedApi. */
    internal sealed class WebStreamState {
        private readonly object gate=new object();private WebScreencastFrame pending;
        private bool starting,running,unsupported,closed,failed,writing,hadFrame,ack;
        private long began,ackAt;
        internal bool Starting{get{lock(gate)return starting;}}
        internal bool Unsupported{get{lock(gate)return unsupported;}}
        internal bool Closed{get{lock(gate)return closed;}}
        internal bool Failed{get{lock(gate)return failed;}}
        internal bool HasPending{get{lock(gate)return pending!=null;}}
        internal bool Writing{get{lock(gate)return writing;}}
        internal bool CanAccept{get{lock(gate)return !closed&&(starting||running)&&pending==null;}}
        internal bool Begin(long now){lock(gate){if(closed||starting||running||unsupported)return false;starting=true;began=now;return true;}}
        internal void Started(){lock(gate){if(closed)return;if(!starting)throw new InvalidDataException("Stream start state");starting=false;running=true;}}
        internal void UseFallback(){lock(gate){if(closed)return;if(!starting||hadFrame)throw new InvalidDataException("Stream fallback state");starting=false;unsupported=true;}}
        internal bool Publish(WebScreencastFrame frame){lock(gate){if(closed)return false;if(frame==null||frame.Png==null||frame.Png.Length<33||frame.Png.Length>=WebPolicy.MaxFrame||frame.Session<0||pending!=null||(!starting&&!running))throw new InvalidDataException("Stream slot bound");pending=frame;hadFrame=true;return true;}}
        internal bool Take(out WebScreencastFrame frame){lock(gate){frame=null;if(closed||writing||pending==null)return false;frame=pending;pending=null;writing=true;return true;}}
        internal void Written(){lock(gate){writing=false;}}
        internal void BeginAck(long now){lock(gate){if(closed)return;if(ack)throw new InvalidDataException("Stream ACK overlap");ack=true;ackAt=now;}}
        internal void EndAck(){lock(gate){ack=false;}}
        internal bool TimedOut(long now){lock(gate)return !closed&&((starting||running&&!hadFrame)&&now-began>=5000||ack&&now-ackAt>=5000);}
        internal void Close(bool invalid){lock(gate){closed=true;failed|=invalid;starting=running=ack=false;pending=null;}}
        internal static bool HeartbeatDue(long now,long last){return now>=last&&now-last>=3000;}
    }

    /** Monotonic, single-capture pacing. Late timers never queue catch-up captures. */
    internal sealed class WebCaptureBudget {
        internal const int MinIntervalMilliseconds=34,MaxIntervalMilliseconds=200;
        private const int RestMilliseconds=8;
        private long nextDue,lastStart;
        private bool started,inFlight,measured;
        private double averageCost;
        private int interval=MinIntervalMilliseconds;
        internal int IntervalMilliseconds {get{return interval;}}
        internal bool InFlight {get{return inFlight;}}
        private static long After(long at,int delay){return at>long.MaxValue-delay?long.MaxValue:at+delay;}
        internal bool TryBegin(long now,bool outputPending) {
            if(now<0||inFlight||outputPending||now<nextDue)return false;
            started=true;inFlight=true;lastStart=now;nextDue=After(now,interval);return true;
        }
        internal void Complete(long now) {
            if(!inFlight)return;
            now=Math.Max(lastStart,now);
            double cost=Math.Min(10000,Math.Max(1,now-lastStart));
            averageCost=measured?averageCost*.8+cost*.2:cost;measured=true;
            int desired=(int)Math.Min(MaxIntervalMilliseconds,Math.Max(MinIntervalMilliseconds,Math.Ceiling((averageCost*11+80)/10)));
            interval=desired>=interval?desired:Math.Max(desired,interval-16);
            nextDue=Math.Max(After(lastStart,interval),After(now,RestMilliseconds));inFlight=false;
        }
        internal void RequestRefresh(long now) {
            if(now<0)return;
            // Continuous capture is already scheduled. Input must preserve both pacing and post-capture rest.
            if(!started)nextDue=Math.Min(nextDue,now);
        }
    }
}
