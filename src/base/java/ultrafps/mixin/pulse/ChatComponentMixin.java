/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.components.ChatComponent
 *  net.minecraft.network.chat.Component
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Constant
 *  org.spongepowered.asm.mixin.injection.ModifyConstant
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 */
package ultrafps.mixin.pulse;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ultrafps.pulse.mods.PvpMods;
import ultrafps.pulse.mods.SurvivalMods;

@Mixin(value={ChatComponent.class})
public abstract class ChatComponentMixin {
    @ModifyConstant(method={"addMessageToDisplayQueue", "addMessageToQueue"}, constant={@Constant(intValue=100)})
    private int pulse$history(int n) {
        return SurvivalMods.chatHistory(n);
    }

    @ModifyVariable(method={"addMessage"}, at={@At(value="HEAD")}, argsOnly=true, ordinal=0)
    private Component pulse$message(Component component) {
        try {
            PvpMods.onChatLine(component);
            return SurvivalMods.stampChat(component);
        }
        catch (Throwable throwable) {
            return component;
        }
    }
}

