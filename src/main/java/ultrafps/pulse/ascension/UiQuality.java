package ultrafps.pulse.ascension;
import java.util.*;
import com.mojang.renderpearl.api.textures.GpuTextureView;
/** Only Pulse's proportional UI fonts use smoothing; Minecraft's pixel fonts stay native. */
public final class UiQuality {
    private static final Set<GpuTextureView> fonts=Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    public static void register(GpuTextureView view){fonts.add(view);}
    public static boolean smooth(GpuTextureView view){return fonts.contains(view);}
}
