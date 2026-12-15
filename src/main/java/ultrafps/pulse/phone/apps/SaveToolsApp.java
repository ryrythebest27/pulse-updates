package ultrafps.pulse.phone.apps;

import java.awt.*;
import fr.zeffut.mcphone.client.ui.*;
import net.minecraft.client.Minecraft;

public final class SaveToolsApp extends GameApp {
    private PhoneGameState imported;
    private String message="Games save automatically every 10 seconds and after important actions.";
    public SaveToolsApp(){super("pulse_saves","Game Saves");}
    @Override public void onOpen(){imported=null;}
    @Override public void onClose(){imported=null;super.onClose();}
    private void copy(){
        if(!PhoneGameStore.save()){message=PhoneGameStore.status;return;}
        try{Minecraft.getInstance().keyboardHandler.setClipboard(PhoneSaveCode.encode(PhoneGameStore.get()));message="Save code copied. Paste it somewhere safe so you can restore it later.";}
        catch(Exception failed){message=failed.getMessage();}
    }
    private void preview(){try{imported=PhoneSaveCode.decode(Minecraft.getInstance().keyboardHandler.getClipboard());message="Check the preview before replacing your current game progress.";}catch(Exception bad){message=bad.getMessage();imported=null;}}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Game Saves",null,null);
        Ui.drawImage(g,PhoneAppIcons.icon("pulse_saves"),108,104,64,64);
        AppPaint.center(g,"Your next update keeps your progress",140,199,13,Ui.text());
        int y=227;for(String line:Ui.wrap(g,PhoneGameStore.status.isEmpty()?message:PhoneGameStore.status,Ui.font(400,12),238)){Ui.text(g,line,21,y,Ui.font(400,12),Ui.text2());y+=18;}
        if(imported==null){
            pill(g,c,"Force save & copy code",18,337,244,42,Ui.ACCENT,Color.WHITE,this::copy);
            pill(g,c,"Load code from clipboard",18,394,244,42,Ui.card2(),Ui.text(),this::preview);
        }else{
            AppPaint.card(g,16,306,248,125);AppPaint.text(g,"RESTORE PREVIEW",29,333,10,Ui.text2());
            AppPaint.text(g,AppPaint.number(imported.wallet.balance)+" EM · "+AppPaint.number(imported.fitness.totalSteps)+" steps",29,360,13,Ui.text());
            AppPaint.text(g,"2048 best: "+AppPaint.number(imported.tiles.bestScore),29,385,12,Ui.text());
            AppPaint.text(g,"Current progress is backed up before replacing it.",29,411,9,Ui.text2());
            pill(g,c,"Cancel",18,450,110,38,Ui.card2(),Ui.text(),()->imported=null);
            pill(g,c,"Restore",147,450,115,38,Ui.ACCENT,Color.WHITE,()->{if(PhoneGameStore.restore(imported)){imported=null;message="Progress restored and saved.";}else message=PhoneGameStore.status;});
        }
        AppPaint.center(g,"Codes contain game progress only.",140,543,10,Ui.text2());
        AppPaint.center(g,"Keep a copy outside Minecraft.",140,562,10,Ui.text2());
    }
}
