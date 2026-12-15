package ultrafps.pulse.combat.mixin;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.Schematics;
import ultrafps.pulse.combat.schematic.SchematicParser;

@Mixin(MouseHandler.class)
public abstract class SchematicDropMixin {
    @Inject(method="onDrop",at=@At("HEAD"),cancellable=true)
    private void pulse$dropSchematics(long window,List<String> rawPaths,CallbackInfo ci){
        var mc=Minecraft.getInstance();var module=Schematics.instance;
        if(module==null||window!=mc.getWindow().handle()||rawPaths.isEmpty())return;
        var files=new ArrayList<Path>();
        try{for(String raw:rawPaths){Path file=Path.of(raw);if(!SchematicParser.accepts(file))return;files.add(file);}}
        catch(InvalidPathException|NullPointerException e){return;}
        // Non-schematic and mixed drops keep Minecraft's existing resource-pack handling.
        mc.getFramerateLimitTracker().onInputReceived();module.importFiles(files);ci.cancel();
    }
}
