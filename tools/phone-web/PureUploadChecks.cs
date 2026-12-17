using System;
using System.IO;
using System.Text;

namespace Pulse.PhoneWeb {
 internal static class PureUploadChecks {
  private static int checks;
  private static void Check(bool value,string label){if(!value)throw new InvalidDataException(label);checks++;}
  private static void Reject(Action action,string label){bool failed=false;try{action();}catch{failed=true;}Check(failed,label);}
  public static int Main(string[] args){try{
   WebPolicyChecks.Main(new[]{args[0]});string page="https://www.tiktok.com/tiktokstudio/upload";
   Check(WebPolicy.Route("tiktok","upload")=="https://www.tiktok.com/upload","Fixed uploader route");Reject(()=>WebPolicy.Route("krillion","upload"),"Other app cannot open uploader");
   Check(WebPolicy.AllowPopup("tiktok",page,page,"https://www.tiktok.com/@fixture",true),"Official user popup accepted");
   foreach(string value in new[]{null,"about:blank","https://evil.example/","https://www.tiktok.com.evil.example/","http://www.tiktok.com/","https://x:secret@www.tiktok.com/","https://www.tiktok.com:444/","file:///secret"}){Check(!WebPolicy.AllowPopup("tiktok",value,page,page,true),"Bad current source denied");Check(!WebPolicy.AllowPopup("tiktok",page,value,page,true),"Bad source frame denied");Check(!WebPolicy.AllowPopup("tiktok",page,page,value,true),"Bad popup target denied");}
   Check(!WebPolicy.AllowPopup("tiktok",page,page,page,false)&&!WebPolicy.AllowPopup("krillion",page,page,page,true),"Scripted/crossapp popups denied");
   foreach(string path in new[]{"/upload","/upload/","/tiktokstudio/upload","/tiktokstudio/upload/"})Check(WebPolicy.UploadPage("tiktok","https://www.tiktok.com"+path),"Known uploader document accepted");
   foreach(string path in new[]{"/","/@fixture","/upload-evil","/tiktokstudio","/tiktokstudio/upload/other","/login"})Check(!WebPolicy.UploadPage("tiktok","https://www.tiktok.com"+path),"Other document cannot choose a file");
   Check(!WebPolicy.UploadPage("tiktok","https://m.tiktok.com/upload")&&!WebPolicy.UploadPage("krillion",page),"Upload context restricted");
   var broker=new WebUpload();string ticket=broker.Issue(3,"FRAME",page,2,100);Check(WebUpload.Ticket(ticket)&&ticket.Length==32&&broker.Pending,"Opaque bounded ticket issued");
   Reject(()=>broker.Issue(4,"FRAME",page,2,100),"Only one pending request");Check(broker.Take(new string('0',32),page,2,101)==null&&broker.Pending,"Wrong ticket cannot consume pending selection");Check(broker.Take(ticket,page,2,101)!=null&&!broker.Pending,"Matching selection consumes once");Check(broker.Take(ticket,page,2,102)==null,"Replay denied");
   ticket=broker.Issue(3,"FRAME",page,2,100);Check(broker.Take(ticket,page,3,101)==null&&!broker.Pending,"Different document epoch rejected");ticket=broker.Issue(3,"FRAME",page,2,100);Check(broker.Take(ticket,page+"?new=1",2,101)==null,"Changed URI rejected");ticket=broker.Issue(3,"FRAME",page,2,100);Check(broker.Take(ticket,page,2,120100)==null,"Hard expiry enforced");ticket=broker.Issue(3,"FRAME",page,2,100);Check(!broker.Expire(120099)&&broker.Expire(120100)&&!broker.Pending,"Expiry boundary");
   ticket=broker.Issue(3,"FRAME",page,2,100);broker.Clear();Check(!broker.Pending&&broker.Take(ticket,page,2,101)==null,"Navigation/close clears grant");
   Check(WebUpload.RecentGesture(2000,0)&&!WebUpload.RecentGesture(2001,0)&&!WebUpload.RecentGesture(5,-1)&&!WebUpload.RecentGesture(1,2),"Gesture is bounded and monotonic");
   int node;string frame;WebUpload.Chooser("{\"backendNodeId\":3,\"frameId\":\"FRAME\",\"mode\":\"selectSingle\"}",out node,out frame);Check(node==3&&frame=="FRAME","Single chooser metadata parses");
   WebUpload.Chooser("{\"backendNodeId\":3,\"frameId\":\"FRAME\",\"mode\":\"selectMultiple\"}",out node,out frame);Check(node==3&&frame=="FRAME","Multiple-capable chooser metadata permits one native selection");
   foreach(string raw in new[]{"{}","{\"backendNodeId\":-1,\"frameId\":\"FRAME\",\"mode\":\"selectSingle\"}","{\"backendNodeId\":3,\"frameId\":\"FRAME\",\"mode\":\"selectFolder\"}","{\"backendNodeId\":3,\"frameId\":\"FRAME\",\"mode\":\"unknown\"}","{\"backendNodeId\":3,\"frameId\":\"FRAME\",\"mode\":\"selectMultiple\",\"extra\":true}"})Reject(()=>{int n;string f;WebUpload.Chooser(raw,out n,out f);},"Bad/directory/unknown chooser metadata rejected");
   string input="{\"node\":{\"backendNodeId\":3,\"nodeName\":\"INPUT\",\"attributes\":[\"type\",\"file\",\"accept\",\"video/mp4\"]}}";Check(WebUpload.VideoInput(input,3),"Video file input accepted");Check(!WebUpload.VideoInput(input,4)&&!WebUpload.VideoInput(input.Replace("video/mp4","image/png"),3),"Wrong node/nonvideo input rejected");
   Check(WebUpload.VideoInput(input.Replace("\"video/mp4\"","\"video/mp4\",\"multiple\",\"\""),3),"Multiple-capable video input accepts one explicit clip");
   foreach(string attribute in new[]{"directory","webkitdirectory"})Check(!WebUpload.VideoInput(input.Replace("\"video/mp4\"","\"video/mp4\",\"multiple\",\"\",\""+attribute+"\",\"\""),3),"Directory input remains rejected even with multiple");
   Check(WebUpload.OfficialFrame("{\"frameTree\":{\"frame\":{\"id\":\"FRAME\",\"url\":\""+page+"\"}}}","FRAME"),"Official uploader frame matches");Check(!WebUpload.OfficialFrame("{\"frameTree\":{\"frame\":{\"id\":\"FRAME\",\"url\":\"https://evil.example/\"}}}","FRAME"),"External source frame rejected");
   string profile=Path.Combine(args[0],"config","pulse-web","00000000-0000-4000-8000-000000000540","tiktok"),clip=Path.Combine(WebUpload.ClipsRoot(profile),"11111111-1111-4111-8111-111111111111.mp4"),canonical;
   using(var video=WebUpload.OpenVideo(profile,clip,out canonical))Check(video.Length>32&&canonical==clip,"Only exact owned MP4 export opens");
   foreach(string path in new[]{"relative.mp4",@"\\server\share\x.mp4",Path.Combine(args[0],"synthetic.mp4"),Path.Combine(WebUpload.ClipsRoot(profile),"notes.mp4"),Path.Combine(WebUpload.ClipsRoot(profile),"11111111-1111-4111-8111-111111111111.txt"),clip.Replace("000000000540","000000000541")})Reject(()=>{string c;using(var f=WebUpload.OpenVideo(profile,path,out c)){}},"Unselected/outside/noncanonical/crossaccount file denied");
   string json="{\"cmd\":\"upload\",\"ticket\":\""+new string('a',32)+"\",\"path\":\"\"}";Check(WebCommand.Parse(Encoding.UTF8.GetBytes(json)).Text=="","Empty native path is cancellation");
   foreach(string raw in new[]{json.Replace("\"path\":\"\"","\"path\":\"\",\"url\":\"https://evil.example\""),json.Replace(new string('a',32),"bad"),json.Replace("\"path\":\"\"","\"path\":null"),json.Replace("\"path\":\"\"","\"path\":\"\\ud800\""),json.Replace("\"path\":\"\"","\"path\":\"x\",\"path\":\"y\"")})Reject(()=>WebCommand.Parse(Encoding.UTF8.GetBytes(raw)),"Malformed upload IPC rejected");
   Console.WriteLine("UPLOAD/POPUP PURE CHECKS="+checks+" PASS");return 0;
  }catch(Exception error){try{Console.Error.WriteLine("PURE UPLOAD FAIL "+error.GetType().Name+": "+error.Message.Substring(0,Math.Min(160,error.Message.Length)));}catch{}return 1;}}
 }
}
