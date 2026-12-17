using System;
using System.IO;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Security.Cryptography;

/** Configuration-only COM smoke. Never calls Show, GetResult or a file API. */
internal static class DialogConfigurationChecks {
 private static int checks;
 private static void Check(bool value,string label){if(!value)throw new InvalidDataException(label);checks++;Console.WriteLine("DIALOG CONFIG PASS "+label);}
 [STAThread]public static int Main(string[] args){object dialog=null;try{
  if(args.Length!=1)throw new InvalidDataException("Expected exact candidate helper");var assembly=Assembly.LoadFrom(Path.GetFullPath(args[0]));var selection=assembly.GetType("Pulse.PhoneWeb.PhotoSelection",true);var contract=selection.GetNestedType("IFileDialog",BindingFlags.NonPublic);var filter=selection.GetNestedType("Filter",BindingFlags.NonPublic);Check(contract!=null&&filter!=null,"Uses exact compiled private dialog interface and filter layout");
  dialog=Activator.CreateInstance(Type.GetTypeFromCLSID(new Guid("DC1C5A9C-E88A-4DDE-A5A1-60F82A20AEF7")));Check(Marshal.IsComObject(dialog),"Actual Windows FileOpenDialog COM object created without showing UI");
  uint options=0x4|0x40|0x800|0x1000|0x100000|0x2000000;contract.GetMethod("SetOptions").Invoke(dialog,new object[]{options});object[] readOptions={0u};contract.GetMethod("GetOptions").Invoke(dialog,readOptions);Check((uint)readOptions[0]==options,"Actual option vtable accepts strict single-file and no-recent/link settings");
  object entry=Activator.CreateInstance(filter);filter.GetField("Name",BindingFlags.Instance|BindingFlags.NonPublic).SetValue(entry,"Pictures (PNG or JPEG)");filter.GetField("Spec",BindingFlags.Instance|BindingFlags.NonPublic).SetValue(entry,"*.png;*.jpg;*.jpeg");var entries=Array.CreateInstance(filter,1);entries.SetValue(entry,0);contract.GetMethod("SetFileTypes").Invoke(dialog,new object[]{1u,entries});Check(true,"Exact private filter struct array marshals through real SetFileTypes");
  contract.GetMethod("SetFileTypeIndex").Invoke(dialog,new object[]{1u});object[] index={0u};contract.GetMethod("GetFileTypeIndex").Invoke(dialog,index);Check((uint)index[0]==1,"File-type vtable slot round-trips the selected PNG/JPEG filter");
  contract.GetMethod("SetTitle").Invoke(dialog,new object[]{"Select one picture to share with TikTok"});contract.GetMethod("SetOkButtonLabel").Invoke(dialog,new object[]{"Select picture"});Check(true,"Actual title and explicit selection label methods marshal successfully");
  int remaining=Marshal.ReleaseComObject(dialog);dialog=null;Check(remaining==0,"Owned COM reference released without displaying or selecting anything");
  string hash;using(var sha=SHA256.Create())using(var file=File.OpenRead(args[0]))hash=BitConverter.ToString(sha.ComputeHash(file)).Replace("-","").ToLowerInvariant();Console.WriteLine("DIALOG CONFIG CHECKS="+checks+" PASS helperSHA256="+hash+"; Show/GetResult never called; appearance unverified");return 0;
 }catch(Exception error){for(int i=0;i<5&&error.InnerException!=null;i++)error=error.InnerException;try{Console.Error.WriteLine("DIALOG CONFIG FAIL "+error.GetType().Name+": "+error.Message.Substring(0,Math.Min(180,error.Message.Length)));}catch{}return 1;}finally{if(dialog!=null)try{Marshal.ReleaseComObject(dialog);}catch{}}}
}
