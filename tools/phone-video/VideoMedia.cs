using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.IO;
using System.Runtime.InteropServices;

namespace Pulse.PhoneVideo {
internal sealed class VideoWriter:IDisposable {
 private IntPtr writer;private uint stream;private readonly int bytes;internal int Frames{get;private set;}internal long End{get;private set;}
 internal VideoWriter(string output,int width,int height,int fps){
  VideoRules.Dimensions(width,height,fps);bytes=checked(width*height*4);IntPtr attrs=IntPtr.Zero,target=IntPtr.Zero,input=IntPtr.Zero;
  try{Mf.Check(Mf.MFCreateAttributes(out attrs,2));Mf.Set(attrs,Mf.Hardware,1u);Mf.Set(attrs,Mf.NoThrottle,1u);Mf.Check(Mf.MFCreateSinkWriterFromURL(output,IntPtr.Zero,attrs,out writer));target=Mf.Type(width,height,fps,Mf.H264);Mf.Set(target,Mf.Bitrate,6000000u);Mf.Check(Mf.Call<Mf.AddStream>(writer,3)(writer,target,out stream));input=Mf.Type(width,height,fps,Mf.Rgb32);Mf.Set(input,Mf.Stride,(uint)(width*4));Mf.Check(Mf.Call<Mf.InputType>(writer,4)(writer,stream,input,IntPtr.Zero));Mf.Check(Mf.Call<Mf.VoidCall>(writer,5)(writer));}
  catch{Dispose();throw;}finally{Mf.Release(ref input);Mf.Release(ref target);Mf.Release(ref attrs);}
 }
 internal void Frame(byte[] bgra,long time,long duration,int offset=0){
  if(bgra==null||offset<0||offset>8||bgra.Length!=bytes+offset||Frames>=3600||time<0||duration<=0||time<End||time>1200000000L||duration>1200000000L-time)throw new InvalidDataException("Video frame boundary");
  IntPtr buffer=IntPtr.Zero,sample=IntPtr.Zero;bool locked=false;
  try{Mf.Check(Mf.MFCreateMemoryBuffer((uint)bytes,out buffer));IntPtr data;uint maximum,current;Mf.Check(Mf.Call<Mf.BufferLock>(buffer,3)(buffer,out data,out maximum,out current));locked=true;if(maximum<bytes)throw new InvalidDataException("Video buffer size");Marshal.Copy(bgra,offset,data,bytes);Mf.Check(Mf.Call<Mf.VoidCall>(buffer,4)(buffer));locked=false;Mf.Check(Mf.Call<Mf.LengthSet>(buffer,6)(buffer,(uint)bytes));Mf.Check(Mf.MFCreateSample(out sample));Mf.Check(Mf.Call<Mf.PointerCall>(sample,42)(sample,buffer));Mf.Check(Mf.Call<Mf.TimeSet>(sample,36)(sample,time));Mf.Check(Mf.Call<Mf.TimeSet>(sample,38)(sample,duration));Mf.Check(Mf.Call<Mf.StreamPointer>(writer,6)(writer,stream,sample));Frames++;End=time+duration;}
  finally{if(locked)Mf.Call<Mf.VoidCall>(buffer,4)(buffer);Mf.Release(ref sample);Mf.Release(ref buffer);}
 }
 internal void Finish(){if(Frames<1)throw new InvalidDataException("Empty recording");Mf.Check(Mf.Call<Mf.VoidCall>(writer,11)(writer));}
 public void Dispose(){Mf.Release(ref writer);}
}
internal sealed class VideoReader:IDisposable {
 private IntPtr reader;private byte[] cached;private long cachedTime=-1;internal readonly int Width,Height,Fps;internal int Stride;internal readonly long Duration;internal readonly Guid Codec;internal readonly bool Audio;
 internal VideoReader(string path){
  if(new FileInfo(path).Length>128*1024*1024)throw new InvalidDataException("Clip file too large");IntPtr attrs=IntPtr.Zero,type=IntPtr.Zero,native=IntPtr.Zero;
  try{Mf.Check(Mf.MFCreateAttributes(out attrs,1));Mf.Set(attrs,Mf.VideoProcessing,1u);Mf.Check(Mf.MFCreateSourceReaderFromURL(path,attrs,out reader));Mf.Check(Mf.Call<Mf.StreamSelect>(reader,4)(reader,Mf.AllStreams,0));Mf.Check(Mf.Call<Mf.StreamSelect>(reader,4)(reader,Mf.FirstVideo,1));Mf.Check(Mf.Call<Mf.CurrentType>(reader,6)(reader,Mf.FirstVideo,out native));Codec=Mf.GetGuid(native,Mf.Subtype);ulong size=Mf.Get64(native,Mf.Size),rate=Mf.Get64(native,Mf.Rate);Width=(int)(size>>32);Height=(int)(size&0xffffffff);int den=(int)(rate&0xffffffff);Fps=den==0?0:(int)(rate>>32)/den;VideoRules.Dimensions(Width,Height,Fps);
   if(Codec!=Mf.H264)throw new InvalidDataException("Owned clips must use H264");Audio=AudioMux.Present(reader);Mf.Variant duration;Guid key=Mf.Duration;Mf.Check(Mf.Call<Mf.Presentation>(reader,12)(reader,Mf.MediaSource,ref key,out duration));try{if(duration.Type!=20&&duration.Type!=21)throw new InvalidDataException("Clip duration type");Duration=duration.Long;}finally{Mf.PropVariantClear(ref duration);}if(Duration<=0||Duration>1200000000L)throw new InvalidDataException("Clip duration bound");
   Mf.Check(Mf.MFCreateMediaType(out type));Mf.Set(type,Mf.Major,Mf.Video);Mf.Set(type,Mf.Subtype,Mf.Rgb32);Mf.Check(Mf.Call<Mf.SetType>(reader,7)(reader,Mf.FirstVideo,IntPtr.Zero,type));Mf.Release(ref type);Mf.Check(Mf.Call<Mf.CurrentType>(reader,6)(reader,Mf.FirstVideo,out type));Stride=unchecked((int)Mf.Get32(type,Mf.Stride,(uint)(Width*4)));if(Math.Abs((long)Stride)<Width*4||Math.Abs((long)Stride)>Width*4+4096)throw new InvalidDataException("Decoded stride bound");
  }catch{Dispose();throw;}finally{Mf.Release(ref native);Mf.Release(ref type);Mf.Release(ref attrs);}
 }
 internal void Seek(long time){if(time<0||time>=Duration)throw new InvalidDataException("Seek outside clip");Guid format=Guid.Empty;var v=new Mf.Variant{Type=20,Long=time};Mf.Check(Mf.Call<Mf.SeekCall>(reader,8)(reader,ref format,ref v));}
 internal byte[] Next(out long time,out long duration){
  for(int skip=0;skip<64;skip++){
   uint stream,flags;IntPtr sample=IntPtr.Zero,buffer=IntPtr.Zero;bool locked=false;
   Mf.Check(Mf.Call<Mf.ReadSample>(reader,9)(reader,Mf.FirstVideo,0,out stream,out flags,out time,out sample));duration=0;
   try{if((flags&2)!=0)return null;if((flags&0x30)!=0){IntPtr changed=IntPtr.Zero;try{Mf.Check(Mf.Call<Mf.CurrentType>(reader,6)(reader,Mf.FirstVideo,out changed));ulong shape=Mf.Get64(changed,Mf.Size);int cw=(int)(shape>>32),ch=(int)(shape&0xffffffff),changedStride=unchecked((int)Mf.Get32(changed,Mf.Stride,(uint)(cw*4)));if(cw<Width||ch<Height||cw>Width+15||ch>Height+15||Mf.GetGuid(changed,Mf.Subtype)!=Mf.Rgb32||Math.Abs((long)changedStride)<cw*4||Math.Abs((long)changedStride)>cw*4+4096)throw new InvalidDataException("Clip geometry changed");Stride=changedStride;}finally{Mf.Release(ref changed);}}if(sample==IntPtr.Zero)continue;if(time<0||time>Duration)throw new InvalidDataException("Decoded timestamp bound");int hr=Mf.Call<Mf.TimeGet>(sample,37)(sample,out duration);if(hr<0||duration<=0)duration=10000000L/Fps;
    Mf.Check(Mf.Call<Mf.PointerGet>(sample,41)(sample,out buffer));IntPtr data;uint max,current;Mf.Check(Mf.Call<Mf.BufferLock>(buffer,3)(buffer,out data,out max,out current));locked=true;int stride=(int)Math.Abs((long)Stride);if(current<(long)stride*Height)throw new InvalidDataException("Decoded image size");byte[] pixels=new byte[Width*Height*4];for(int y=0;y<Height;y++){int row=Stride>=0?y:Height-1-y;Marshal.Copy(IntPtr.Add(data,row*stride),pixels,y*Width*4,Width*4);}return pixels;
   }finally{if(locked)Mf.Call<Mf.VoidCall>(buffer,4)(buffer);Mf.Release(ref buffer);Mf.Release(ref sample);}
  }throw new InvalidDataException("Too many empty video samples");
 }
 internal byte[] At(long time,out long actual){if(time<0||time>=Duration)throw new InvalidDataException("Preview outside clip");if(cached!=null&&time==cachedTime){actual=cachedTime;return cached;}if(cached==null||time<cachedTime||time-cachedTime>5000000)Seek(time);for(int n=0;n<=3600;n++){long duration;byte[] pixels=Next(out actual,out duration);if(pixels==null)throw new InvalidDataException("No preview frame");if(actual>=time){cached=pixels;cachedTime=actual;return pixels;}}throw new InvalidDataException("Preview decode limit");}
 public void Dispose(){Mf.Release(ref reader);}
}
internal static class VideoRules {
 internal static void Dimensions(int w,int h,int fps){if(w<16||h<16||w>1280||h>1280||(w&1)!=0||(h&1)!=0||(long)w*h>921600||fps<1||fps>30)throw new InvalidDataException("Video dimensions or frame rate");}
 internal static byte[] Transform(byte[] pixels,int width,int height,int targetWidth,int targetHeight,bool crop){
  if(width==targetWidth&&height==targetHeight)return pixels;
  using(var input=Bitmap(pixels,width,height))using(var output=new Bitmap(targetWidth,targetHeight,PixelFormat.Format32bppRgb)){
   using(var g=Graphics.FromImage(output)){g.Clear(Color.Black);g.CompositingMode=CompositingMode.SourceCopy;g.InterpolationMode=InterpolationMode.HighQualityBicubic;g.PixelOffsetMode=PixelOffsetMode.HighQuality;double scale=crop?Math.Max((double)targetWidth/width,(double)targetHeight/height):Math.Min((double)targetWidth/width,(double)targetHeight/height);float w=(float)(width*scale),h=(float)(height*scale);g.DrawImage(input,new RectangleF((targetWidth-w)/2,(targetHeight-h)/2,w,h),new RectangleF(0,0,width,height),GraphicsUnit.Pixel);}
   return Pixels(output);
  }
 }
 internal static Bitmap Bitmap(byte[] p,int w,int h){var b=new Bitmap(w,h,PixelFormat.Format32bppRgb);var data=b.LockBits(new Rectangle(0,0,w,h),ImageLockMode.WriteOnly,PixelFormat.Format32bppRgb);try{for(int y=0;y<h;y++)Marshal.Copy(p,y*w*4,IntPtr.Add(data.Scan0,y*data.Stride),w*4);}finally{b.UnlockBits(data);}return b;}
 internal static byte[] Pixels(Bitmap b){byte[] p=new byte[b.Width*b.Height*4];var data=b.LockBits(new Rectangle(0,0,b.Width,b.Height),ImageLockMode.ReadOnly,PixelFormat.Format32bppRgb);try{for(int y=0;y<b.Height;y++)Marshal.Copy(IntPtr.Add(data.Scan0,y*data.Stride),p,y*b.Width*4,b.Width*4);}finally{b.UnlockBits(data);}return p;}
 internal static byte[] Preview(byte[] pixels,int width,int height){double scale=Math.Min(1,Math.Min(360.0/width,640.0/height));int w=Math.Max(1,(int)(width*scale)),h=Math.Max(1,(int)(height*scale));using(var b=Bitmap(Transform(pixels,width,height,w,h,false),w,h))using(var s=new MemoryStream()){b.Save(s,ImageFormat.Png);if(s.Length>1024*1024)throw new InvalidDataException("Preview PNG bound");return s.ToArray();}}
}
}
