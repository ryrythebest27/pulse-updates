using System;
using System.IO;
using System.Text;

namespace Pulse.PhoneWeb {
 internal static class MessagesPureChecks {
  private static int checks;
  private static void Check(bool value,string label){if(!value)throw new InvalidDataException(label);checks++;}
  private static void Reject(Action value,string label){bool rejected=false;try{value();}catch{rejected=true;}Check(rejected,label);}
  public static int Main(string[] args){try{
   if(PhotoPureChecks.Main(args)!=0)return 1;
   foreach(string path in new[]{"/messages","/messages/","/messages/synthetic-thread","/messages?lang=en"})Check(WebPolicy.MessagesOutcome("tiktok","https://www.tiktok.com"+path)=="messages-ready","Only an official Messages path classifies as page-ready");
   foreach(string path in new[]{"/login","/login/","/login/phone-or-email","/login?redirect_url=fixture"})Check(WebPolicy.MessagesOutcome("tiktok","https://www.tiktok.com"+path)=="messages-login-required","Normal official login path classifies without reading page/account content");
   foreach(string url in new[]{null,"about:blank","https://www.tiktok.com/foryou","https://www.tiktok.com/explore","https://www.tiktok.com/messages-evil","https://www.tiktok.com/login-evil","https://www.tiktok.com.evil.invalid/messages","https://user:secret@www.tiktok.com/login","http://www.tiktok.com/messages"})Check(WebPolicy.MessagesOutcome("tiktok",url)=="messages-redirected","Other destinations never claim Messages or login success");
   Reject(()=>WebPolicy.MessagesOutcome("krillion","https://www.tiktok.com/messages"),"Cross-app classifier rejected");
   Check(WebPolicy.PageZoom("tiktok","full","https://www.tiktok.com/messages")==.5&&WebPolicy.Width/.5==1120,"Full Messages fixed zoom yields1120CSS pixels");
   foreach(string url in new[]{"https://www.tiktok.com/foryou","https://www.tiktok.com/following","https://www.tiktok.com/login","https://www.tiktok.com/upload","https://www.tiktok.com/messages-evil"})Check(WebPolicy.PageZoom("tiktok","full",url)==1,"Leaving Messages restores ordinary desktop zoom");
   foreach(string url in new[]{"https://www.tiktok.com/messages","https://www.tiktok.com/foryou"})Check(WebPolicy.PageZoom("tiktok","phone",url)==1.25,"Phone feed presentation remains unchanged");
   foreach(string path in new[]{"/setting","/setting/","/setting?lang=en"})Check(WebPolicy.RouteOutcome("tiktok","account","https://www.tiktok.com"+path)=="account-ready"&&WebPolicy.PageZoom("tiktok","full","https://www.tiktok.com"+path)==.5,"Exact Account settings path gets fixed ready classification and wide desktop layout");
   Check(WebPolicy.RouteOutcome("tiktok","account","https://www.tiktok.com/login")=="account-login-required"&&WebPolicy.RouteOutcome("tiktok","account","https://www.tiktok.com/foryou")=="account-redirected","Account login and feed redirect do not masquerade as settings");
   Reject(()=>WebPolicy.RouteOutcome("tiktok","profile","https://www.tiktok.com/@someone"),"No guessed profile intent exists");
   Check(WebPolicy.Route("tiktok","account")=="https://www.tiktok.com/setting","Account shortcut is fixed official settings rather than guessed own profile");
   Check(WebCommand.Parse(Encoding.UTF8.GetBytes("{\"cmd\":\"route\",\"route\":\"account\"}")).Text=="account","Fixed account enum parses");Reject(()=>WebPolicy.Route("krillion","account"),"Another app cannot use account shortcut");
   foreach(string route in new[]{"profile","@me","setting?change=anything","https://example.invalid"})Reject(()=>WebCommand.Parse(Encoding.UTF8.GetBytes("{\"cmd\":\"route\",\"route\":\""+route+"\"}")),"No arbitrary profile, setting operation or URL accepted");
   Console.WriteLine("MESSAGES PURE CHECKS="+checks+" PASS; fixed route classification only");return 0;
  }catch(Exception error){try{Console.Error.WriteLine("MESSAGES PURE FAIL "+error.GetType().Name+": "+error.Message.Substring(0,Math.Min(180,error.Message.Length)));}catch{}return 1;}}
 }
}
