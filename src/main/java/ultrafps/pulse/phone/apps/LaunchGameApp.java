package ultrafps.pulse.phone.apps;

import java.awt.*;
import fr.zeffut.mcphone.client.ui.*;
import fr.zeffut.mcphone.client.PhoneState;

/** Opens an existing Pulse game using its complete native Minecraft interface. */
public final class LaunchGameApp extends GameApp {
    private final String description;
    private final Runnable launch;
    public LaunchGameApp(String id,String title,String description,Runnable launch){super(id,title);this.description=description;this.launch=launch;}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,label(),null,null);Ui.drawImage(g,PhoneAppIcons.icon(id),88,140,104,104);
        AppPaint.center(g,label(),140,287,24,Ui.text());int y=324;for(String line:Ui.wrap(g,description,Ui.font(400,13),226)){Ui.text(g,line,140,y,Ui.font(400,13),Ui.text2(),Ui.Align.CENTER);y+=21;}
        pill(g,c,"Open full screen",24,440,232,42,Ui.ACCENT,Color.WHITE,()->{PhoneGameStore.save();PhoneState.setOpen(false);launch.run();});
        AppPaint.center(g,"Your existing progress and settings are kept.",140,534,10,Ui.text2());
    }
}
