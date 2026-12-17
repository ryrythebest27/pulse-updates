using System;
using System.Runtime.InteropServices;

namespace Pulse.PhoneVideo {
// Narrow first-party bindings to inbox Media Foundation. Slot order follows the Windows SDK headers.
internal static class Mf {
 internal static readonly Guid Major=new Guid("48eba18e-f8c9-4687-bf11-0a74c9f96a8f"), Subtype=new Guid("f7e34c9a-42e8-4714-b74b-cb29d72c35e5"), Size=new Guid("1652c33d-d6b2-4012-b834-72030849a37d"), Rate=new Guid("c459a2e8-3d2c-4e44-b132-fee5156c7bb0"), Aspect=new Guid("c6376a1e-8d0a-4027-be45-6d9a0ad39bb6"), Interlace=new Guid("e2724bb8-e676-4806-b4b2-a8d6efb44ccd"), Bitrate=new Guid("20332624-fb0d-4d9e-bd0d-cbf6786c102e"), Stride=new Guid("644b4e48-1e02-4516-b0eb-c01ca9d49ac6");
 internal static readonly Guid Video=new Guid("73646976-0000-0010-8000-00aa00389b71"),Rgb32=new Guid("00000016-0000-0010-8000-00aa00389b71"),H264=new Guid("34363248-0000-0010-8000-00aa00389b71"), Hardware=new Guid("a634a91c-822b-41b9-a494-4de4643612b0"), NoThrottle=new Guid("08b845d8-2b74-4afe-9d53-be16d2d5ae4f"), VideoProcessing=new Guid("fb394f3d-ccf1-42ee-bbb3-f9b845d5681d"), Duration=new Guid("6c990d33-bb8e-477a-8598-0d5d96fcd88a");
 internal const uint FirstVideo=0xfffffffc,AllStreams=0xfffffffe,MediaSource=0xffffffff;
 [StructLayout(LayoutKind.Explicit,Size=24)]internal struct Variant {[FieldOffset(0)]public ushort Type;[FieldOffset(8)]public long Long;}
 [DllImport("ole32.dll")]internal static extern int CoInitializeEx(IntPtr reserved,uint flags);
 [DllImport("ole32.dll")]internal static extern void CoUninitialize();
 [DllImport("ole32.dll")]internal static extern int PropVariantClear(ref Variant value);
 [DllImport("mfplat.dll")]internal static extern int MFStartup(uint version,uint flags);
 [DllImport("mfplat.dll")]internal static extern int MFShutdown();
 [DllImport("mfplat.dll")]internal static extern int MFCreateMediaType(out IntPtr value);
 [DllImport("mfplat.dll")]internal static extern int MFCreateAttributes(out IntPtr value,uint capacity);
 [DllImport("mfplat.dll")]internal static extern int MFCreateMemoryBuffer(uint bytes,out IntPtr value);
 [DllImport("mfplat.dll")]internal static extern int MFCreateSample(out IntPtr value);
 [DllImport("mfreadwrite.dll",CharSet=CharSet.Unicode)]internal static extern int MFCreateSinkWriterFromURL(string path,IntPtr stream,IntPtr attributes,out IntPtr value);
 [DllImport("mfreadwrite.dll",CharSet=CharSet.Unicode)]internal static extern int MFCreateSourceReaderFromURL(string path,IntPtr attributes,out IntPtr value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int VoidCall(IntPtr p);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int Query(IntPtr p,ref Guid iid,out IntPtr value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int GuidSet(IntPtr p,ref Guid key,ref Guid value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int GuidGet(IntPtr p,ref Guid key,out Guid value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int U32Set(IntPtr p,ref Guid key,uint value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int U64Set(IntPtr p,ref Guid key,ulong value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int U32Get(IntPtr p,ref Guid key,out uint value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int U64Get(IntPtr p,ref Guid key,out ulong value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int AddStream(IntPtr p,IntPtr type,out uint index);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int InputType(IntPtr p,uint stream,IntPtr type,IntPtr parameters);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int StreamPointer(IntPtr p,uint stream,IntPtr value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int StreamSelect(IntPtr p,uint stream,int selected);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int CurrentType(IntPtr p,uint stream,out IntPtr value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int SetType(IntPtr p,uint stream,IntPtr reserved,IntPtr value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int ReadSample(IntPtr p,uint stream,uint control,out uint actual,out uint flags,out long timestamp,out IntPtr sample);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int SeekCall(IntPtr p,ref Guid format,ref Variant position);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int Presentation(IntPtr p,uint stream,ref Guid key,out Variant value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int BufferLock(IntPtr p,out IntPtr data,out uint maximum,out uint current);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int LengthSet(IntPtr p,uint value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int PointerCall(IntPtr p,IntPtr value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int PointerGet(IntPtr p,out IntPtr value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int TimeSet(IntPtr p,long value);
 [UnmanagedFunctionPointer(CallingConvention.StdCall)]internal delegate int TimeGet(IntPtr p,out long value);
 internal static T Call<T>(IntPtr p,int slot)where T:class {if(p==IntPtr.Zero)throw new ObjectDisposedException("Media Foundation object");return Marshal.GetDelegateForFunctionPointer(Marshal.ReadIntPtr(Marshal.ReadIntPtr(p),slot*IntPtr.Size),typeof(T)) as T;}
 internal static void Check(int result){if(result<0)Marshal.ThrowExceptionForHR(result);}
 internal static void Release(ref IntPtr p){if(p!=IntPtr.Zero){Marshal.Release(p);p=IntPtr.Zero;}}
 internal static void Set(IntPtr p,Guid key,Guid value){Check(Call<GuidSet>(p,24)(p,ref key,ref value));}
 internal static void Set(IntPtr p,Guid key,uint value){Check(Call<U32Set>(p,21)(p,ref key,value));}
 internal static void Set(IntPtr p,Guid key,ulong value){Check(Call<U64Set>(p,22)(p,ref key,value));}
 internal static ulong Get64(IntPtr p,Guid key){ulong n;Check(Call<U64Get>(p,8)(p,ref key,out n));return n;}
 internal static Guid GetGuid(IntPtr p,Guid key){Guid g;Check(Call<GuidGet>(p,10)(p,ref key,out g));return g;}
 internal static uint Get32(IntPtr p,Guid key,uint fallback){uint n;return Call<U32Get>(p,7)(p,ref key,out n)<0?fallback:n;}
 internal static ulong Pair(uint high,uint low){return ((ulong)high<<32)|low;}
 internal static IntPtr Type(int width,int height,int fps,Guid format){IntPtr p;Check(MFCreateMediaType(out p));try{Set(p,Major,Video);Set(p,Subtype,format);Set(p,Size,Pair((uint)width,(uint)height));Set(p,Rate,Pair((uint)fps,1));Set(p,Aspect,Pair(1,1));Set(p,Interlace,2u);return p;}catch{Release(ref p);throw;}}
}
}
