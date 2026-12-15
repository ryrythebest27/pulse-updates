/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.item.PrimedTnt
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.phys.AABB
 */
package ultrafps.pulse.mods;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.AABB;
import ultrafps.pulse.HudModule;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;

public final class WorldLabels {
    private WorldLabels() {
    }

    public static void register() {
        Pulse.add(new TntTimer());
        Pulse.add(new DamageIndicators());
        Pulse.add(new BedwarsTimers());
    }

    static final class TntTimer
    extends Module
    implements Pulse.Overlay {
        final Setting.Num radius = this.num("radius", "Range", "Only TNT this close.", 32.0, 8.0, 64.0, 4.0, " blocks");

        TntTimer() {
            super("tnttimer", "TNT Timer", "Shows how long until lit TNT explodes, right above it.", Items.TNT, false, -1, Module.Cat.HUD, Module.Cat.PVP);
        }

        @Override
        public void overlay(Draw draw, Minecraft minecraft, float f, float f2) {
            if (minecraft.level == null || minecraft.player == null || minecraft.gui.hud.isHidden()) {
                return;
            }
            float[] fArray = new float[3];
            double d = this.radius.v;
            AABB aABB = minecraft.player.getBoundingBox().inflate(d);
            for (PrimedTnt primedTnt2 : minecraft.level.getEntitiesOfClass(PrimedTnt.class, aABB, primedTnt -> true)) {
                if (!Projector.project(primedTnt2.getX(), primedTnt2.getY() + 1.3, primedTnt2.getZ(), fArray)) continue;
                float f3 = (float)primedTnt2.getFuse() / 20.0f;
                String string = String.format(Locale.ROOT, "%.1fs", Float.valueOf(f3));
                int n = f3 > 2.5f ? -7536786 : (f3 > 1.0f ? -11654 : -46534);
                float f4 = Math.max(0.6f, Math.min(1.6f, 8.0f / Math.max(1.0f, fArray[2])));
                draw.origin(fArray[0], fArray[1], f4);
                int n2 = draw.width(string);
                draw.fill((float)(-n2) / 2.0f - 3.0f, -2.0f, (float)n2 / 2.0f + 3.0f, 10.0f, -1879048192);
                draw.text(string, (float)(-n2) / 2.0f, 0.0f, n, false);
                draw.origin(0.0f, 0.0f, 1.0f);
            }
        }
    }

    static final class DamageIndicators
    extends Module
    implements Pulse.Overlay {
        final Setting.Bool healing;
        final Setting.Bool players;
        final Setting.Color damageColor;
        private final Map<Integer, Float> lastHealth = new HashMap<Integer, Float>();
        private final List<Pop> pops = new ArrayList<Pop>();

        DamageIndicators() {
            super("damageindicators", "Damage Indicators", "Floating numbers show how much damage players and mobs take.", Items.IRON_SWORD, false, -1, Module.Cat.PVP);
            this.damageColor = this.color("color", "Damage colour", "Colour of damage numbers.", -42436);
            this.healing = this.bool("healing", "Show healing", "Green numbers when something heals.", false);
            this.players = this.bool("onlyPlayers", "Players only", "Only show numbers for players.", false);
        }

        @Override
        public void tick(Minecraft minecraft) {
            if (minecraft.level == null || minecraft.player == null) {
                this.lastHealth.clear();
                return;
            }
            AABB aABB = minecraft.player.getBoundingBox().inflate(24.0);
            HashMap<Integer, Float> hashMap = new HashMap<Integer, Float>();
            for (LivingEntity livingEntity2 : minecraft.level.getEntitiesOfClass(LivingEntity.class, aABB, livingEntity -> livingEntity != minecraft.player && livingEntity.isAlive())) {
                float f;
                if (this.players.v && !(livingEntity2 instanceof Player)) continue;
                float f2 = livingEntity2.getHealth();
                Float f3 = this.lastHealth.get(livingEntity2.getId());
                if (f3 != null && Math.abs(f2 - f3.floatValue()) > 0.05f && ((f = f2 - f3.floatValue()) < 0.0f || this.healing.v)) {
                    double d = (Math.random() - 0.5) * 0.6;
                    double d2 = (Math.random() - 0.5) * 0.6;
                    String string = (f < 0.0f ? "-" : "+") + (Math.abs(f) >= 10.0f ? Integer.toString(Math.round(Math.abs(f))) : String.format(Locale.ROOT, "%.1f", Float.valueOf(Math.abs(f))));
                    this.pops.add(new Pop(livingEntity2.getX() + d, livingEntity2.getY() + (double)livingEntity2.getBbHeight() + 0.2, livingEntity2.getZ() + d2, string, f < 0.0f ? this.damageColor.get() : -10682518, System.currentTimeMillis()));
                }
                hashMap.put(livingEntity2.getId(), Float.valueOf(f2));
            }
            this.lastHealth.clear();
            this.lastHealth.putAll(hashMap);
            if (this.pops.size() > 40) {
                this.pops.subList(0, this.pops.size() - 40).clear();
            }
        }

        @Override
        public void overlay(Draw draw, Minecraft minecraft, float f, float f2) {
            if (minecraft.gui.hud.isHidden()) {
                return;
            }
            long l = System.currentTimeMillis();
            float[] fArray = new float[3];
            Iterator<Pop> iterator = this.pops.iterator();
            while (iterator.hasNext()) {
                Pop pop = iterator.next();
                float f3 = (float)(l - pop.at) / 1000.0f;
                if (f3 > 1.2f) {
                    iterator.remove();
                    continue;
                }
                if (!Projector.project(pop.x, pop.y + (double)f3 * 0.7, pop.z, fArray)) continue;
                float f4 = f3 < 0.8f ? 1.0f : 1.0f - (f3 - 0.8f) / 0.4f;
                float f5 = Math.max(0.7f, Math.min(1.8f, 10.0f / Math.max(1.0f, fArray[2]))) * (f3 < 0.1f ? 0.6f + f3 * 4.0f : 1.0f);
                draw.origin(fArray[0], fArray[1], f5);
                draw.textCentered(pop.text, 0.0f, 0.0f, Colors.alpha(pop.color, f4), true);
                draw.origin(0.0f, 0.0f, 1.0f);
            }
        }

        record Pop(double x, double y, double z, String text, int color, long at) {
        }
    }

    static final class BedwarsTimers
    extends HudModule {
        private static final Pattern SPAWNS = Pattern.compile("(\\d+)\\s*second");
        private int diamond = -1;
        private int emerald = -1;
        private int scan;

        BedwarsTimers() {
            super("bedwarstimers", "Bedwars Timers", "Countdown to the next diamond and emerald, read from the generator holograms.", Items.DIAMOND, false, 0.0f, 0.88f, Module.Cat.PVP);
        }

        @Override
        public void tick(Minecraft minecraft) {
            if (minecraft.level == null || minecraft.player == null || ++this.scan % 10 != 0) {
                return;
            }
            int n = -1;
            int n2 = -1;
            AABB aABB = minecraft.player.getBoundingBox().inflate(96.0);
            List<Entity> list = minecraft.level.getEntitiesOfClass(Entity.class, aABB, entity -> entity.hasCustomName());
            for (Entity entity2 : list) {
                String string = entity2.getCustomName().getString();
                Matcher matcher = SPAWNS.matcher(string);
                if (!string.toLowerCase(Locale.ROOT).contains("spawn") || !matcher.find()) continue;
                int n3 = Integer.parseInt(matcher.group(1));
                String string2 = null;
                for (Entity entity3 : list) {
                    if (entity3 == entity2 || Math.abs(entity3.getX() - entity2.getX()) > 1.5 || Math.abs(entity3.getZ() - entity2.getZ()) > 1.5 || Math.abs(entity3.getY() - entity2.getY()) > 2.5) continue;
                    String string3 = entity3.getCustomName().getString().toLowerCase(Locale.ROOT);
                    if (string3.contains("diamond")) {
                        string2 = "d";
                        continue;
                    }
                    if (!string3.contains("emerald")) continue;
                    string2 = "e";
                }
                if ("d".equals(string2)) {
                    n = n < 0 ? n3 : Math.min(n, n3);
                    continue;
                }
                if (!"e".equals(string2)) continue;
                n2 = n2 < 0 ? n3 : Math.min(n2, n3);
            }
            this.diamond = n;
            this.emerald = n2;
        }

        @Override
        public boolean shouldShow(Minecraft minecraft, boolean bl) {
            return this.diamond >= 0 || this.emerald >= 0;
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.w = 70.0f;
            this.h = 36.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            int n = bl && this.diamond < 0 ? 23 : this.diamond;
            int n2 = bl && this.emerald < 0 ? 48 : this.emerald;
            draw.fill(0.0f, 0.0f, this.w, this.h, 0x6F000000);
            draw.fill(0.0f, this.h - 1.0f, this.w, this.h, Colors.alpha(-1890790, 0.85f));
            draw.item(new ItemStack((ItemLike)Items.DIAMOND), 2.0f, 1.0f);
            draw.text((String)(n >= 0 ? n + "s" : "--"), 22.0f, 5.0f, -8394241, true);
            draw.item(new ItemStack((ItemLike)Items.EMERALD), 2.0f, 18.0f);
            draw.text((String)(n2 >= 0 ? n2 + "s" : "--"), 22.0f, 22.0f, -9699446, true);
        }
    }
}

