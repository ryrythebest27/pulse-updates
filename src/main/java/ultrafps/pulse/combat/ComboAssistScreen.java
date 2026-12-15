package ultrafps.pulse.combat;

import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.ascension.GroveCanvas;

/** Three independent control lanes, with native sharp text and help beside each setting. */
public final class ComboAssistScreen extends Screen {
    private final Screen parent;private final GroveCanvas c=new GroveCanvas();private final List<Hit> hits=new ArrayList<>();
    private record Hit(float x,float y,float w,float h,Runnable action){}
    private final float[] scroll=new float[3],maximum=new float[3];private float scale,x,y,mx,my;
    private Setting.Num sliding;private float sliderX,sliderW;private boolean binding;
    private Setting help;private float helpY;
    private static final int BG=0xff161b24,PANEL=0xff222a36,TEXT=0xffedf0f5,MUTED=0xffadb7ca;
    private static final int[] COLORS={0xff86cdb8,0xffb9a1ef,0xfff0ab8a};
    public ComboAssistScreen(Screen parent){super(Component.literal("Combo Assist"));this.parent=parent;}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractBackground(GuiGraphicsExtractor g,int a,int b,float p){}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float partial){
        scale=Math.max(.1f,Math.min((width-12)/1200f,(height-12)/790f));x=(width/scale-1200)/2;y=(height/scale-790)/2;mx=mouseX/scale;my=mouseY/scale;hits.clear();help=null;
        var combo=ComboAssist.instance;var focus=ComboAssist.target(minecraft);c.begin(g,width,height,scale);c.fill(x,y,1200,790,BG);c.outline(x,y,1200,790,1,0xff495366);
        c.text("pulse.",x+25,y+20,1.8f,0xffed8998,true);c.text("COMBO ASSIST",x+137,y+29,1.1f,TEXT,true);
        button(combo.active()?"Master ON":"Master OFF",x+520,y+16,150,36,0xffed8998,combo::toggle);
        button(binding?"Press key / Esc clears":"Toggle key: "+(combo.key.v<0?"None":Pulse.keyName(combo.key.v)),x+684,y+16,230,36,MUTED,()->binding=true);
        button("Close",x+1063,y+16,110,36,MUTED,this::onClose);
        c.text(focus==null?"1. Enable   2. Hit a player once   3. Keep fighting":"Locked: "+focus.getName().getString(),x+27,y+78,1.25f,TEXT,true);
        if(focus!=null)button("Release target",x+985,y+68,188,30,0xffed8998,ComboAssist::clear);
        c.text("Your full attack bar controls hits. Manual turns stay yours. Hover ? for simple help.",x+27,y+105,1.05f,MUTED,false);
        lane(0,"01 / AIM",combo.aimPart,"Follow your first successful hit.",aimSettings());
        lane(1,"02 / 360",combo.spinPart,"You start the spin. We help catch it.",List.of(CombatModules.aim.catchStrength,CombatModules.aim.catchWindow));
        lane(2,"03 / AUTO HIT",combo.hitPart,"Charge, criticals and movement.",CombatModules.autoHit.settings.stream().filter(s->s!=CombatModules.autoHit.targets).toList());
        c.text(AutoHitActions.status+"  •  "+CooldownSpacing.status,x+27,y+751,1.02f,MUTED,false);
        c.text("Attribute Swap is a separate card. All settings save automatically.",x+27,y+773,.92f,MUTED,false);
        if(help!=null)tooltip();c.end();
    }
    private List<Setting> aimSettings(){var a=CombatModules.aim;return a.settings.stream().filter(s->s!=a.assist360&&s!=a.catchStrength&&s!=a.catchWindow&&s!=a.fov&&s!=a.customRange&&s!=a.acquireRange).toList();}
    private void lane(int index,String name,Setting.Bool enabled,String subtitle,List<Setting> settings){
        float a=x+24+index*388,b=y+145,w=376,top=b+96,bottom=y+731;c.fill(a,b,w,bottom-b,PANEL);c.fill(a,b,w,3,COLORS[index]);
        c.text(name,a+18,b+20,1.5f,COLORS[index],true);button(enabled.v?"ON":"OFF",a+w-86,b+14,69,32,COLORS[index],()->{ComboAssist.instance.setPart(index,!enabled.v);if(index==1)SpinAssist.clear();if(index==0)RealisticAim.clear();if(index==2){AutoHitActions.reset();CooldownSpacing.clear();}});
        c.text(subtitle,a+18,b+60,1.05f,MUTED,false);c.clip(a+1,top,w-2,bottom-top);
        float row=top-scroll[index];
        for(Setting s:settings){if(index!=1&&!s.visible())continue;float h=s instanceof Setting.Num?78:s instanceof Setting.Choice?70:52;
            if(row+h>=top&&row<bottom)row(s,a+16,row,w-32,index,top,bottom);row+=h;
        }
        if(index==1){
            row+=25;c.text("HOW IT FEELS",a+18,row,1,COLORS[index],true);row+=36;
            for(String line:List.of("Begin a deliberate full turn away.","The first part stays completely free.","Near the opponent, motion slows.","Aim settles back onto their body.","Strong new input overrides the catch.")){c.wrap(line,a+18,row,w-36,1.15f,MUTED,false,2);row+=45;}
            c.text("No automatic spin or extra attack.",a+18,row,1.05f,COLORS[index],true);row+=40;
        }
        maximum[index]=Math.max(0,row+scroll[index]-bottom+10);scroll[index]=Math.min(scroll[index],maximum[index]);c.unclip();
        if(maximum[index]>0){float height=bottom-top,thumb=Math.max(25,height*height/(height+maximum[index]));c.fill(a+w-5,top+(height-thumb)*scroll[index]/maximum[index],3,thumb,COLORS[index]);}
    }
    private void row(Setting s,float a,float b,float w,int lane,float top,float bottom){
        c.text(s.name,a,b+7,1.4f,TEXT,true);String explanation=SettingsHelp.text(s);if(explanation!=null){
            float q=a+w-15;boolean hot=hover(q-4,Math.max(top,b+1),24,Math.max(0,Math.min(bottom,b+27)-Math.max(top,b+1)));c.fill(q-3,b+1,21,23,hot?0xff536077:0xff354152);c.center("?",q+7,b+5,1,COLORS[lane],true);if(hot){help=s;helpY=b;}
        }
        if(s instanceof Setting.Num n){
            c.text(n.display(),a,b+29,1.1f,COLORS[lane],true);float sy=b+56,sw=w-8;double fill=(n.v-n.min)/Math.max(.001,n.max-n.min);c.fill(a,sy,sw,4,0xff111824);c.fill(a,sy,(float)(sw*fill),4,COLORS[lane]);c.fill(a+(float)(sw*fill)-4,sy-4,8,12,TEXT);
            clippedHit(a,sy-9,sw,23,top,bottom,()->{sliding=n;sliderX=a;sliderW=sw;slide();});
        }else if(s instanceof Setting.Bool flag){
            c.text(flag.v?"Enabled":"Disabled",a,b+29,1.05f,flag.v?COLORS[lane]:MUTED,false);clippedHit(a,b+24,w,24,top,bottom,()->{flag.v=!flag.v;Pulse.markDirty();});
        }else if(s instanceof Setting.Choice choice){
            c.fill(a,b+30,w,29,0xff303d51);c.text(choice.current()+"  ›",a+9,b+37,1.1f,COLORS[lane],false);clippedHit(a,b+30,w,29,top,bottom,()->{choice.cycle(1);Pulse.markDirty();});
        }else if(s instanceof Setting.Action action){c.text(action.label.get(),a,b+28,1.02f,MUTED,false);}
        c.fill(a,b+(s instanceof Setting.Num?75:s instanceof Setting.Choice?67:49),w,1,0xff303846);
    }
    private void tooltip(){
        c.unclip();c.layer();float w=450,a=Math.max(x+12,Math.min(mx-w+18,x+1200-w-12)),b=Math.max(y+130,Math.min(helpY+32,y+480));
        c.fill(a+3,b+3,w,222,0xaa000000);c.fill(a,b,w,222,0xff303c4e);c.outline(a,b,w,222,1,0xffefbd99);c.text(help.name,a+16,b+15,1.4f,0xfff4cf9c,true);
        String[] parts=SettingsHelp.text(help).split("\n\n");float row=b+49;for(String part:parts){c.wrap(part,a+16,row,w-32,1.15f,TEXT,false,6);row+=part.length()>125?89:65;}
    }
    private void slide(){if(sliding!=null){sliding.set(sliding.min+(sliding.max-sliding.min)*Math.max(0,Math.min(1,(mx-sliderX)/sliderW)));Pulse.markDirty();}}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){mx=(float)e.x()/scale;my=(float)e.y()/scale;if(e.button()!=1)return false;for(int i=hits.size()-1;i>=0;i--){Hit h=hits.get(i);if(hover(h.x,h.y,h.w,h.h)){h.action.run();return true;}}return true;}
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){mx=(float)e.x()/scale;slide();return true;}
    @Override public boolean mouseReleased(MouseButtonEvent e){sliding=null;return true;}
    @Override public boolean mouseScrolled(double px,double py,double dx,double dy){float at=(float)px/scale;for(int i=0;i<3;i++)if(at>=x+24+i*388&&at<x+400+i*388)scroll[i]=Math.max(0,Math.min(maximum[i],scroll[i]-(float)dy*42));return true;}
    @Override public boolean keyPressed(KeyEvent e){if(binding){ComboAssist.instance.key.v=e.key()==256?-1:e.key();binding=false;Pulse.markDirty();return true;}return super.keyPressed(e);}
    private boolean hover(float a,float b,float w,float h){return mx>=a&&mx<a+w&&my>=b&&my<b+h;}
    private void clippedHit(float a,float b,float w,float h,float top,float bottom,Runnable action){float start=Math.max(b,top),end=Math.min(b+h,bottom);if(end>start)hits.add(new Hit(a,start,w,end-start,action));}
    private void button(String label,float a,float b,float w,float h,int color,Runnable action){boolean hot=hover(a,b,w,h);c.fill(a,b,w,h,hot?0xff49566c:0xff303c4d);c.outline(a,b,w,h,1,color);c.center(label,a+w/2,b+(h-12)/2,1.1f,TEXT,true);hits.add(new Hit(a,b,w,h,action));}
}
