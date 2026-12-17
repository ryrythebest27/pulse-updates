using System;
using System.Drawing;
using System.Drawing.Imaging;
using System.IO;

namespace Pulse.PhoneWeb {
 internal static class PhotoPureChecks {
  private static int checks;
  private static void Check(bool value,string label){if(!value)throw new InvalidDataException(label);checks++;}
  private static void Reject(Action value,string label){bool rejected=false;try{value();}catch{rejected=true;}Check(rejected,label);}
  public static int Main(string[] args){try{
   if(EditorPureChecks.Main(args)!=0)return 1;
   string folder=Path.Combine(args[0],"synthetic-photos");Directory.CreateDirectory(folder);string png=Path.Combine(folder,"original.png"),jpg=Path.Combine(folder,"original.jpg");using(var image=new Bitmap(4,3)){image.SetPixel(1,1,Color.Red);image.Save(png,ImageFormat.Png);image.Save(jpg,ImageFormat.Jpeg);}
   foreach(string image in new[]{png,jpg}){string canonical;using(var input=PhotoSelection.OpenImage(image,out canonical))Check(input.Position==0&&input.Length>33&&canonical==image,"Explicit original PNG/JPEG passes bounded regular-file/header validation");}
   string pngUpper=Path.Combine(folder,"upper.PNG"),jpeg=Path.Combine(folder,"original.jpeg");File.Copy(png,pngUpper,true);File.Copy(jpg,jpeg,true);foreach(string image in new[]{pngUpper,jpeg}){string canonical;using(var input=PhotoSelection.OpenImage(image,out canonical))Check(input.Position==0,"Normal case-insensitive PNG/JPEG extension accepted");}
   var lease=new PhotoSelection();long first=lease.Begin();Check(lease.Active&&lease.Current(first),"One private photo lease starts");Reject(()=>lease.Begin(),"Concurrent selection rejected");lease.Finish(first);Check(!lease.Active&&!lease.Current(first),"Completed lease cannot replay");long second=lease.Begin();lease.Finish(first);Check(lease.Current(second),"Old completion cannot end a new lease");lease.Cancel();Check(!lease.Active&&!lease.Current(second),"Navigation/close cancellation revokes pending lease");long third=lease.Begin();Check(!lease.Current(first)&&lease.Current(third),"New lease never revives an earlier grant");lease.Finish(third);
   foreach(string path in new[]{"/messages","/messages/","/messages/thread-fixture"})Check(WebPolicy.MessagesPage("tiktok","https://www.tiktok.com"+path),"Only exact messages route or child page can request a photo");
   foreach(string url in new[]{"https://www.tiktok.com/foryou","https://www.tiktok.com/upload","https://www.tiktok.com/messages-evil","https://www.tiktok.com/messages/../upload","https://www.tiktok.com.evil.example/messages","http://www.tiktok.com/messages","https://user:secret@www.tiktok.com/messages","https://www.tiktok.com:444/messages","file:///messages"})Check(!WebPolicy.MessagesPage("tiktok",url),"Other page/origin cannot request local photos");Check(!WebPolicy.MessagesPage("krillion","https://www.tiktok.com/messages"),"Other app cannot request photos");
   string metadata="{\"node\":{\"backendNodeId\":3,\"nodeName\":\"INPUT\",\"attributes\":[\"type\",\"file\",\"accept\",\"image/*\",\"multiple\",\"\"]}}";
   foreach(string accept in new[]{"image/*","image/png","image/jpeg","image/jpg",".png",".jpg",".jpeg"," .png, .jpg "})Check(PhotoSelection.ImageInput(metadata.Replace("image/*",accept),3),"Genuine PNG/JPEG chooser capability accepts one explicit photo");
   Check(!PhotoSelection.ImageInput(metadata,4),"Wrong input node rejected");foreach(string accept in new[]{"video/*","image/gif","text/html","*/*",""})Check(!PhotoSelection.ImageInput(metadata.Replace("image/*",accept),3),"Non-PNG/JPEG capability rejected");foreach(string attr in new[]{"directory","webkitdirectory","mozdirectory"})Check(!PhotoSelection.ImageInput(metadata.Replace("multiple",attr),3),"Directory-capable chooser remains rejected");
   string tree="{\"frameTree\":{\"frame\":{\"id\":\"FRAME\",\"url\":\"https://www.tiktok.com/messages\"}}}";Check(PhotoSelection.OfficialFrame(tree,"FRAME"),"Actual requesting frame must be a messages page");Check(!PhotoSelection.OfficialFrame(tree.Replace("/messages","/upload"),"FRAME")&&!PhotoSelection.OfficialFrame(tree,"OTHER"),"Different/non-message frame rejected");
   foreach(long[] pair in new[]{new long[]{1,1},new long[]{8192,1},new long[]{8000,4000}})Check(PhotoSelection.Dimensions(pair[0],pair[1]),"Bounded picture dimensions accepted");foreach(long[] pair in new[]{new long[]{0,1},new long[]{1,0},new long[]{8193,1},new long[]{8192,8192},new long[]{8000,4001},new long[]{-1,8}})Check(!PhotoSelection.Dimensions(pair[0],pair[1]),"Oversized/empty picture dimensions rejected");
   byte[] original=File.ReadAllBytes(png);foreach(int index in new[]{0,8,12,16,20,24,25,26,27,28,29}){var damaged=(byte[])original.Clone();damaged[index]^=127;Reject(()=>{using(var stream=new MemoryStream(damaged))PhotoSelection.Header(stream,".png");},"Malformed PNG signature/header/dimensions/CRC rejected");}
   foreach(byte[] raw in new[]{new byte[2],new byte[]{255,216,255,218,0,2},new byte[]{255,216,255,192,0,17,8,255,255,255,255,3,1,2,3,4,5,6,7,8,9}})Reject(()=>{using(var stream=new MemoryStream(raw))PhotoSelection.Header(stream,".jpg");},"Incomplete/oversized JPEG header rejected");
   string wrong=Path.Combine(folder,"wrong.png"),large=Path.Combine(folder,"large.png"),directory=Path.Combine(folder,"directory.png");File.Copy(jpg,wrong,true);Directory.CreateDirectory(directory);using(var file=File.Open(large,FileMode.Create,FileAccess.Write))file.SetLength(PhotoSelection.MaximumBytes+1);
   foreach(string path in new[]{wrong,large,directory,"relative.png",@"\\server\share\photo.png",@"\\?\C:\photo.png",Path.Combine(folder,"not-selected.gif"),Path.Combine(folder,"missing.png"),png+"\n",new string('x',769)})Reject(()=>{string canonical;using(var image=PhotoSelection.OpenImage(path,out canonical)){}},"Malformed/large/directory/UNC/device/nonimage/unselected path rejected");
   Console.WriteLine("PHOTO PURE CHECKS="+checks+" PASS; dialog never opened");return 0;
  }catch(Exception error){try{Console.Error.WriteLine("PHOTO PURE FAIL "+error.GetType().Name+": "+error.Message.Substring(0,Math.Min(180,error.Message.Length)));}catch{}return 1;}}
 }
}
