package ultrafps.pulse.combat;
import java.util.Locale;
import ultrafps.pulse.Setting;
/** Short explanations shared by module customizers and the combo controls. */
public final class SettingsHelp {
    private SettingsHelp(){}
    public static String text(Setting s){
        if(s instanceof Setting.Num n){
            String effect=switch(s.id){
                case "catchStrength"->"Higher: stronger braking as your 360 reaches the opponent. Lower: more freedom to turn past them.";
                case "catchWindow"->"Higher: start braking earlier in the turn. Lower: catch closer to the opponent.";
                case "tolerance"->"Higher: accept more of the body, so hits happen more easily. Lower: wait until your crosshair is closer to the middle.";
                case "spacingDistance"->"Higher: back away farther while your weapon recharges. Lower: stay closer. The minimum is 3 blocks from their hitbox.";
                case "lookAhead"->"Higher: retreat sooner when the gap is closing. Lower: react later. At 350 ms, an enemy approaching at 1.5 blocks/s adds about 0.53 blocks of buffer.";
                case "leadTime"->"Higher: aim farther ahead of their current movement. Lower: aim closer to where they are now. Too much can overshoot a direction change.";
                case "reaction"->"Higher: wait longer after lining up a target. Lower: attack sooner. The attack bar still has to be completely full.";
                case "first","second","third"->"Higher: choose a hotbar slot farther to the right. Lower: choose one farther left. Use different occupied slots.";
                default->numeric(n);
            };return s.desc+"\n\n"+effect;
        }
        if(s instanceof Setting.Choice c)return s.desc+"\n\nChoices: "+String.join(" / ",c.options)+".";
        if(s instanceof Setting.Bool&&s.desc.length()>80)return "On: "+s.desc+"\n\nOff: this behavior is disabled.";
        return null;
    }
    private static String numeric(Setting.Num n){
        String name=n.name.toLowerCase(Locale.ROOT),unit=n.unit.toLowerCase(Locale.ROOT);
        if(name.contains("opacity"))return "Higher: more opaque. Lower: more transparent.";
        if(name.contains("health"))return "Higher: activate while you still have more health. Lower: wait until your health drops farther.";
        if(name.contains("delay")||name.contains("interval")||name.contains("cooldown")||unit.contains("ms")||unit.contains("ticks"))return "Higher: wait longer. Lower: wait less.";
        if(name.contains("cone")||name.contains("fov")||name.contains("angle"))return "Higher: use a wider angle. Lower: use a narrower angle. "+(n.min<0?"Negative angles turn in the opposite direction.":"");
        if(name.contains("distance")||name.contains("range")||name.contains("radius")||unit.contains("blocks"))return "Higher: allow a larger distance. Lower: keep this closer to you.";
        if(name.contains("speed")||name.contains("rate")||unit.contains("/s"))return "Higher: move or update faster. Lower: move or update more slowly.";
        if(name.contains("size")||name.contains("scale")||name.contains("width")||name.contains("height"))return "Higher: make it larger. Lower: make it smaller.";
        if(name.contains("count")||name.contains("limit")||name.contains("batch")||name.contains("amount"))return "Higher: allow more at once. Lower: allow fewer.";
        return "Higher increases "+n.name.toLowerCase(Locale.ROOT)+"; lower decreases it. Range: "+n.min+" to "+n.max+n.unit+".";
    }
}
