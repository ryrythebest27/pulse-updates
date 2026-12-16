package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.*;
import java.util.List;
import fr.zeffut.mcphone.client.ui.*;
import fr.zeffut.mcphone.client.ui.TextField;

public final class GameCenterApp extends App {
    public record Entry(String id,String name,String detail,String category,int color){}
    public static final List<Entry> GAMES=List.of(
        new Entry("pulse_grower","Emerald Grower","A little EM every day","EM",0x2f9976),
        new Entry("pulse_leaderboards","Leaderboards","Progress and pipe records","Records",0x4d889a),
        new Entry("pulse_connect4","Connect Four","Bots or pass the phone","Strategy",0x466dc1),
        new Entry("pulse_mines","Minesweeper","Find the safe path","Puzzles",0x69768a),
        new Entry("pulse_uno","UNO","Bot tables and wild cards","Strategy",0xcc615e),
        new Entry("pulse_party","UNO Party","Invite contacts, add bots","Strategy",0xc46a83),
        new Entry("pulse_rhythm","Redstone Rush","Find the beat","Music",0xad507c),
        new Entry("pulse_2048","2048","One more merge","Puzzles",0xd49a52),
        new Entry("pulse_wordle","Wordle","A fresh word each day","Puzzles",0x648b71),
        new Entry("pulse_blocks","Block Blast","Make room for one more","Puzzles",0x4c9eaf),
        new Entry("pulse_beddefense","Bed Defense","Build, defend, survive","Strategy",0x5b7d9b),
        new Entry("pulse_dungeon","Dungeon of Doom","Choose your next card","Strategy",0x7b6098),
        new Entry("pulse_blockymon","Blockymon","Build your creature team","Adventure",0x617bb9),
        new Entry("pulse_autopets","Block Auto Pets","Small pets, big combos","Strategy",0x899b56),
        new Entry("pulse_geoguessr","World Guessr","Where in this world?","Adventure",0x4f998d),
        new Entry("pulse_krillion","Krillion","The real daily dive","Online",0x3e849b),
        new Entry("pulse_chess","Chess","Bots, friends, game review","Strategy",0x7d9365),
        new Entry("pulse_flight","Elytra Flight","One more firework","Arcade",0x638eb6),
        new Entry("pulse_ascension","Emerald Ascension","Your upgrade adventure","Strategy",0x458b67)
    );
    private String filter="All";
    private final TextField search=new TextField(false);
    public GameCenterApp(){super("pulse_games","Game Center");search.maxLength=48;search.placeholder="Search games";search.onChange=()->scroll.reset();}
    private boolean matches(Entry entry){
        String query=search.text.toLowerCase(Locale.ROOT).strip().replace(" ","");
        String aliases=switch(entry.id){case "pulse_flight"->"flappy bird elytra";case "pulse_grower"->"clicker incremental idle garden";case "pulse_beddefense"->"tower defense";case "pulse_autopets"->"super auto pets";default->"";};
        return query.isEmpty()||(entry.name+" "+entry.detail+" "+entry.category+" "+entry.id+" "+aliases).toLowerCase(Locale.ROOT).replace(" ","").contains(query);
    }
    @Override public boolean charTyped(char value){if(Character.isISOControl(value))return false;search.focus();return search.charTyped(value);}
    @Override public boolean keyPressed(int key,int mods){
        if((mods&2)!=0&&(key==65||key==70)){search.set("");search.focus();scroll.reset();return true;}
        if(key==256&&search.focused()){if(!search.text.isEmpty())search.set("");else PhoneOS.get().focus=null;scroll.reset();return true;}
        return false;
    }
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Game Center",null,null);
        AppPaint.text(g,"FIND YOUR NEXT FAVORITE",16,108,9,Ui.text2());
        Ui.text(g,AppPaint.number(PhoneGameStore.get().wallet.balance)+" EM",265,108,Ui.font(600,11),AppPaint.GREEN,Ui.Align.RIGHT);
        c.button(190,88,78,28,()->PhoneOS.get().open("pulse_wallet"));
        Ui.fill(g,Ui.card2(),12,121,256,34,12);Ui.glyph(g,"search",Ui.text2(),23,130,15);
        search.draw(g,c,47,129,183,23,Ui.font(400,13),Ui.text());
        if(!search.text.isEmpty()){Ui.glyph(g,"close",Ui.text2(),242,130,15);c.button(232,121,36,34,()->{search.set("");search.focus();scroll.reset();});}
        String[] tabs={"All","Puzzles","EM","Strategy"};
        for(int i=0;i<tabs.length;i++){String tab=tabs[i];AppPaint.button(g,c,tab,12+i*66,166,60,29,filter.equals(tab)?Ui.ACCENT:Ui.card2(),filter.equals(tab)?Color.WHITE:Ui.text2(),()->{filter=tab;scroll.reset();});}
        Shape clip=g.getClip();AffineTransform transform=g.getTransform();g.clipRect(0,204,280,340);g.translate(0,-scroll.offset());int shown=0;
        PhoneOS os=PhoneOS.get();
        for(Entry entry:GAMES){
            if(os.app(entry.id)==null)continue;
            if(!filter.equals("All")&&!entry.category.equals(filter))continue;
            if(!matches(entry))continue;
            int col=shown%2,row=shown/2;double x=12+col*133,y=208+row*130;shown++;
            Color base=new Color(entry.color);Ui.fill(g,Ui.card(),x,y,123,120,17);
            Ui.fill(g,base,x+10,y+10,40,40,12);Ui.drawImage(g,Ui.icon(entry.id),x+10,y+10,40,40);
            Ui.text(g,entry.category,x+112,y+29,Ui.font(500,8),Ui.text2(),Ui.Align.RIGHT);
            Font title=Ui.fit(g,entry.name,700,14,10,106);Ui.text(g,entry.name,x+9,y+72,title,Ui.text());
            List<String> lines=Ui.wrap(g,entry.detail,Ui.font(400,10),103);for(int i=0;i<Math.min(2,lines.size());i++)Ui.text(g,lines.get(i),x+9,y+91+i*13,Ui.font(400,10),Ui.text2());
            c.button(x,y,123,120,()->os.open(entry.id));
        }
        g.setTransform(transform);g.setClip(clip);scroll.setMax(((shown+1)/2)*130,340);
        if(shown==0){AppPaint.center(g,"No games found",140,300,18,Ui.text());AppPaint.center(g,"Try another title or category.",140,326,11,Ui.text2());}
        AppPaint.center(g,PhoneGameStore.blocked?PhoneGameStore.status:"Autosaved · tap here for save codes",140,563,9,Ui.text2());
        c.button(10,548,260,30,()->os.open("pulse_saves"));
    }
}
