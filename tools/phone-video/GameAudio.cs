using System;
using System.Diagnostics;
using System.IO;
using System.Runtime.InteropServices;
using System.Threading;

namespace Pulse.PhoneVideo {
// Inbox process-INCLUDE loopback only. No endpoint enumeration, microphone, system loopback or volume API.
[ComVisible(true),Guid("41d949ab-9862-444a-80f6-c261334da5eb"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
public interface IAudioActivation {[PreserveSig]int ActivateCompleted(IntPtr operation);}
[ComVisible(true),Guid("94ea2b94-e9cc-49e0-c0ff-ee64ca8f5b90"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]internal interface IAgileAudio {}
[ComVisible(true),ClassInterface(ClassInterfaceType.None)]
internal sealed class AudioActivation:IAudioActivation,IAgileAudio,ICustomQueryInterface {
 public CustomQueryInterfaceResult GetInterface(ref Guid iid,out IntPtr pointer){pointer=IntPtr.Zero;if(iid==new Guid("94ea2b94-e9cc-49e0-c0ff-ee64ca8f5b90")){pointer=Marshal.GetIUnknownForObject(this);return CustomQueryInterfaceResult.Handled;}return CustomQueryInterfaceResult.NotHandled;}
 internal readonly ManualResetEvent Done=new ManualResetEvent(false);internal IntPtr Client,Parameters;internal int Result=unchecked((int)0x80004005);private bool abandoned;
 public int ActivateCompleted(IntPtr op){IntPtr unknown=IntPtr.Zero,client=IntPtr.Zero;int hr;try{int outer=Mf.Call<GameAudio.ActivateResult>(op,3)(op,out hr,out unknown);int result=outer<0?outer:hr;if(result>=0){Guid iid=new Guid("1cb9ad4c-dbfa-4c32-b178-c2f568a703b2");result=Mf.Call<Mf.Query>(unknown,0)(unknown,ref iid,out client);}lock(this){Result=result;if(abandoned)Mf.Release(ref client);else Client=client;}}catch{Mf.Release(ref client);}finally{Mf.Release(ref unknown);FreeParameters();Done.Set();}return 0;}
 internal void FreeParameters(){lock(this){if(Parameters!=IntPtr.Zero){Marshal.FreeHGlobal(Parameters);Parameters=IntPtr.Zero;}}}
 internal void Abandon(){lock(this){abandoned=true;Mf.Release(ref Client);}}
}
internal sealed class GameAudio:IDisposable {
 internal const int Rate=44100,Align=4;private IntPtr client,capture;private readonly FileStream output;private readonly Thread worker;private volatile bool stopping,started;private Exception failure;private long zero,frames;internal bool Failed{get{return failure!=null;}}
 [StructLayout(LayoutKind.Explicit,Size=24)]private struct Blob {[FieldOffset(0)]public ushort Type;[FieldOffset(8)]public uint Bytes;[FieldOffset(16)]public IntPtr Data;}
 [StructLayout(LayoutKind.Sequential,Pack=2)]private struct Wave {public ushort Tag,Channels;public uint Rate,Average;public ushort Block,Bits,Extra;}
 [DllImport("Mmdevapi.dll",CharSet=CharSet.Unicode)]private static extern int ActivateAudioInterfaceAsync(string path,ref Guid iid,ref Blob parameters,[MarshalAs(UnmanagedType.Interface)]IAudioActivation callback,out IntPtr operation);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int ActivateResult(IntPtr p,out int result,out IntPtr instance);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]private delegate int Initialize(IntPtr p,int share,uint flags,long duration,long period,ref Wave format,IntPtr session);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]private delegate int Service(IntPtr p,ref Guid iid,out IntPtr service);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]private delegate int NextSize(IntPtr p,out uint frames);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]private delegate int GetBuffer(IntPtr p,out IntPtr data,out uint frames,out uint flags,out ulong device,out ulong qpc);
 internal GameAudio(uint targetPid,string pcmFile){
  if(targetPid==0)throw new InvalidDataException("Game process required");IntPtr data=IntPtr.Zero,operation=IntPtr.Zero;var callback=new AudioActivation();string stage="activation-call";
  try{
   data=Marshal.AllocHGlobal(12);Marshal.WriteInt32(data,0,1);Marshal.WriteInt32(data,4,unchecked((int)targetPid));Marshal.WriteInt32(data,8,0);var blob=new Blob{Type=65,Bytes=12,Data=data};callback.Parameters=data;data=IntPtr.Zero;Guid iid=new Guid("1cb9ad4c-dbfa-4c32-b178-c2f568a703b2");int activated=ActivateAudioInterfaceAsync("VAD\\Process_Loopback",ref iid,ref blob,callback,out operation);if(activated<0){callback.FreeParameters();Mf.Check(activated);}
   stage="activation-complete";if(!callback.Done.WaitOne(4000)){callback.Abandon();throw new TimeoutException("Process audio activation unavailable");}Mf.Check(callback.Result);client=callback.Client;callback.Client=IntPtr.Zero;
   stage="initialize";var format=new Wave{Tag=1,Channels=2,Rate=Rate,Average=Rate*Align,Block=Align,Bits=16,Extra=0};Mf.Check(Mf.Call<Initialize>(client,3)(client,0,0x80020000,0,0,ref format,IntPtr.Zero));stage="get-capture";Guid captureId=new Guid("c8adbd64-e71e-48a0-a4de-185c395cd317");Mf.Check(Mf.Call<Service>(client,14)(client,ref captureId,out capture));
   output=new FileStream(pcmFile,FileMode.CreateNew,FileAccess.Write,FileShare.Read);worker=new Thread(Capture){IsBackground=true,Name="Pulse game-process audio"};
  }catch(Exception error){callback.Abandon();error.Data["audioStage"]=stage;Mf.Release(ref capture);Mf.Release(ref client);if(output!=null)output.Dispose();throw;}finally{Mf.Release(ref operation);if(data!=IntPtr.Zero)Marshal.FreeHGlobal(data);GC.KeepAlive(callback);}
 }
 internal void Start(){if(started)throw new InvalidOperationException("Audio already started");zero=Stopwatch.GetTimestamp();Mf.Check(Mf.Call<Mf.VoidCall>(client,10)(client));started=true;worker.Start();}
 private void Capture(){
  try{while(!stopping){uint available;Mf.Check(Mf.Call<NextSize>(capture,5)(capture,out available));if(available==0){Thread.Sleep(4);continue;}if(available>Rate)throw new InvalidDataException("Audio packet bound");IntPtr data;uint count,flags;ulong device,qpc;Mf.Check(Mf.Call<GetBuffer>(capture,3)(capture,out data,out count,out flags,out device,out qpc));
    try{if(count>Rate)throw new InvalidDataException("Audio sample bound");long target=(long)Math.Round(((double)qpc/10000000.0-(double)zero/Stopwatch.Frequency)*Rate);target=Math.Max(0,Math.Min(Rate*120L,target));if((flags&4)!=0)target=frames;long skip=Math.Max(0,frames-target);Fill(target);int usable=(int)Math.Max(0,Math.Min((long)count-skip,Rate*120L-frames));if(usable==0)continue;byte[] samples=new byte[usable*Align];if((flags&2)==0){if(data==IntPtr.Zero)throw new InvalidDataException("Audio pointer");Marshal.Copy(IntPtr.Add(data,checked((int)skip*Align)),samples,0,samples.Length);}output.Write(samples,0,samples.Length);frames+=usable;
    }finally{Mf.Check(Mf.Call<Mf.LengthSet>(capture,4)(capture,count));}
   }}catch(Exception e){failure=e;}
 }
 private void Fill(long until){long count=Math.Max(0,Math.Min(Rate*120L,until)-frames);byte[] silence=new byte[8192];while(count>0){int n=(int)Math.Min(count,silence.Length/Align);output.Write(silence,0,n*Align);frames+=n;count-=n;}}
 internal void Finish(long durationUs){if(durationUs<=0||durationUs>120000000)throw new InvalidDataException("Audio duration");stopping=true;if(started){Mf.Check(Mf.Call<Mf.VoidCall>(client,11)(client));if(!worker.Join(2000))throw new TimeoutException("Audio worker shutdown");}if(failure!=null)throw new IOException("Game audio capture failed",failure);long wanted=durationUs*Rate/1000000;Fill(wanted);output.SetLength(wanted*Align);output.Flush();output.Dispose();}
 public void Dispose(){stopping=true;if(started){try{Mf.Call<Mf.VoidCall>(client,11)(client);}catch{}if(worker.IsAlive&&!worker.Join(2000))return;}if(output!=null)output.Dispose();Mf.Release(ref capture);Mf.Release(ref client);}
 // Production target must be the spawning Minecraft Java process, never an arbitrary PID.
 [StructLayout(LayoutKind.Sequential)]private struct ProcessBasic {public IntPtr Reserved1,Peb,Reserved2a,Reserved2b,Pid,Parent;}
 [DllImport("ntdll.dll")]private static extern int NtQueryInformationProcess(IntPtr process,int kind,ref ProcessBasic info,int bytes,out int returned);
 internal static uint ParentJava(string requested){uint pid;if(!uint.TryParse(requested,out pid)||pid==0)throw new InvalidDataException("Minecraft audio process");var basic=new ProcessBasic();int returned;if(NtQueryInformationProcess(Process.GetCurrentProcess().Handle,0,ref basic,Marshal.SizeOf(basic),out returned)<0||basic.Parent.ToInt64()!=pid)throw new InvalidDataException("Audio target is not the parent process");using(var parent=Process.GetProcessById((int)pid)){string name=parent.ProcessName;if(!name.Equals("java",StringComparison.OrdinalIgnoreCase)&&!name.Equals("javaw",StringComparison.OrdinalIgnoreCase))throw new InvalidDataException("Audio parent is not Minecraft Java");}return pid;}
}
}
