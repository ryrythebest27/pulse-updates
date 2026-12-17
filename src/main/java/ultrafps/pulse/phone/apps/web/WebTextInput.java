package ultrafps.pulse.phone.apps.web;

import java.util.*;

/** Unicode-safe typed input and an all-or-nothing bounded paste for browser editors. */
public final class WebTextInput {
    public static final int MAX_PASTE=4096,PACKET=256;
    private WebTextInput(){}
    public static boolean valid(String text,int maximum,boolean newline){
        if(text==null||text.length()>maximum)return false;
        for(int i=0;i<text.length();i++){
            char c=text.charAt(i);if(Character.isHighSurrogate(c)){if(++i>=text.length()||!Character.isLowSurrogate(text.charAt(i)))return false;}
            else if(Character.isLowSurrogate(c)||Character.isISOControl(c)&&!(newline&&c=='\n'))return false;
        }return true;
    }
    /** Return null for an oversized/malformed paste; never silently keep half a message. */
    public static String paste(String source){
        if(source==null||source.length()>65536)return null;
        source=source.replace("\r\n","\n").replace('\r','\n');var out=new StringBuilder();
        for(int i=0;i<source.length();i++){
            char c=source.charAt(i);
            if(Character.isHighSurrogate(c)){if(i+1>=source.length()||!Character.isLowSurrogate(source.charAt(i+1)))return null;out.append(c).append(source.charAt(++i));}
            else if(Character.isLowSurrogate(c))return null;
            else if(!Character.isISOControl(c)||c=='\n')out.append(c);
            if(out.length()>MAX_PASTE)return null;
        }return out.toString();
    }
    public static List<String> chunks(String text){
        if(!valid(text,MAX_PASTE,true))throw new IllegalArgumentException("Browser paste bounds");var result=new ArrayList<String>();
        for(int start=0;start<text.length();){int end=Math.min(text.length(),start+PACKET);if(end<text.length()&&Character.isHighSurrogate(text.charAt(end-1)))end--;result.add(text.substring(start,end));start=end;}
        return List.copyOf(result);
    }
    /** Minecraft supplies UTF-16 units to phone apps, including paired emoji events. */
    public static final class Typed {
        private char high;
        public void clear(){high=0;}
        public String push(char value){
            if(Character.isHighSurrogate(value)){high=value;return "";}
            char previous=high;high=0;
            if(Character.isLowSurrogate(value))return previous==0?"":new String(new char[]{previous,value});
            return Character.isISOControl(value)?"":Character.toString(value);
        }
    }
}
