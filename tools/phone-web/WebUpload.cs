using System;
using System.Collections.Generic;
using System.IO;
using System.Security.Cryptography;
using System.Text.RegularExpressions;
using System.Web.Script.Serialization;

namespace Pulse.PhoneWeb {
    internal sealed class UploadRequest {
        internal string Ticket,Frame,Document;internal int Node;internal long Epoch,Expires;
    }
    /** One native selection grant, never a general filesystem or page-message API. */
    internal sealed class WebUpload {
        internal const long Lifetime=120000,MaximumVideo=1024L*1024*1024;
        private UploadRequest pending;
        internal bool Pending{get{return pending!=null;}}
        internal static bool Ticket(string value){return value!=null&&Regex.IsMatch(value,@"\A[0-9a-f]{32}\z",RegexOptions.CultureInvariant);}
        internal static bool RecentGesture(long now,long gesture){return now>=0&&gesture>=0&&now>=gesture&&now-gesture<=2000;}
        internal string Issue(int node,string frame,string document,long epoch,long now){
            if(pending!=null||node<=0||string.IsNullOrEmpty(frame)||!WebPolicy.UploadPage("tiktok",document)||now<0||now>long.MaxValue-Lifetime)throw new InvalidDataException("Upload request rejected");
            byte[] bytes=new byte[16];using(var rng=RandomNumberGenerator.Create())rng.GetBytes(bytes);string ticket=BitConverter.ToString(bytes).Replace("-","").ToLowerInvariant();
            pending=new UploadRequest{Ticket=ticket,Node=node,Frame=frame,Document=document,Epoch=epoch,Expires=now+Lifetime};return ticket;
        }
        internal UploadRequest Take(string ticket,string document,long epoch,long now){
            if(pending==null||!Ticket(ticket)||!string.Equals(ticket,pending.Ticket,StringComparison.Ordinal))return null;
            var value=pending;pending=null;
            return now>=0&&now<value.Expires&&value.Epoch==epoch&&value.Document==document&&WebPolicy.UploadPage("tiktok",document)?value:null;
        }
        internal bool Expire(long now){if(pending!=null&&now>=pending.Expires){pending=null;return true;}return false;}
        internal void Clear(){pending=null;}
        private static Dictionary<string,object> Object(string raw,int maximum){if(raw==null||raw.Length>maximum)throw new InvalidDataException("Upload metadata bound");var value=new JavaScriptSerializer{MaxJsonLength=maximum,RecursionLimit=16}.DeserializeObject(raw) as Dictionary<string,object>;if(value==null)throw new InvalidDataException("Upload metadata object");return value;}
        internal static void Chooser(string raw,out int node,out string frame){
            node=0;frame=null;var value=Object(raw,4096);object n,f,m;if(value.TryGetValue("backendNodeId",out n)&&n is int&&(int)n>0)node=(int)n;
            if(value.Count!=3||!value.TryGetValue("backendNodeId",out n)||!(n is int)||(int)n<=0||!value.TryGetValue("frameId",out f)||!(f is string)||!Regex.IsMatch((string)f,@"\A[A-Za-z0-9_-]{1,128}\z")||!value.TryGetValue("mode",out m)||!(m is string)||((string)m!="selectSingle"&&(string)m!="selectMultiple"))throw new InvalidDataException("Video chooser required");node=(int)n;frame=(string)f;
        }
        internal static bool VideoInput(string raw,int expected){
            var data=Object(raw,16384);object v;if(!data.TryGetValue("node",out v))return false;var node=v as Dictionary<string,object>;object id,name,attributes;
            if(node==null||!node.TryGetValue("backendNodeId",out id)||!(id is int)||(int)id!=expected||!node.TryGetValue("nodeName",out name)||!string.Equals(name as string,"INPUT",StringComparison.OrdinalIgnoreCase)||!node.TryGetValue("attributes",out attributes))return false;
            var list=attributes as object[];if(list==null||list.Length>128||list.Length%2!=0)return false;var attrs=new Dictionary<string,string>(StringComparer.OrdinalIgnoreCase);
            for(int i=0;i<list.Length;i+=2){string key=list[i] as string,text=list[i+1] as string;if(key==null||text==null||key.Length>128||text.Length>4096||attrs.ContainsKey(key))return false;attrs.Add(key,text);}
            string type,accept;if(!attrs.TryGetValue("type",out type)||!type.Equals("file",StringComparison.OrdinalIgnoreCase)||attrs.ContainsKey("directory")||attrs.ContainsKey("webkitdirectory")||!attrs.TryGetValue("accept",out accept)||accept.Length>256)return false;
            foreach(string token in accept.Split(',')){string item=token.Trim().ToLowerInvariant();if(item==".mp4"||item.StartsWith("video/",StringComparison.Ordinal))return true;}return false;
        }
        internal static bool OfficialFrame(string raw,string expected){
            var data=Object(raw,65536);object tree;if(!data.TryGetValue("frameTree",out tree))return false;var queue=new Queue<object>();queue.Enqueue(tree);int count=0;
            while(queue.Count>0){if(++count>32)return false;var entry=queue.Dequeue() as Dictionary<string,object>;object frame,children;if(entry==null||!entry.TryGetValue("frame",out frame))return false;var info=frame as Dictionary<string,object>;object id,url;if(info==null||!info.TryGetValue("id",out id)||!info.TryGetValue("url",out url))return false;if((id as string)==expected)return WebPolicy.UploadPage("tiktok",url as string);if(entry.TryGetValue("childFrames",out children)){var nodes=children as object[];if(nodes==null||nodes.Length>32)return false;foreach(var child in nodes)queue.Enqueue(child);}}return false;
        }
        internal static string ClipsRoot(string profile){
            var directory=new DirectoryInfo(Path.GetFullPath(profile));Guid account;
            if(directory.Name!="tiktok"||directory.Parent==null||!Guid.TryParseExact(directory.Parent.Name,"D",out account)||directory.Parent.Name!=account.ToString("D")||directory.Parent.Parent==null||directory.Parent.Parent.Name!="pulse-web"||directory.Parent.Parent.Parent==null)throw new InvalidDataException("Upload account scope");
            return Path.Combine(directory.Parent.Parent.Parent.FullName,"pulse-clips",account.ToString("D"));
        }
        internal static FileStream OpenVideo(string profile,string selected,out string canonical){
            if(selected==null||selected.Length>768||!Regex.IsMatch(selected,@"\A[A-Za-z]:[\\/]"))throw new InvalidDataException("Local clip path required");
            foreach(char c in selected)if(char.IsControl(c))throw new InvalidDataException("Clip path text");
            canonical=Path.GetFullPath(selected);string root=ClipsRoot(profile),name=Path.GetFileName(canonical);Guid id;
            if(!string.Equals(Path.GetDirectoryName(canonical),root,StringComparison.OrdinalIgnoreCase)||!name.EndsWith(".mp4",StringComparison.Ordinal)||!Guid.TryParseExact(name.Substring(0,name.Length-4),"D",out id)||name!=id.ToString("D")+".mp4")throw new InvalidDataException("Choose a Pulse clip export");
            var directory=new DirectoryInfo(root);int depth=0;while(directory!=null){if(++depth>64||(File.GetAttributes(directory.FullName)&FileAttributes.ReparsePoint)!=0)throw new InvalidDataException("Clip links rejected");directory=directory.Parent;}
            var attrs=File.GetAttributes(canonical);if((attrs&(FileAttributes.ReparsePoint|FileAttributes.Directory))!=0)throw new InvalidDataException("Regular clip required");
            FileStream stream=null;try{stream=new FileStream(canonical,FileMode.Open,FileAccess.Read,FileShare.Read);if(stream.Length<32||stream.Length>MaximumVideo)throw new InvalidDataException("Clip size limit");byte[] header=new byte[12];if(stream.Read(header,0,12)!=12||header[4]!=102||header[5]!=116||header[6]!=121||header[7]!=112)throw new InvalidDataException("MP4 clip required");long box=((long)header[0]<<24)|((long)header[1]<<16)|((long)header[2]<<8)|header[3];if(box<16||box>4096||box>stream.Length)throw new InvalidDataException("MP4 header bound");stream.Position=0;return stream;}catch{if(stream!=null)stream.Dispose();throw;}
        }
    }
}
