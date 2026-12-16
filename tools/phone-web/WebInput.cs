using System;
using System.Collections.Generic;
using System.IO;
using System.Threading.Tasks;
using System.Web.Script.Serialization;
using Microsoft.Web.WebView2.Core;

namespace Pulse.PhoneWeb {
    /** The only CDP input methods. Callers cannot supply a method, selector, script or URL. */
    internal static class WebInput {
        private static readonly JavaScriptSerializer Json=new JavaScriptSerializer{MaxJsonLength=WebPolicy.MaxCommand,RecursionLimit=4};
        internal static async Task Apply(CoreWebView2 core,WebCommand command,double zoom){
            if(double.IsNaN(zoom)||double.IsInfinity(zoom)||zoom<0.5||zoom>3.0)throw new InvalidDataException("Browser zoom out of bounds");
            switch(command.Name){
                case "text":await core.CallDevToolsProtocolMethodAsync("Input.insertText",Json.Serialize(new Dictionary<string,object>{{"text",command.Text}}));return;
                case "key":{
                    var keys=new Dictionary<string,int>{{"ENTER",13},{"TAB",9},{"ESCAPE",27},{"BACKSPACE",8},{"DELETE",46},{"LEFT",37},{"RIGHT",39},{"UP",38},{"DOWN",40},{"HOME",36},{"END",35},{"PAGEUP",33},{"PAGEDOWN",34},{"SELECTALL",65}};
                    var names=new Dictionary<string,string>{{"ENTER","Enter"},{"TAB","Tab"},{"ESCAPE","Escape"},{"BACKSPACE","Backspace"},{"DELETE","Delete"},{"LEFT","ArrowLeft"},{"RIGHT","ArrowRight"},{"UP","ArrowUp"},{"DOWN","ArrowDown"},{"HOME","Home"},{"END","End"},{"PAGEUP","PageUp"},{"PAGEDOWN","PageDown"},{"SELECTALL","a"}};
                    var fields=new Dictionary<string,object>{{"type","keyDown"},{"key",names[command.Text]},{"code",command.Text=="SELECTALL"?"KeyA":names[command.Text]},{"windowsVirtualKeyCode",keys[command.Text]},{"nativeVirtualKeyCode",keys[command.Text]},{"modifiers",command.Text=="SELECTALL"?2:0}};await core.CallDevToolsProtocolMethodAsync("Input.dispatchKeyEvent",Json.Serialize(fields));fields["type"]="keyUp";await core.CallDevToolsProtocolMethodAsync("Input.dispatchKeyEvent",Json.Serialize(fields));return;
                }
                case "click":{
                    var fields=new Dictionary<string,object>{{"type","mousePressed"},{"x",command.X/zoom},{"y",command.Y/zoom},{"button","left"},{"buttons",1},{"clickCount",1}};await core.CallDevToolsProtocolMethodAsync("Input.dispatchMouseEvent",Json.Serialize(fields));fields["type"]="mouseReleased";fields["buttons"]=0;await core.CallDevToolsProtocolMethodAsync("Input.dispatchMouseEvent",Json.Serialize(fields));return;
                }
                case "wheel":await core.CallDevToolsProtocolMethodAsync("Input.dispatchMouseEvent",Json.Serialize(new Dictionary<string,object>{{"type","mouseWheel"},{"x",command.X/zoom},{"y",command.Y/zoom},{"deltaX",0},{"deltaY",command.Delta/zoom}}));return;
                default:throw new InvalidDataException("Unsupported browser input");
            }
        }
    }
}
