package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.util.*;
import java.util.List;
import fr.zeffut.mcphone.client.net.Online;
import fr.zeffut.mcphone.client.ui.*;
import ultrafps.pulse.social.*;

/** Live relay scores, ordered by progression before magnitude; no invented offline board. */
public final class PulseLeaderboardApp extends GameApp {
    private static final String[] MATERIALS={"Dirt","Stone","Coal","Copper","Iron","Gold","Redstone","Diamond","Emerald"};
    private static final int[] COLORS={0xa17e64,0x94a4ac,0x607788,0xc8956e,0xc2cdd0,0xdbb46c,0xe88f95,0x8ccbd2,0x78bc99};
    private boolean flight,friends,dragging;
    private double offset,origin,total,viewport=303;
    private String notice="";
    private long noticeAt;
    private UUID selected;
    public PulseLeaderboardApp(){super("pulse_leaderboards","Leaderboards");}
    @Override public void onOpen(){selected=null;notice="";PulseSocial.requestBoards();}
    @Override public boolean back(){if(selected!=null){selected=null;return true;}return super.back();}
    private void refresh(){notice=PulseSocial.requestBoards()?"Refresh queued with the live relay.":PulseSocial.ready()?"Wait a moment, then refresh again.":PulseSocial.status();noticeAt=System.currentTimeMillis();}
    @Override public void onScroll(double delta){if(selected==null)offset=Math.clamp(offset-delta*36,0,Math.max(0,total-viewport));}
    @Override public boolean dragStart(double x,double y,boolean horizontal){if(selected!=null||y<221||y>523)return false;dragging=true;origin=offset;return true;}
    @Override public void drag(double dx,double dy){if(dragging)offset=Math.clamp(origin-dy,0,Math.max(0,total-viewport));}
    @Override public void dragEnd(double vx,double vy){dragging=false;}
    private boolean friend(UUID id){if(id.equals(PulseSocial.localId()))return true;for(var person:Online.get().friends)try{if(id.equals(UUID.fromString(person.uuid())))return true;}catch(RuntimeException ignored){}return false;}
    private List<RelayBoards.Industry> industry(){return PulseSocial.ready()?PulseSocial.boards().industry().stream().filter(row->!friends||friend(row.uuid())).filter(row->!PulseSocial.isBlocked(row.uuid())).sorted(Comparator.comparingInt(RelayBoards.Industry::tier).reversed().thenComparing(Comparator.comparingDouble(RelayBoards.Industry::log).reversed()).thenComparing(row->row.uuid().toString())).limit(200).toList():List.of();}
    private List<RelayBoards.Flight> flights(){return PulseSocial.ready()?PulseSocial.boards().flight().stream().filter(row->!friends||friend(row.uuid())).filter(row->!PulseSocial.isBlocked(row.uuid())).sorted(Comparator.comparingInt(RelayBoards.Flight::score).reversed().thenComparing(row->row.uuid().toString())).limit(200).toList():List.of();}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);if(selected!=null){detail(g,c);return;}
        header(g,c,"Leaderboards",null,null);pill(g,c,"Refresh",220,43,54,26,Ui.card2(),Ui.text2(),this::refresh);
        pill(g,c,"Emerald Ascension",12,84,157,32,flight?Ui.card2():AppPaint.GREEN,flight?Ui.text2():Color.WHITE,()->{flight=false;offset=0;});
        pill(g,c,"Elytra Flight",176,84,92,32,flight?AppPaint.BLUE:Ui.card2(),flight?Color.WHITE:Ui.text2(),()->{flight=true;offset=0;});
        pill(g,c,"All Pulse",12,126,123,27,!friends?Ui.mix(Ui.card(),flight?AppPaint.BLUE:AppPaint.GREEN,.2):Ui.card2(),!friends?Ui.text():Ui.text2(),()->{friends=false;offset=0;});
        pill(g,c,"Friends & you",142,126,126,27,friends?Ui.mix(Ui.card(),flight?AppPaint.BLUE:AppPaint.GREEN,.2):Ui.card2(),friends?Ui.text():Ui.text2(),()->{friends=true;offset=0;});
        AppPaint.center(g,flight?"Every pipe counts":"Better materials come first",140,180,17,Ui.text());
        AppPaint.center(g,flight?"Best pipe score · build your streak":"One emerald outranks any amount of dirt.",140,201,10,Ui.text2());
        List<RelayBoards.Industry> industry=industry();List<RelayBoards.Flight> flights=flights();int count=flight?flights.size():industry.size();
        double top=221,bottom=524;viewport=bottom-top;total=count*70;offset=Math.clamp(offset,0,Math.max(0,total-viewport));
        if(count==0)empty(g,c);else{
            Shape clip=g.getClip();g.clipRect(8,(int)top,264,(int)viewport);
            for(int i=0;i<count;i++){
                double y=top+i*70-offset;if(y+62<top||y>bottom)continue;
                UUID id=flight?flights.get(i).uuid():industry.get(i).uuid();String name=flight?flights.get(i).name():industry.get(i).name();
                Color color=flight?AppPaint.BLUE:tierColor(industry.get(i).tier());boolean mine=id.equals(PulseSocial.localId());
                Ui.fill(g,mine?Ui.mix(Ui.card(),color,.14):Ui.card(),12,y,256,62,13);Ui.fill(g,color,12,y,4,62,2);
                Ui.text(g,Integer.toString(i+1),29,y+25,Ui.font(700,13),i<3?new Color(0xd2a65c):Ui.text2(),Ui.Align.CENTER);
                PulseChatApp.avatar(g,name,id,44,y+13,34);Ui.text(g,Ui.ellipsize(g,name+(mine?" · you":""),Ui.font(700,12),170),87,y+24,Ui.font(700,12),Ui.text());
                String amount=flight?AppPaint.number(flights.get(i).score())+" pipes":tierName(industry.get(i).tier())+" · "+magnitude(industry.get(i).log());
                Ui.text(g,Ui.ellipsize(g,amount,Ui.font(500,10),170),87,y+44,Ui.font(500,10),color);
                if(y>=top&&y+62<=bottom)c.button(12,y,256,62,()->selected=id);
            }
            g.setClip(clip);if(total>viewport){double h=Math.max(20,viewport*viewport/total);Ui.fill(g,Ui.separator(),273,top+offset/(total-viewport)*(viewport-h),3,h,2);}
        }
        String footer=!notice.isEmpty()&&System.currentTimeMillis()-noticeAt<6500?notice:PulseSocial.ready()?"Client-reported scores · live relay":"Client-reported scores · "+PulseSocial.status();
        var lines=Ui.wrap(g,footer,Ui.font(400,9),246);for(int i=0;i<Math.min(3,lines.size());i++)Ui.text(g,lines.get(i),140,545+i*12,Ui.font(400,9),Ui.text2(),Ui.Align.CENTER);
    }
    private void empty(Graphics2D g,Ctx c){
        Ui.fill(g,Ui.alpha(flight?AppPaint.BLUE:AppPaint.GREEN,.12),108,260,64,60,18);Ui.text(g,"#",140,303,Ui.font(700,36),flight?AppPaint.BLUE:AppPaint.GREEN,Ui.Align.CENTER);
        AppPaint.center(g,!PulseSocial.ready()?"Waiting for live scores":friends?"No friend scores yet":"No scores published yet",140,353,17,Ui.text());
        String text=!PulseSocial.ready()?"A connected Pulse relay is required. Offline or example rankings are never substituted.":friends?"Accepted phone friends and your own score appear here after publication.":"Play, save your progress and reconnect to publish a score.";
        var lines=Ui.wrap(g,text,Ui.font(400,11),230);for(int i=0;i<lines.size();i++)Ui.text(g,lines.get(i),140,383+i*17,Ui.font(400,11),Ui.text2(),Ui.Align.CENTER);
        if(!PulseSocial.enabled())pill(g,c,"Open Pulse chat",29,462,222,34,Ui.card2(),Ui.text(),()->PhoneOS.get().open("pulse_chat"));
    }
    private void detail(Graphics2D g,Ctx c){
        header(g,c,"Score details","Back",()->selected=null);
        var row=industry().stream().filter(p->p.uuid().equals(selected)).findFirst().orElse(null);
        var bird=flights().stream().filter(p->p.uuid().equals(selected)).findFirst().orElse(null);
        if(!PulseSocial.ready()||flight&&bird==null||!flight&&row==null){AppPaint.center(g,"This score is no longer available",140,240,14,Ui.text2());pill(g,c,"Back to live rankings",24,294,232,35,Ui.card2(),Ui.text(),()->selected=null);return;}
        String name=flight?bird.name():row.name();Color color=flight?AppPaint.BLUE:tierColor(row.tier());PulseChatApp.avatar(g,name,selected,107,112,66);
        AppPaint.center(g,name,140,211,22,Ui.text());AppPaint.center(g,flight?"Elytra Flight":tierName(row.tier()),140,240,14,color);
        String amount=flight?AppPaint.number(bird.score())+" pipes":magnitude(row.log());Ui.text(g,amount,140,291,Ui.fit(g,amount,700,31,15,240),Ui.text(),Ui.Align.CENTER);
        String explanation=flight?"Your highest pipe score decides the ranking. Each pipe adds 0.5% to the base production bonus; 200 pipes gives a 2x multiplier.":"Rank compares the highest progression stage first, then the amount within that stage. Lower materials cannot overtake a higher stage by stockpiling.";
        var lines=Ui.wrap(g,explanation,Ui.font(400,12),232);for(int i=0;i<lines.size();i++)Ui.text(g,lines.get(i),24,345+i*18,Ui.font(400,12),Ui.text2());
        if(!flight&&row.tier()==9){var legacy=Ui.wrap(g,"Material mastery covers Emeralds in Grove progression or Netherite in legacy saves.",Ui.font(400,10),232);for(int i=0;i<legacy.size();i++)Ui.text(g,legacy.get(i),24,455+i*15,Ui.font(400,10),Ui.text2());}
        AppPaint.center(g,"Source: client-reported to the live relay",140,529,10,Ui.text2());pill(g,c,"Back to rankings",18,549,244,26,Ui.card2(),Ui.text(),()->selected=null);
    }
    static String tierName(int tier){if(tier>=40)return "World Tree";if(tier>=39)return "Ascension";if(tier>=29)return "Prestige";if(tier>=19)return "Rebirth Seals";if(tier>=10)return "Reset stage "+tier;if(tier==9)return "Material mastery";return tier>=0&&tier<MATERIALS.length?MATERIALS[tier]:"Unranked";}
    private static Color tierColor(int tier){return new Color(tier>=40?0x80bba6:tier>=39?0xb3a1dd:tier>=29?0xd4a9cb:tier>=19?0xdbb46c:tier>=9?0x78bc99:tier>=0&&tier<COLORS.length?COLORS[tier]:0x94a4ac);}
    static String magnitude(double log){
        if(!Double.isFinite(log))return "Unavailable";if(log<=-1e12)return "0";
        if(log>=0&&log<18){double amount=Math.pow(10,log);String[] suffix={"","K","M","B","T","Qa"};int group=Math.min(5,(int)Math.floor(log/3));String value=String.format(Locale.ROOT,group==0&&amount>=100?"%.0f":"%.2f",amount/Math.pow(1000,group));if(value.indexOf('.')>=0)value=value.replaceAll("0+$","").replaceAll("\\.$","");return value+suffix[group];}
        if(log<0&&log>=-3)return String.format(Locale.ROOT,"%.3g",Math.pow(10,log));
        double exponent=Math.floor(log);return String.format(Locale.ROOT,"%.2fe%.0f",Math.pow(10,log-exponent),exponent);
    }
}
