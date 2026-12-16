package ultrafps.pulse.phone;

import com.mojang.blaze3d.platform.InputConstants;

/** Boundary between Minecraft's SDL scancodes and the phone games' portable key vocabulary. */
public final class PhoneInput {
    private PhoneInput(){}
    public static int key(int scancode){
        if(scancode>=4&&scancode<=29)return 65+scancode-4;
        if(scancode>=30&&scancode<=38)return 49+scancode-30;
        if(scancode>=58&&scancode<=69)return 290+scancode-58;
        if(scancode>=104&&scancode<=115)return 302+scancode-104;
        if(scancode>=89&&scancode<=97)return 321+scancode-89;
        return switch(scancode){
            case 39->48;case 40->257;case 41->256;case 42->259;case 43->258;case 44->32;
            case 45->45;case 46->61;case 47->91;case 48->93;case 49->92;case 51->59;
            case 52->39;case 53->96;case 54->44;case 55->46;case 56->47;case 57->280;
            case 70->283;case 71->281;case 72->284;case 73->260;case 74->268;case 75->266;
            case 76->261;case 77->269;case 78->267;case 79->262;case 80->263;case 81->264;case 82->265;
            case 83->282;case 84->331;case 85->332;case 86->333;case 87->334;case 88->335;
            case 98->320;case 99->330;case 101->348;
            case 224->341;case 225->340;case 226->342;case 227->343;
            case 228->345;case 229->344;case 230->346;case 231->347;default->-1;
        };
    }
    public static int modifiers(int sdl){
        return ((sdl&3)!=0?1:0)|((sdl&192)!=0?2:0)|((sdl&768)!=0?4:0)|
            ((sdl&3072)!=0?8:0)|((sdl&8192)!=0?16:0)|((sdl&4096)!=0?32:0);
    }
    public static boolean held(int gameKey){
        for(int scan=4;scan<=231;scan++)if(key(scan)==gameKey)return InputConstants.isKeyDown(scan);
        return false;
    }
}
