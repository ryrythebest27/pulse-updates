using System;
using System.Collections.Generic;
using System.IO;
using System.Net;
using System.Threading.Tasks;

namespace Pulse.PhoneWeb {
    internal static class WebPolicy {
        internal const int Width=560,Height=936,MaxCommand=4096,MaxFrame=4*1024*1024;
        internal const double Zoom=1.75;
        internal static string Home(string app) { if(app=="tiktok")return "https://www.tiktok.com/";if(app=="krillion")return "https://krillion.io/";throw new InvalidDataException("Unknown web app"); }
        internal static string Route(string app,string route) { if(route=="home")return Home(app);if(app=="krillion"&&route=="party")return "https://krillion.io/party";throw new InvalidDataException("Unknown page"); }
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
}
