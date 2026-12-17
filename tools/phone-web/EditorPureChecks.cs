using System;
using System.Collections.Generic;
using System.IO;
using System.Text;

namespace Pulse.PhoneWeb {
 internal static class EditorPureChecks {
  private static int checks;
  private static void Check(bool value,string label){if(!value)throw new InvalidDataException(label);checks++;}
  private static void Reject(Action action,string label){bool failed=false;try{action();}catch{failed=true;}Check(failed,label);}
  private static WebCommand Parse(string value){return WebCommand.Parse(Encoding.UTF8.GetBytes(value));}
  private static WebCommand Key(string key,int mods){return Parse("{\"cmd\":\"key\",\"key\":\""+key+"\",\"mods\":"+mods+"}");}
  public static int Main(string[] args){try{
   if(PureUploadChecks.Main(args)!=0)return 1;
   Check(Parse("{\"cmd\":\"key\",\"key\":\"ENTER\"}").Modifiers==0,"Legacy key packets have no modifiers");
   for(int mask=0;mask<16;mask++){
    var command=Key("LEFT",mask);var fields=WebInput.KeyFields(command);int expected=((mask&1)!=0?8:0)|((mask&2)!=0?2:0)|((mask&4)!=0?1:0)|((mask&8)!=0?4:0);
    Check(command.Modifiers==mask&&(int)fields["modifiers"]==expected,"Each normalized modifier maps exactly to CDP");
    Check((string)fields["type"]=="rawKeyDown"&&!fields.ContainsKey("text"),"Navigation commands never synthesize characters");
   }
   foreach(int mask in new[]{0,1}){var fields=WebInput.KeyFields(Key("ENTER",mask));Check((string)fields["type"]=="keyDown"&&(string)fields["text"]=="\r"&&(string)fields["unmodifiedText"]=="\r","Plain/Shift Enter carry the ordinary character event");}
   foreach(int mask in new[]{2,4,8,3,15}){var fields=WebInput.KeyFields(Key("ENTER",mask));Check((string)fields["type"]=="rawKeyDown"&&!fields.ContainsKey("text"),"Control/Alt/Meta shortcuts do not insert an Enter character");}
   Check((int)WebInput.KeyFields(Parse("{\"cmd\":\"key\",\"key\":\"SELECTALL\"}"))["modifiers"]==2,"Legacy Select all retains Control");
   Check((int)WebInput.KeyFields(Key("SELECTALL",1))["modifiers"]==10,"Select all preserves explicit Shift alongside Control");
   foreach(string raw in new[]{"{\"cmd\":\"key\",\"key\":\"LEFT\",\"mods\":-1}","{\"cmd\":\"key\",\"key\":\"LEFT\",\"mods\":16}","{\"cmd\":\"key\",\"key\":\"LEFT\",\"mods\":1.5}","{\"cmd\":\"key\",\"key\":\"LEFT\",\"mods\":true}","{\"cmd\":\"key\",\"key\":\"LEFT\",\"mods\":null}","{\"cmd\":\"key\",\"key\":\"LEFT\",\"mods\":1,\"mods\":2}","{\"cmd\":\"key\",\"key\":\"LEFT\",\"mods\":1,\"url\":\"https://example.invalid\"}"})Reject(()=>Parse(raw),"Malformed/extra/duplicate modifiers rejected");
   Check(Parse("{\"cmd\":\"text\",\"text\":\"first\\nsecond 💎\"}").Text=="first\nsecond 💎","Multiline text and complete supplementary Unicode survive parsing");
   Check(Parse("{\"cmd\":\"text\",\"text\":\"\\ud83d\\udc8e\"}").Text=="💎","Escaped supplementary Unicode survives parsing");
   Check(Parse("{\"cmd\":\"text\",\"text\":\"\\\\ud800\"}").Text=="\\ud800","Literal backslash-u text is not a Unicode escape");
   Check(Parse("{\"cmd\":\"text\",\"text\":\""+new string('x',254)+"💎\"}").Text.Length==256,"Paired Unicode fits the exact packet bound");
   foreach(string text in new[]{"\\ud800","\\udc00","\\ud800x","\\ud800\\ud800","\\t","\\r","\\u0000","\\u007f","\\u0085","\\u009f",new string('x',257)})Reject(()=>Parse("{\"cmd\":\"text\",\"text\":\""+text+"\"}"),"Incomplete Unicode/non-LF controls/oversized text rejected");
   foreach(string route in new[]{"messages","following"}){
    Check(WebPolicy.Route("tiktok",route)=="https://www.tiktok.com/"+route,"Social shortcut uses one fixed official website route");
    Check(Parse("{\"cmd\":\"route\",\"route\":\""+route+"\"}").Text==route,"Fixed social route reaches parsed command");
    Reject(()=>WebPolicy.Route("krillion",route),"Another app cannot open TikTok social shortcuts");
   }
   foreach(string route in new[]{"https://example.invalid","/messages","messages?recipient=someone","comments","send"})Reject(()=>Parse("{\"cmd\":\"route\",\"route\":\""+route+"\"}"),"No arbitrary URL, recipient or synthetic comment/send route exists");
   Console.WriteLine("EDITOR PURE CHECKS="+checks+" PASS; fixed input commands only");return 0;
  }catch(Exception error){try{Console.Error.WriteLine("EDITOR PURE FAIL "+error.GetType().Name+": "+error.Message.Substring(0,Math.Min(160,error.Message.Length)));}catch{}return 1;}}
 }
}
