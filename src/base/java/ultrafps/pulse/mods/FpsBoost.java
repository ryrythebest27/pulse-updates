/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.world.item.Items
 */
package ultrafps.pulse.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.Items;
import ultrafps.gui.ControlPanelScreen;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;

public final class FpsBoost
extends Module {
    private FpsBoost() {
        super("fpsboost", "Customize FPS Boost", "Opens the redstone FPS panel: presets from MAX to ULTRA, motion blur, render distance and every FPS setting.", Items.REDSTONE_TORCH, true, -1, Module.Cat.FPS);
    }

    public static void register() {
        Pulse.add(new FpsBoost());
    }

    @Override
    public boolean toggleable() {
        return false;
    }

    @Override
    public boolean usesKey() {
        return false;
    }

    @Override
    public void open(Minecraft minecraft) {
        minecraft.gui.setScreen((Screen)new ControlPanelScreen(minecraft.gui.screen()));
    }
}

