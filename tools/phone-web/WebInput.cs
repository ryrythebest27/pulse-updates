using System;
using System.Collections.Generic;
using System.IO;
using System.Diagnostics;
using System.Runtime.ExceptionServices;
using System.Threading;
using System.Threading.Tasks;
using System.Web.Script.Serialization;
using Microsoft.Web.WebView2.Core;

namespace Pulse.PhoneWeb {
    /** The only CDP input methods. Callers cannot supply a method, selector, script or URL. */
    internal static class WebInput {
        private static readonly JavaScriptSerializer Json=new JavaScriptSerializer{MaxJsonLength=WebPolicy.MaxCommand,RecursionLimit=4};
        /** One bounded mobile gesture. It never injects a script or changes page media. */
        internal static Task Swipe(CoreWebView2 core,WebCommand command,double zoom){return SwipeCancelable(core,command,zoom,CancellationToken.None);}
        private static double[] SwipePath(int delta,double zoom){
            if(double.IsNaN(zoom)||double.IsInfinity(zoom)||zoom<0.5||zoom>3.0)throw new InvalidDataException("Browser zoom out of bounds");
            double height=WebPolicy.Height/zoom,travel=Math.Max(height*.25,Math.Min(height*.60,Math.Abs((double)delta)/zoom));
            double start=height*(delta>0?.74:.26),end=Math.Max(height*.12,Math.Min(height*.88,start+(delta>0?-travel:travel)));
            return new[]{WebPolicy.Width/zoom*.5,start,end};
        }
        // Cancellation is also used by the local cleanup proof. A closing view
        // can reject the final end event; the original failure is preserved.
        internal static async Task SwipeCancelable(CoreWebView2 core,WebCommand command,double zoom,CancellationToken cancellation){
            if(command==null||command.Name!="wheel")throw new InvalidDataException("Expected wheel gesture");
            double[] path=SwipePath(command.Delta,zoom);if(command.Delta==0)return;
            if(core==null)throw new ArgumentNullException("core");cancellation.ThrowIfCancellationRequested();
            Exception failure=null;bool touched=false;var clock=Stopwatch.StartNew();
            try{
                touched=true;await Touch(core,"touchStart",path[0],path[1],true);
                for(int step=1;step<=8;step++){
                    int rest=step*16-(int)clock.ElapsedMilliseconds;if(rest>0)await Task.Delay(rest,cancellation);cancellation.ThrowIfCancellationRequested();
                    double t=step/8.0;t=t*t*(3-2*t);await Touch(core,"touchMove",path[0],path[1]+(path[2]-path[1])*t,true);
                }
            }catch(Exception error){failure=error;}
            // C#5 has no await-in-finally. This unconditional cleanup is its
            // asynchronous equivalent, including canceled/failing movement.
            if(touched)try{await Touch(core,"touchEnd",0,0,false);}catch(Exception error){if(failure==null)failure=error;}
            if(failure!=null)ExceptionDispatchInfo.Capture(failure).Throw();
        }
        private static Task<string> Touch(CoreWebView2 core,string kind,double x,double y,bool active){
            object[] points=active?new object[]{new Dictionary<string,object>{{"x",x},{"y",y},{"radiusX",1},{"radiusY",1},{"force",1},{"id",1}}}:new object[0];
            return core.CallDevToolsProtocolMethodAsync("Input.dispatchTouchEvent",Json.Serialize(new Dictionary<string,object>{{"type",kind},{"touchPoints",points}}));
        }
        /** IPC modifiers use PhoneInput bits: Shift1, Control2, Alt4, Meta8.
         * CDP uses Alt1, Control2, Meta4, Shift8. Old packets default to none. */
        internal static Dictionary<string,object> KeyFields(WebCommand command){
            if(command==null||command.Name!="key"||command.Modifiers<0||command.Modifiers>15)throw new InvalidDataException("Expected bounded key command");
            var keys=new Dictionary<string,int>{{"ENTER",13},{"TAB",9},{"ESCAPE",27},{"BACKSPACE",8},{"DELETE",46},{"LEFT",37},{"RIGHT",39},{"UP",38},{"DOWN",40},{"HOME",36},{"END",35},{"PAGEUP",33},{"PAGEDOWN",34},{"SELECTALL",65}};
            var names=new Dictionary<string,string>{{"ENTER","Enter"},{"TAB","Tab"},{"ESCAPE","Escape"},{"BACKSPACE","Backspace"},{"DELETE","Delete"},{"LEFT","ArrowLeft"},{"RIGHT","ArrowRight"},{"UP","ArrowUp"},{"DOWN","ArrowDown"},{"HOME","Home"},{"END","End"},{"PAGEUP","PageUp"},{"PAGEDOWN","PageDown"},{"SELECTALL","a"}};
            int native=command.Modifiers|(command.Text=="SELECTALL"?2:0),mods=((native&1)!=0?8:0)|((native&2)!=0?2:0)|((native&4)!=0?1:0)|((native&8)!=0?4:0);
            var fields=new Dictionary<string,object>{{"type","rawKeyDown"},{"key",names[command.Text]},{"code",command.Text=="SELECTALL"?"KeyA":names[command.Text]},{"windowsVirtualKeyCode",keys[command.Text]},{"nativeVirtualKeyCode",keys[command.Text]},{"modifiers",mods}};
            // Enter has a character event as well as keydown. Without it,
            // contenteditable/textarea defaults can receive no line break.
            if(command.Text=="ENTER"&&(native&14)==0){fields["type"]="keyDown";fields["text"]="\r";fields["unmodifiedText"]="\r";}
            return fields;
        }
        internal static async Task Apply(CoreWebView2 core,WebCommand command,double zoom){
            if(double.IsNaN(zoom)||double.IsInfinity(zoom)||zoom<0.5||zoom>3.0)throw new InvalidDataException("Browser zoom out of bounds");
            switch(command.Name){
                case "text":await core.CallDevToolsProtocolMethodAsync("Input.insertText",Json.Serialize(new Dictionary<string,object>{{"text",command.Text}}));return;
                case "key":{
                    var fields=KeyFields(command);await core.CallDevToolsProtocolMethodAsync("Input.dispatchKeyEvent",Json.Serialize(fields));fields["type"]="keyUp";fields.Remove("text");fields.Remove("unmodifiedText");await core.CallDevToolsProtocolMethodAsync("Input.dispatchKeyEvent",Json.Serialize(fields));return;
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
