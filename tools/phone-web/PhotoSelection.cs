using System;
using System.Collections.Generic;
using System.IO;
using System.Runtime.InteropServices;
using System.Text;
using System.Text.RegularExpressions;
using System.Web.Script.Serialization;

namespace Pulse.PhoneWeb {
 /** One user-selected photograph, with no page message or arbitrary-path IPC. */
 internal sealed class PhotoSelection {
  internal const long MaximumBytes=20L*1024*1024,MaximumPixels=32000000;
  private const int Canceled=unchecked((int)0x800704c7);
  private bool active;private long generation;private IFileDialog dialog;
  internal bool Active{get{return active;}}
  internal long Begin(){if(active)throw new InvalidDataException("One photo selection at a time");active=true;return ++generation;}
  internal bool Current(long lease){return active&&generation==lease;}
  internal void Finish(long lease){if(Current(lease)){active=false;generation++;}}
  internal void Cancel(){active=false;generation++;var current=dialog;if(current!=null)try{current.Close(Canceled);}catch{}}
  internal string SelectDialog(long lease){
   if(!Current(lease))return null;object instance=null;IShellItem item=null;IntPtr text=IntPtr.Zero;
   try{
    instance=Activator.CreateInstance(Type.GetTypeFromCLSID(new Guid("DC1C5A9C-E88A-4DDE-A5A1-60F82A20AEF7")));dialog=(IFileDialog)instance;
    // Strict local files, one result, no link dereferencing or recent-file entry.
    dialog.SetOptions(0x4|0x40|0x800|0x1000|0x100000|0x2000000);
    dialog.SetFileTypes(1,new[]{new Filter{Name="Pictures (PNG or JPEG)",Spec="*.png;*.jpg;*.jpeg"}});dialog.SetFileTypeIndex(1);
    dialog.SetTitle("Select one picture to share with TikTok");dialog.SetOkButtonLabel("Select picture");
    int result=dialog.Show(IntPtr.Zero);if(result==Canceled||!Current(lease))return null;Marshal.ThrowExceptionForHR(result);
    dialog.GetResult(out item);item.GetDisplayName(0x80058000,out text);if(text==IntPtr.Zero)throw new InvalidDataException("Local picture required");return Marshal.PtrToStringUni(text);
   }finally{dialog=null;if(text!=IntPtr.Zero)Marshal.FreeCoTaskMem(text);if(item!=null)Marshal.ReleaseComObject(item);if(instance!=null)Marshal.ReleaseComObject(instance);}
  }
  private static Dictionary<string,object> Object(string raw,int maximum){if(raw==null||raw.Length>maximum)throw new InvalidDataException("Photo metadata bound");var value=new JavaScriptSerializer{MaxJsonLength=maximum,RecursionLimit=16}.DeserializeObject(raw) as Dictionary<string,object>;if(value==null)throw new InvalidDataException("Photo metadata object");return value;}
  internal static bool ImageInput(string raw,int expected){
   var data=Object(raw,16384);object v;if(!data.TryGetValue("node",out v))return false;var node=v as Dictionary<string,object>;object id,name,attributes;
   if(node==null||!node.TryGetValue("backendNodeId",out id)||!(id is int)||(int)id!=expected||!node.TryGetValue("nodeName",out name)||!string.Equals(name as string,"INPUT",StringComparison.OrdinalIgnoreCase)||!node.TryGetValue("attributes",out attributes))return false;
   var list=attributes as object[];if(list==null||list.Length>128||list.Length%2!=0)return false;var attrs=new Dictionary<string,string>(StringComparer.OrdinalIgnoreCase);
   for(int i=0;i<list.Length;i+=2){string key=list[i] as string,value=list[i+1] as string;if(key==null||value==null||key.Length>128||value.Length>4096||attrs.ContainsKey(key))return false;attrs.Add(key,value);}
   string type,accept;if(!attrs.TryGetValue("type",out type)||!type.Equals("file",StringComparison.OrdinalIgnoreCase)||attrs.ContainsKey("directory")||attrs.ContainsKey("webkitdirectory")||attrs.ContainsKey("mozdirectory")||!attrs.TryGetValue("accept",out accept)||accept.Length>256)return false;
   foreach(string token in accept.Split(',')){string value=token.Trim().ToLowerInvariant();if(value=="image/*"||value=="image/png"||value=="image/jpeg"||value=="image/jpg"||value==".png"||value==".jpg"||value==".jpeg")return true;}return false;
  }
  internal static bool OfficialFrame(string raw,string expected){
   var data=Object(raw,65536);object tree;if(!data.TryGetValue("frameTree",out tree))return false;var queue=new Queue<object>();queue.Enqueue(tree);int count=0;
   while(queue.Count>0){if(++count>32)return false;var entry=queue.Dequeue() as Dictionary<string,object>;object frame,children;if(entry==null||!entry.TryGetValue("frame",out frame))return false;var info=frame as Dictionary<string,object>;object id,url;if(info==null||!info.TryGetValue("id",out id)||!info.TryGetValue("url",out url))return false;if((id as string)==expected)return WebPolicy.MessagesPage("tiktok",url as string);if(entry.TryGetValue("childFrames",out children)){var nodes=children as object[];if(nodes==null||nodes.Length>32)return false;foreach(var child in nodes)queue.Enqueue(child);}}return false;
  }
  internal static bool Dimensions(long width,long height){return width>0&&height>0&&width<=8192&&height<=8192&&width*height<=MaximumPixels;}
  private static uint Big(byte[] b,int at){return ((uint)b[at]<<24)|((uint)b[at+1]<<16)|((uint)b[at+2]<<8)|b[at+3];}
  private static int Byte(Stream stream){int value=stream.ReadByte();if(value<0)throw new InvalidDataException("Picture header incomplete");return value;}
  internal static void Header(Stream stream,string extension){
   stream.Position=0;if(extension==".png"){
    byte[] header=new byte[33];int at=0;while(at<header.Length){int count=stream.Read(header,at,header.Length-at);if(count<=0)throw new InvalidDataException("PNG header incomplete");at+=count;}
    byte[] signature={137,80,78,71,13,10,26,10};for(int i=0;i<8;i++)if(header[i]!=signature[i])throw new InvalidDataException("PNG signature required");
    if(Big(header,8)!=13||header[12]!=73||header[13]!=72||header[14]!=68||header[15]!=82||!Dimensions(Big(header,16),Big(header,20))||header[26]!=0||header[27]!=0||header[28]>1)throw new InvalidDataException("PNG dimensions/header rejected");
    int depth=header[24],color=header[25];bool valid=(color==0&&(depth==1||depth==2||depth==4||depth==8||depth==16))||(color==2&&(depth==8||depth==16))||(color==3&&(depth==1||depth==2||depth==4||depth==8))||((color==4||color==6)&&(depth==8||depth==16));if(!valid)throw new InvalidDataException("PNG format rejected");
    uint crc=0xffffffff;for(int i=12;i<29;i++){crc^=header[i];for(int bit=0;bit<8;bit++)crc=(crc&1)!=0?(crc>>1)^0xedb88320:crc>>1;}if((crc^0xffffffff)!=Big(header,29))throw new InvalidDataException("PNG header checksum rejected");
   }else{
    if(Byte(stream)!=255||Byte(stream)!=216)throw new InvalidDataException("JPEG signature required");bool found=false;
    while(stream.Position<stream.Length&&stream.Position<512*1024){if(Byte(stream)!=255)throw new InvalidDataException("JPEG marker rejected");int marker;do{marker=Byte(stream);}while(marker==255);if(marker==0||marker==216||marker==217||marker==218||marker==1||marker>=208&&marker<=215)throw new InvalidDataException("JPEG dimensions missing");int length=(Byte(stream)<<8)|Byte(stream);if(length<2||stream.Position+length-2>stream.Length)throw new InvalidDataException("JPEG segment rejected");
     if(marker==192||marker==193||marker==194){if(length<8)throw new InvalidDataException("JPEG frame rejected");int precision=Byte(stream),height=(Byte(stream)<<8)|Byte(stream),width=(Byte(stream)<<8)|Byte(stream),components=Byte(stream);if(precision!=8||(components!=1&&components!=3&&components!=4)||length!=8+3*components||!Dimensions(width,height))throw new InvalidDataException("JPEG dimensions rejected");found=true;break;}stream.Position+=length-2;
    }if(!found)throw new InvalidDataException("JPEG frame missing");
   }stream.Position=0;
  }
  [DllImport("kernel32.dll",CharSet=CharSet.Unicode,SetLastError=true)]private static extern uint GetFinalPathNameByHandle(IntPtr file,StringBuilder path,uint size,uint flags);
  internal static FileStream OpenImage(string selected,out string canonical){
   if(selected==null||selected.Length<3||selected.Length>768||!Regex.IsMatch(selected,@"\A[A-Za-z]:[\\/]"))throw new InvalidDataException("One local picture required");
   for(int i=0;i<selected.Length;i++){char c=selected[i];if(char.IsControl(c))throw new InvalidDataException("Picture path text");if(char.IsHighSurrogate(c)){if(i+1>=selected.Length||!char.IsLowSurrogate(selected[++i]))throw new InvalidDataException("Picture path Unicode");}else if(char.IsLowSurrogate(c))throw new InvalidDataException("Picture path Unicode");}
   canonical=Path.GetFullPath(selected);string extension=Path.GetExtension(canonical).ToLowerInvariant();if(extension!=".png"&&extension!=".jpg"&&extension!=".jpeg")throw new InvalidDataException("PNG or JPEG required");
   var directory=new FileInfo(canonical).Directory;int depth=0;while(directory!=null){if(++depth>64||(File.GetAttributes(directory.FullName)&FileAttributes.ReparsePoint)!=0)throw new InvalidDataException("Picture links rejected");directory=directory.Parent;}
   var attributes=File.GetAttributes(canonical);if((attributes&(FileAttributes.ReparsePoint|FileAttributes.Directory))!=0)throw new InvalidDataException("Regular picture required");
   FileStream stream=null;try{stream=new FileStream(canonical,FileMode.Open,FileAccess.Read,FileShare.Read);if(stream.Length<33||stream.Length>MaximumBytes)throw new InvalidDataException("Picture size rejected");var final=new StringBuilder(1024);uint length=GetFinalPathNameByHandle(stream.SafeFileHandle.DangerousGetHandle(),final,1024,0);string resolved=final.ToString();if(length==0||length>=1024||!resolved.StartsWith(@"\\?\",StringComparison.Ordinal)||!string.Equals(resolved.Substring(4),canonical,StringComparison.OrdinalIgnoreCase))throw new InvalidDataException("Picture path changed");Header(stream,extension);return stream;}catch{if(stream!=null)stream.Dispose();throw;}
  }
  [StructLayout(LayoutKind.Sequential,CharSet=CharSet.Unicode)]private struct Filter{[MarshalAs(UnmanagedType.LPWStr)]internal string Name;[MarshalAs(UnmanagedType.LPWStr)]internal string Spec;}
  [ComImport,Guid("42F85136-DB7E-439C-85F1-E4075D135FC8"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]private interface IFileDialog {
   [PreserveSig]int Show(IntPtr owner);void SetFileTypes(uint count,[In,MarshalAs(UnmanagedType.LPArray,SizeParamIndex=0)]Filter[] filters);void SetFileTypeIndex(uint index);void GetFileTypeIndex(out uint index);void Advise(IntPtr events,out uint cookie);void Unadvise(uint cookie);void SetOptions(uint options);void GetOptions(out uint options);void SetDefaultFolder(IShellItem item);void SetFolder(IShellItem item);void GetFolder(out IShellItem item);void GetCurrentSelection(out IShellItem item);void SetFileName([MarshalAs(UnmanagedType.LPWStr)]string name);void GetFileName(out IntPtr name);void SetTitle([MarshalAs(UnmanagedType.LPWStr)]string title);void SetOkButtonLabel([MarshalAs(UnmanagedType.LPWStr)]string text);void SetFileNameLabel([MarshalAs(UnmanagedType.LPWStr)]string text);void GetResult(out IShellItem item);void AddPlace(IShellItem item,uint placement);void SetDefaultExtension([MarshalAs(UnmanagedType.LPWStr)]string extension);void Close(int reason);void SetClientGuid(ref Guid id);void ClearClientData();void SetFilter(IntPtr filter);
  }
  [ComImport,Guid("43826D1E-E718-42EE-BC55-A1E261C37BFE"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]private interface IShellItem {
   void BindToHandler(IntPtr context,ref Guid handler,ref Guid iid,out IntPtr value);void GetParent(out IShellItem item);void GetDisplayName(uint kind,out IntPtr name);void GetAttributes(uint mask,out uint attributes);void Compare(IShellItem item,uint hints,out int order);
  }
 }
}
