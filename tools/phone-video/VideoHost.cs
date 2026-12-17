using System;
using System.Collections.Concurrent;
using System.Collections.Generic;
using System.Diagnostics;
using System.Globalization;
using System.IO;
using System.Text;
using System.Threading;
using System.Web.Script.Serialization;

namespace Pulse.PhoneVideo {
internal sealed class VideoFiles {
 internal readonly string Root;
 internal VideoFiles(string root){Root=Path.GetFullPath(root);if(!Path.IsPathRooted(root)||Root.StartsWith("\\\\",StringComparison.Ordinal)||Root.StartsWith("\\?",StringComparison.Ordinal)||!Directory.Exists(Root))throw new InvalidDataException("Owned clip directory required");for(var p=new DirectoryInfo(Root);p!=null;p=p.Parent)if((p.Attributes&FileAttributes.ReparsePoint)!=0)throw new InvalidDataException("Clip directory reparse point");}
 internal static void Id(string id){Guid g;if(!Guid.TryParseExact(id,"D",out g)||g.ToString("D")!=id)throw new InvalidDataException("Canonical clip id required");}
 internal string PathFor(string id){Id(id);return Path.Combine(Root,id+".mp4");}
 internal string Source(string id){string p=PathFor(id);var f=new FileInfo(p);if(!f.Exists||(f.Attributes&FileAttributes.ReparsePoint)!=0||f.Length<32||f.Length>128*1024*1024)throw new InvalidDataException("Owned clip missing or outside limits");return p;}
 internal Job Output(string id){return new Job(this,id);}
 internal sealed class Job:IDisposable {
  internal readonly string File,Video,Pcm;private readonly string folder,final;
  internal Job(VideoFiles files,string id){final=files.PathFor(id);if(System.IO.File.Exists(final)||Directory.Exists(final))throw new IOException("Refusing to overwrite a clip");folder=Path.Combine(files.Root,".pulse-video-"+Guid.NewGuid().ToString("N"));Directory.CreateDirectory(folder);File=Path.Combine(folder,"clip.mp4");Video=Path.Combine(folder,"video.mp4");Pcm=Path.Combine(folder,"audio.pcm");}
  internal void Commit(){if(new FileInfo(File).Length>128*1024*1024)throw new InvalidDataException("Encoded clip size bound");System.IO.File.Move(File,final);}
  public void Dispose(){foreach(string p in new[]{File,Video,Pcm})if(System.IO.File.Exists(p))System.IO.File.Delete(p);if(Directory.Exists(folder))Directory.Delete(folder,false);}
 }
}
internal static class VideoWire {
 internal const int Max=1280*720*4+9;
 internal sealed class Packet {internal byte Kind;internal byte[] Data;}
 internal static byte[] Exact(Stream s,int count){byte[] b=new byte[count];int at=0,n;while(at<count&&(n=s.Read(b,at,count-at))>0)at+=n;if(at!=count)throw new EndOfStreamException("Incomplete clip packet");return b;}
 internal static int Int(byte[] b){return (b[0]<<24)|(b[1]<<16)|(b[2]<<8)|b[3];}
 internal static long Time(byte[] b){ulong n=0;for(int i=0;i<8;i++)n=(n<<8)|b[i];if(n>long.MaxValue)throw new InvalidDataException("Clip timestamp");return (long)n;}
 internal static Packet Read(Stream s){int n=Int(Exact(s,4));if(n<1||n>Max)throw new InvalidDataException("Clip packet length");int kind=s.ReadByte();if(kind<0)throw new EndOfStreamException();return new Packet{Kind=(byte)kind,Data=Exact(s,n-1)};}
 internal static void Write(Stream s,byte kind,byte[] b){int n=checked(b.Length+1);s.WriteByte((byte)(n>>24));s.WriteByte((byte)(n>>16));s.WriteByte((byte)(n>>8));s.WriteByte((byte)n);s.WriteByte(kind);s.Write(b,0,b.Length);s.Flush();}
 internal static void Status(string state,string code,params object[] values){var o=new Dictionary<string,object>{{"v",1},{"state",state},{"code",code}};for(int i=0;i<values.Length;i+=2)o.Add((string)values[i],values[i+1]);string json=new JavaScriptSerializer{MaxJsonLength=4096}.Serialize(o);Write(Console.OpenStandardOutput(),2,Encoding.UTF8.GetBytes(json));}
}
internal sealed class VideoCancellation:IDisposable {
 internal readonly CancellationTokenSource Stop=new CancellationTokenSource();
 internal VideoCancellation(){new Thread(()=>{try{var p=VideoWire.Read(Console.OpenStandardInput());if(p.Kind!=3||p.Data.Length!=0)throw new InvalidDataException();}catch{}try{Stop.Cancel();}catch(ObjectDisposedException){}}){IsBackground=true,Name="Pulse video cancellation"}.Start();}
 public void Dispose(){Stop.Cancel();Stop.Dispose();}
}
internal static class VideoOperations {
 internal static void Record(VideoFiles files,string id,int width,int height,int fps,bool requested,uint process){
  VideoRules.Dimensions(width,height,fps);int bytes=checked(width*height*4);var queue=new BlockingCollection<VideoWire.Packet>(2);Exception readError=null;var stop=new CancellationTokenSource();
  using(var job=files.Output(id))using(var writer=new VideoWriter(job.Video,width,height,fps)){
   GameAudio audio=null;string audioCode=requested?"game-audio-unavailable":"none";if(requested)try{audio=new GameAudio(process,job.Pcm);audioCode="game-process";}catch(Exception){if(System.IO.File.Exists(job.Pcm))System.IO.File.Delete(job.Pcm);}
   new Thread(()=>{try{while(!stop.IsCancellationRequested){var p=VideoWire.Read(Console.OpenStandardInput());if(p.Kind==1&&p.Data.Length!=bytes+8||p.Kind==2&&p.Data.Length!=8||p.Kind==3&&p.Data.Length!=0||p.Kind<1||p.Kind>3)throw new InvalidDataException("Record packet shape");queue.Add(p,stop.Token);if(p.Kind!=1)break;}}catch(Exception e){readError=e;}finally{queue.CompleteAdding();}}){IsBackground=true,Name="Pulse clip input"}.Start();
   try{
    VideoWire.Status("ready","recording","width",width,"height",height,"fps",fps,"audio",audio!=null,"audioRequested",requested,"audioCode",audioCode);var clock=Stopwatch.StartNew();byte[] prior=null;long previous=-1,finishUs=-1;bool finish=false;
    while(clock.ElapsedMilliseconds<150000){VideoWire.Packet packet;if(!queue.TryTake(out packet,250)){if(queue.IsCompleted)break;continue;}
     if(packet.Kind==3)throw new OperationCanceledException();if(packet.Kind==2){finishUs=VideoWire.Time(packet.Data);if(finishUs<=previous||finishUs>120000000)throw new InvalidDataException("Recording finish timestamp");finish=true;break;}
     long us=VideoWire.Time(packet.Data);if(us<0||us>=120000000||us<=previous||previous<0&&us!=0)throw new InvalidDataException("Strict relative video timestamps required");
     if(prior==null&&audio!=null)try{audio.Start();}catch{audio.Dispose();audio=null;audioCode="game-audio-failed";VideoWire.Status("progress",audioCode,"audio",false);}
     if(prior!=null)writer.Frame(prior,previous*10,(us-previous)*10,8);prior=packet.Data;previous=us;if(writer.Frames>=3599)continue;if(writer.Frames%30==0)VideoWire.Status("progress","recording","frames",writer.Frames,"durationUs",us,"audio",audio!=null);
    }
    if(!finish)throw readError??new OperationCanceledException("Recording interrupted or timed out");if(prior==null)throw new InvalidDataException("Empty recording");writer.Frame(prior,previous*10,(finishUs-previous)*10,8);writer.Finish();int count=writer.Frames;long duration=writer.End;writer.Dispose();bool included=false;
    if(audio!=null)try{audio.Finish(finishUs);audio.Dispose();audio=null;VideoWire.Status("progress","finalizing-audio","audio",true);AudioMux.Mux(job.Video,job.Pcm,job.File,duration,CancellationToken.None);included=true;}catch{if(audio!=null){audio.Dispose();audio=null;}audioCode="game-audio-failed";if(System.IO.File.Exists(job.File))System.IO.File.Delete(job.File);}
    if(!included)System.IO.File.Move(job.Video,job.File);job.Commit();VideoWire.Status("complete","recorded","id",id,"width",width,"height",height,"fps",fps,"frames",count,"durationUs",duration/10,"codec","h264","audio",included,"audioRequested",requested,"audioCode",audioCode);
   }finally{stop.Cancel();if(audio!=null)audio.Dispose();}
  }
 }
 internal static void Metadata(VideoReader reader,string id,string code){VideoWire.Status("complete",code,"id",id,"width",reader.Width,"height",reader.Height,"fps",reader.Fps,"durationUs",reader.Duration/10,"codec","h264","audio",reader.Audio);}
 private static void Preview(VideoReader reader,string id,long timeMs){if(timeMs<0||timeMs>=120000||timeMs*10000>=reader.Duration)throw new InvalidDataException("Preview position");long actual;byte[] pixels=reader.At(timeMs*10000,out actual);VideoWire.Write(Console.OpenStandardOutput(),1,VideoRules.Preview(pixels,reader.Width,reader.Height));VideoWire.Status("complete","preview","id",id,"requestedMs",timeMs,"timestampUs",actual/10,"width",reader.Width,"height",reader.Height,"audio",reader.Audio);}
 internal static void Preview(VideoFiles files,string id,long timeMs){using(var reader=new VideoReader(files.Source(id)))Preview(reader,id,timeMs);}
 internal static void PreviewStream(VideoFiles files,string id){using(var reader=new VideoReader(files.Source(id))){VideoWire.Status("ready","preview-stream","id",id,"width",reader.Width,"height",reader.Height,"fps",reader.Fps,"durationUs",reader.Duration/10,"audio",reader.Audio);for(int i=0;i<100000;i++){VideoWire.Packet request;try{request=VideoWire.Read(Console.OpenStandardInput());}catch(EndOfStreamException){return;}if(request.Kind==3&&request.Data.Length==0)return;if(request.Kind!=4||request.Data.Length!=8)throw new InvalidDataException("Preview stream request");Preview(reader,id,VideoWire.Time(request.Data));}}}
 internal static void Export(VideoFiles files,string source,string target,long startMs,long endMs,string mode,CancellationToken cancel,Action<int> progress){
  if(source==target||startMs<0||endMs<=startMs||endMs>120000||endMs-startMs<100||!new List<string>{"original","crop9x16","fit9x16"}.Contains(mode))throw new InvalidDataException("Edit selection");
  using(var reader=new VideoReader(files.Source(source))){if(endMs*10000>reader.Duration+10000)throw new InvalidDataException("Trim exceeds source clip");bool vertical=mode!="original";int width=vertical?720:reader.Width,height=vertical?1280:reader.Height;using(var job=files.Output(target))using(var writer=new VideoWriter(job.Video,width,height,reader.Fps)){
   long start=startMs*10000,end=Math.Min(endMs*10000,reader.Duration),first=-1,previous=-1,time,duration;byte[] pending=null;reader.Seek(start);var clock=Stopwatch.StartNew();
   for(int n=0;n<=3600;n++){
    cancel.ThrowIfCancellationRequested();if(clock.ElapsedMilliseconds>240000)throw new TimeoutException("Export limit");byte[] p=reader.Next(out time,out duration);if(p==null||time>=end)break;if(time<start)continue;if(first<0)first=time;if(previous>=0&&time<=previous)throw new InvalidDataException("Source timestamp order");
    if(pending!=null)writer.Frame(pending,previous-first,time-previous);pending=VideoRules.Transform(p,reader.Width,reader.Height,width,height,mode=="crop9x16");previous=time;if(progress!=null&&writer.Frames%15==0)progress((int)Math.Min(99,(time-start)*100/Math.Max(1,end-start)));
   }
   if(pending==null)throw new InvalidDataException("Trim contains no video frames");writer.Frame(pending,previous-first,Math.Max(1,Math.Min(10000000L/reader.Fps,end-previous)));writer.Finish();long outputDuration=writer.End;writer.Dispose();cancel.ThrowIfCancellationRequested();if(reader.Audio&&AudioMux.Extract(files.Source(source),job.Pcm,start,outputDuration,cancel))AudioMux.Mux(job.Video,job.Pcm,job.File,outputDuration,cancel);else System.IO.File.Move(job.Video,job.File);cancel.ThrowIfCancellationRequested();job.Commit();
  }}
 }
}
internal static class VideoHost {
 private static long Number(string s,long min,long max){long v;if(!long.TryParse(s,NumberStyles.None,CultureInfo.InvariantCulture,out v)||v<min||v>max)throw new InvalidDataException("Clip numeric argument");return v;}
 [MTAThread]public static int Main(string[] args){bool com=false,mf=false;try{
  if(args.Length<3||args.Length>8)throw new InvalidDataException("Clip command arguments");string command=args[0];var files=new VideoFiles(args[1]);VideoFiles.Id(args[2]);Mf.Check(Mf.CoInitializeEx(IntPtr.Zero,0));com=true;Mf.Check(Mf.MFStartup(0x20070,0));mf=true;
  if(command=="record"&&(args.Length==6||args.Length==8)){bool game=args.Length==8&&args[6]=="game";if(args.Length==8&&args[6]!="game"&&args[6]!="none")throw new InvalidDataException("Audio option");uint parent=game?GameAudio.ParentJava(args[7]):0;if(args.Length==8&&!game&&args[7]!="0")throw new InvalidDataException("No audio PID permitted");VideoOperations.Record(files,args[2],(int)Number(args[3],16,1280),(int)Number(args[4],16,1280),(int)Number(args[5],1,30),game,parent);}
  else if(command=="probe"&&args.Length==3){using(var reader=new VideoReader(files.Source(args[2])))VideoOperations.Metadata(reader,args[2],"metadata");}
  else if(command=="preview"&&args.Length==4)VideoOperations.Preview(files,args[2],Number(args[3],0,119999));
  else if(command=="preview-stream"&&args.Length==3)VideoOperations.PreviewStream(files,args[2]);
  else if(command=="export"&&args.Length==7){VideoFiles.Id(args[3]);using(var cancel=new VideoCancellation())VideoOperations.Export(files,args[2],args[3],Number(args[4],0,119900),Number(args[5],100,120000),args[6],cancel.Stop.Token,n=>VideoWire.Status("progress","exporting","percent",n));using(var reader=new VideoReader(files.Source(args[3])))VideoOperations.Metadata(reader,args[3],"exported");}
  else throw new InvalidDataException("Unsupported clip command");return 0;
 }catch(Exception error){try{VideoWire.Status("error",error is OperationCanceledException?"cancelled":error is DllNotFoundException?"media-foundation-unavailable":error is IOException?"clip-file-rejected":error is InvalidDataException||error is ArgumentException?"clip-input-rejected":"media-operation-failed","hresult",unchecked((uint)error.HResult).ToString("x8"));}catch{}return error is OperationCanceledException?2:1;}
 finally{if(mf)Mf.MFShutdown();if(com)Mf.CoUninitialize();}}
}
}
