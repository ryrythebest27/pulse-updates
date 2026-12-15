/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.numbers.NumberFormat
 *  net.minecraft.network.chat.numbers.StyledFormat
 *  net.minecraft.util.FormattedCharSequence
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.scores.Objective
 *  net.minecraft.world.scores.PlayerScoreEntry
 *  net.minecraft.world.scores.PlayerTeam
 *  net.minecraft.world.scores.Scoreboard
 *  net.minecraft.world.scores.Team
 */
package ultrafps.pulse.mods;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import ultrafps.pulse.HudModule;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.TextHud;
import ultrafps.pulse.Track;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;

public final class CombatHuds {
    public static ScoreboardHud scoreboard;
    public static BossBarHud bossBar;

    private CombatHuds() {
    }

    public static void register() {
        Pulse.add(new Combo());
        Pulse.add(new Reach());
        Pulse.add(new TargetHud());
        scoreboard = Pulse.add(new ScoreboardHud());
        bossBar = Pulse.add(new BossBarHud());
    }

    static final class Combo
    extends TextHud {
        final Setting.Bool hideZero = this.bool("hideZero", "Hide at 0", "Only show while you have a combo going.", true);

        Combo() {
            super("combo", "Combo Counter", "Hits in a row on players/mobs without getting hit back.", Items.BLAZE_ROD, false, 0.0f, 0.72f, Module.Cat.HUD, Module.Cat.PVP);
        }

        @Override
        public boolean shouldShow(Minecraft minecraft, boolean bl) {
            return !this.hideZero.v || Track.combo() > 0;
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            int n = Track.combo();
            return (bl && n == 0 ? 3 : n) + " Combo";
        }

        @Override
        protected int color(Minecraft minecraft) {
            int n = Track.combo();
            return n >= 5 ? -42436 : (n >= 3 ? -11654 : this.textColor.get());
        }
    }

    static final class Reach
    extends TextHud {
        Reach() {
            super("reach", "Reach Display", "How far away your last hit landed, in blocks.", Items.SPECTRAL_ARROW, false, 0.0f, 0.78f, Module.Cat.HUD, Module.Cat.PVP);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            double d = Track.reach();
            if (d < 0.0) {
                return bl ? "2.87 blocks" : "-- blocks";
            }
            return String.format(Locale.ROOT, "%.2f blocks", d);
        }
    }

    static final class TargetHud
    extends HudModule {
        final Setting.Bool armor;
        final Setting.Bool onlyPlayers;
        final Setting.Bool aimTarget = this.bool("aim", "Show who I'm aiming at", "Also show the player under your crosshair, not just who you hit.", true);
        final Setting.Num seconds;
        private LivingEntity target;
        private long lastSeen;

        TargetHud() {
            super("targethud", "Target HUD", "Shows the player you're fighting: their health, absorption hearts, armour and held item with durability.", Items.PLAYER_HEAD, false, 0.62f, 0.62f, Module.Cat.PVP, Module.Cat.HUD);
            this.onlyPlayers = this.bool("onlyPlayers", "Players only", "Ignore mobs.", true);
            this.armor = this.bool("armor", "Armour row", "Show their armour and held item with durability.", true);
            this.seconds = this.num("seconds", "Keep showing for", "How long it stays after your last hit.", 5.0, 1.0, 15.0, 1.0, "s");
        }

        @Override
        public void tick(Minecraft minecraft) {
            Entity entity;
            int n;
            Entity entity2;
            if (minecraft.level == null || minecraft.player == null) {
                this.target = null;
                return;
            }
            LivingEntity livingEntity = null;
            if (this.aimTarget.v && (entity2 = minecraft.crosshairPickEntity) instanceof LivingEntity) {
                LivingEntity livingEntity2;
                livingEntity = livingEntity2 = (LivingEntity)entity2;
            }
            if (livingEntity == null && (n = Track.lastTarget(Math.round(this.seconds.v * 1000.0))) >= 0 && (entity = minecraft.level.getEntity(n)) instanceof LivingEntity) {
                entity2 = (LivingEntity)entity;
                livingEntity = (LivingEntity)entity2;
            }
            if (livingEntity != null && this.onlyPlayers.v && !(livingEntity instanceof Player)) {
                livingEntity = null;
            }
            long l = System.currentTimeMillis();
            if (livingEntity != null && livingEntity.isAlive()) {
                this.target = livingEntity;
                this.lastSeen = l;
            } else if (this.target != null && ((double)(l - this.lastSeen) > this.seconds.v * 1000.0 || !this.target.isAlive() || this.target.isRemoved())) {
                this.target = null;
            }
        }

        @Override
        public boolean shouldShow(Minecraft minecraft, boolean bl) {
            return this.target != null;
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.w = 150.0f;
            this.h = this.armor.v ? 63.0f : 32.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            LivingEntity livingEntity = this.target;
            String string = livingEntity == null ? "Steve" : livingEntity.getName().getString();
            float f = livingEntity == null ? 14.5f : livingEntity.getHealth();
            float f2 = livingEntity == null ? 20.0f : livingEntity.getMaxHealth();
            float f3 = livingEntity == null ? 4.0f : livingEntity.getAbsorptionAmount();
            double d = livingEntity == null || minecraft.player == null ? 3.2 : Math.sqrt(livingEntity.distanceToSqr((Entity)minecraft.player));
            draw.fill(0.0f, 0.0f, this.w, this.h, -1341124590);
            draw.fill(0.0f, this.h - 1.0f, this.w, this.h, Colors.alpha(-1890790, 0.9f));
            draw.text(string, 4.0f, 4.0f, -1, true);
            draw.textRight(String.format(Locale.ROOT, "%.1fm", d), this.w - 4.0f, 4.0f, -6381144, true);
            float f4 = 4.0f;
            float f5 = 15.0f;
            float f6 = this.w - 8.0f;
            float f7 = 6.0f;
            float f8 = Math.max(f2, f + f3);
            draw.fill(f4, f5, f4 + f6, f5 + f7, -14021622);
            float f9 = f6 * Math.max(0.0f, f) / f8;
            float f10 = f6 * Math.max(0.0f, f3) / f8;
            int n = f / f2 > 0.5f ? -10682518 : (f / f2 > 0.25f ? -11654 : -46534);
            draw.grad(f4, f5, f4 + f9, f5 + f7, n, Colors.mix(n, -16777216, 0.35f));
            if (f10 > 0.0f) {
                draw.grad(f4 + f9, f5, f4 + f9 + f10, f5 + f7, -8090, -3563488);
            }
            String string2 = String.format(Locale.ROOT, "%.1f \u2764", Float.valueOf(f)) + (f3 > 0.0f ? String.format(Locale.ROOT, "  +%.0f", Float.valueOf(f3)) : "");
            draw.text(string2, 4.0f, 23.0f, n, true);
            if (!this.armor.v) {
                return;
            }
            EquipmentSlot[] equipmentSlotArray = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
            Item[] itemArray = new Item[]{Items.DIAMOND_HELMET, Items.IRON_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.IRON_BOOTS, Items.DIAMOND_SWORD};
            for (int i = 0; i < 5; ++i) {
                ItemStack itemStack = livingEntity == null ? new ItemStack((ItemLike)itemArray[i]) : livingEntity.getItemBySlot(equipmentSlotArray[i]);
                float f11 = 4 + i * 29;
                draw.fill(f11, 33.0f, f11 + 26.0f, 60.0f, 0x40000000);
                if (itemStack.isEmpty()) continue;
                draw.item(itemStack, f11 + 5.0f, 34.0f);
                if (!itemStack.isDamageableItem()) continue;
                int n2 = itemStack.getMaxDamage() - itemStack.getDamageValue();
                int n3 = n2 * 100 / Math.max(1, itemStack.getMaxDamage());
                int n4 = n3 > 50 ? -7536786 : (n3 > 20 ? -11654 : -42422);
                draw.textCentered(n3 + "%", f11 + 13.0f, 51.0f, n4, true);
            }
        }
    }

    public static final class ScoreboardHud
    extends HudModule {
        private static final Comparator<PlayerScoreEntry> ORDER = Comparator.comparingInt(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);
        final Setting.Bool numbers;
        final Setting.Bool shadow;
        final Setting.Bool edge;
        final Setting.Color bg;
        final Setting.Color titleBg;
        private Objective objective;
        private long capturedAt;
        private FormattedCharSequence title;
        private final List<FormattedCharSequence> names = new ArrayList<FormattedCharSequence>();
        private final List<String> scores = new ArrayList<String>();
        private float nameW;
        private float scoreW;

        ScoreboardHud() {
            super("scoreboard", "Custom Scoreboard", "Move, resize and restyle the sidebar scoreboard; hide the red numbers.", Items.OAK_SIGN, false, 1.0f, 0.5f, Module.Cat.HUD, Module.Cat.PVP);
            this.numbers = this.bool("numbers", "Show numbers", "The red score numbers on the right.", false);
            this.shadow = this.bool("shadow", "Text shadow", "Shadow under the text.", true);
            this.edge = this.bool("edge", "Redstone edge", "A redstone line under the title.", true);
            this.bg = this.color("bg", "Background", "Body colour.", 0x50000000);
            this.titleBg = this.color("titleBg", "Title background", "Title bar colour.", 0x66000000);
        }

        public boolean capture(Objective objective) {
            if (!this.active()) {
                return false;
            }
            this.objective = objective;
            this.capturedAt = System.currentTimeMillis();
            return true;
        }

        @Override
        public boolean shouldShow(Minecraft minecraft, boolean bl) {
            return this.objective != null && System.currentTimeMillis() - this.capturedAt < 250L;
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            Objective objective;
            this.names.clear();
            this.scores.clear();
            this.nameW = 0.0f;
            this.scoreW = 0.0f;
            Objective objective2 = objective = this.shouldShow(minecraft, false) ? this.objective : null;
            if (objective == null) {
                this.title = Component.literal((String)"PULSE").getVisualOrderText();
                for (int i = 0; i < 4; ++i) {
                    this.names.add(Component.literal((String)(new String[]{"Kills: 7", "Wins: 3", "", "pulse.client"})[i]).getVisualOrderText());
                    this.scores.add(Integer.toString(4 - i));
                }
            } else {
                Scoreboard scoreboard = objective.getScoreboard();
                NumberFormat object = objective.numberFormatOrDefault((NumberFormat)StyledFormat.SIDEBAR_DEFAULT);
                this.title = objective.getDisplayName().getVisualOrderText();
                scoreboard.listPlayerScores(objective).stream().filter(playerScoreEntry -> !playerScoreEntry.isHidden()).sorted(ORDER).limit(15L).forEach(playerScoreEntry -> {
                    PlayerTeam playerTeam = scoreboard.getPlayersTeam(playerScoreEntry.owner());
                    this.names.add(PlayerTeam.formatNameForTeam((Team)playerTeam, (Component)playerScoreEntry.ownerName()).getVisualOrderText());
                    this.scores.add(playerScoreEntry.formatValue(object).getString());
                });
            }
            for (FormattedCharSequence formattedCharSequence : this.names) {
                this.nameW = Math.max(this.nameW, (float)draw.font.width(formattedCharSequence));
            }
            if (this.numbers.v) {
                for (String string : this.scores) {
                    this.scoreW = Math.max(this.scoreW, (float)(draw.width(string) + 6));
                }
            }
            this.w = Math.max((float)draw.font.width(this.title), this.nameW + this.scoreW) + 6.0f;
            this.h = 10 + this.names.size() * 9 + 2;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            draw.fill(0.0f, 0.0f, this.w, 10.0f, this.titleBg.get());
            if (this.edge.v) {
                draw.fill(0.0f, 10.0f, this.w, 11.0f, Colors.alpha(-1890790, 0.8f));
            }
            draw.fill(0.0f, 11.0f, this.w, this.h, this.bg.get());
            draw.text(this.title, (this.w - (float)draw.font.width(this.title)) / 2.0f, 1.0f, -1, this.shadow.v);
            for (int i = 0; i < this.names.size(); ++i) {
                float f = 12 + i * 9;
                draw.text(this.names.get(i), 3.0f, f, -1, this.shadow.v);
                if (!this.numbers.v) continue;
                draw.textRight(this.scores.get(i), this.w - 3.0f, f, -43691, this.shadow.v);
            }
        }
    }

    public static final class BossBarHud
    extends HudModule {
        public final Setting.Bool hide = this.bool("hide", "Hide boss bars", "Don't show boss bars at all.", false);

        BossBarHud() {
            super("bossbar", "Boss Bar", "Move, resize or hide boss health bars.", Items.DRAGON_HEAD, false, 0.5f, 0.0f, Module.Cat.HUD);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.w = 182.0f;
            this.h = 19.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            if (!bl) {
                return;
            }
            draw.textCentered("Ender Dragon", 91.0f, 0.0f, -1, true);
            draw.fill(0.0f, 9.0f, 182.0f, 14.0f, -12973510);
            draw.fill(0.0f, 9.0f, 120.0f, 14.0f, -2080544);
        }
    }
}

