using System;
using System.Collections.Generic;
using System.IO;
using System.Text;
using System.Web.Script.Serialization;

namespace Pulse.PhoneWeb {
    internal sealed class WebCommand {
        internal string Name,Text;
        internal int X,Y,Delta;
        internal bool Value;
        internal static WebCommand Parse(byte[] bytes) {
            if(bytes.Length==0||bytes.Length>WebPolicy.MaxCommand)throw new InvalidDataException("Command length");
            string text=new UTF8Encoding(false,true).GetString(bytes);
            // Commands are flat objects. Reject duplicate fields before the framework parser.
            var seen=new HashSet<string>();bool quoted=false,escape=false;int depth=0;string token="";
            for(int i=0;i<text.Length;i++){
                char c=text[i];
                if(quoted){if(escape){escape=false;token+='?';}else if(c=='\\')escape=true;else if(c=='\"'){quoted=false;int next=i+1;while(next<text.Length&&char.IsWhiteSpace(text[next]))next++;if(next<text.Length&&text[next]==':'){if(token.IndexOf('?')>=0||!seen.Add(token))throw new InvalidDataException("Duplicate command field");}}else token+=c;}
                else if(c=='\"'){quoted=true;token="";}else if(c=='{'||c=='['){if(++depth>1||c=='[')throw new InvalidDataException("Nested command");}else if(c=='}'||c==']'){if(--depth<0||c==']')throw new InvalidDataException("Invalid command");}
            }
            if(quoted||depth!=0)throw new InvalidDataException("Incomplete command");
            var json=new JavaScriptSerializer{MaxJsonLength=WebPolicy.MaxCommand,RecursionLimit=4};var fields=json.DeserializeObject(text) as Dictionary<string,object>;
            if(fields==null||!fields.ContainsKey("cmd")||!(fields["cmd"] is string))throw new InvalidDataException("Command object");
            var command=new WebCommand{Name=(string)fields["cmd"]};
            switch(command.Name){
                case "ping":case "quit":case "back":case "reload":Keys(fields,"cmd");break;
                case "click":Keys(fields,"cmd","x","y");command.X=Integer(fields,"x",0,WebPolicy.Width-1);command.Y=Integer(fields,"y",0,WebPolicy.Height-1);break;
                case "wheel":Keys(fields,"cmd","x","y","delta");command.X=Integer(fields,"x",0,WebPolicy.Width-1);command.Y=Integer(fields,"y",0,WebPolicy.Height-1);command.Delta=Integer(fields,"delta",-936,936);break;
                case "text":Keys(fields,"cmd","text");command.Text=String(fields,"text",256);foreach(char c in command.Text)if(c<32||c==127)throw new InvalidDataException("Control text");break;
                case "key":Keys(fields,"cmd","key");command.Text=String(fields,"key",16);if(!new HashSet<string>{"ENTER","TAB","ESCAPE","BACKSPACE","DELETE","LEFT","RIGHT","UP","DOWN","HOME","END","PAGEUP","PAGEDOWN","SELECTALL"}.Contains(command.Text))throw new InvalidDataException("Unsupported key");break;
                case "route":Keys(fields,"cmd","route");command.Text=String(fields,"route",16);if(command.Text!="home"&&command.Text!="party")throw new InvalidDataException("Unsupported route");break;
                case "mute":Keys(fields,"cmd","value");if(!(fields["value"] is bool))throw new InvalidDataException("Mute boolean");command.Value=(bool)fields["value"];break;
                default:throw new InvalidDataException("Unsupported command");
            }return command;
        }
        private static void Keys(Dictionary<string,object> f,params string[] names){if(f.Count!=names.Length)throw new InvalidDataException("Unexpected command fields");foreach(string n in names)if(!f.ContainsKey(n))throw new InvalidDataException("Missing command field");}
        private static int Integer(Dictionary<string,object> f,string n,int min,int max){if(!(f[n] is int))throw new InvalidDataException("Expected integer");int v=(int)f[n];if(v<min||v>max)throw new InvalidDataException("Integer bounds");return v;}
        private static string String(Dictionary<string,object> f,string n,int max){var s=f[n] as string;if(s==null||s.Length>max||s.IndexOf('\0')>=0)throw new InvalidDataException("Text bounds");return s;}
    }
    internal static class WebWire {
        internal static byte[] Read(Stream input) {
            byte[] header=new byte[4];int first=input.ReadByte();if(first<0)return null;header[0]=(byte)first;ReadExact(input,header,1,3);
            int size=(header[0]<<24)|(header[1]<<16)|(header[2]<<8)|header[3];if(size<1||size>WebPolicy.MaxCommand)throw new InvalidDataException("Command frame length");byte[] data=new byte[size];ReadExact(input,data,0,size);return data;
        }
        private static void ReadExact(Stream stream,byte[] b,int at,int count){while(count>0){int n=stream.Read(b,at,count);if(n<=0)throw new EndOfStreamException();at+=n;count-=n;}}
        internal static void Write(Stream output,byte kind,byte[] body){int size=body.Length+1;if(size<2||size>WebPolicy.MaxFrame)throw new InvalidDataException("Output frame length");output.WriteByte((byte)(size>>24));output.WriteByte((byte)(size>>16));output.WriteByte((byte)(size>>8));output.WriteByte((byte)size);output.WriteByte(kind);output.Write(body,0,body.Length);output.Flush();}
    }
}
