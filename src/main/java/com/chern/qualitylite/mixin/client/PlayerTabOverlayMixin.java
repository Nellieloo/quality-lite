package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ping as a number in the player list (the idea of Better Ping Display). */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    /** The room every column keeps for the signal bars grows by the room the number needs. */
    @ModifyConstant(method = "render", constant = @Constant(intValue = 13), require = 0)
    private int ql$pingRoom(int vanilla) {
        if (!QLConfig.betterPing) return vanilla;
        return vanilla + Minecraft.getInstance().font.width("9999ms") + 2 - (QLConfig.pingBars ? 0 : 10);
    }

    @Inject(method = "renderPingIcon", at = @At("HEAD"), cancellable = true)
    private void ql$pingNumber(GuiGraphics g, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
        if (!QLConfig.betterPing) return;
        int ping = info.getLatency();
        String text = ping < 0 ? "?" : Math.min(ping, 9999) + "ms";
        int color = ping < 0 ? 0xAAAAAA : ping < 150 ? 0x55FF55 : ping < 300 ? 0xFFFF55 : 0xFF5555;
        var font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(0, 0, 100);
        g.drawString(font, text, x + width - font.width(text) - (QLConfig.pingBars ? 13 : 2), y, 0xFF000000 | color);
        g.pose().popPose();
        if (!QLConfig.pingBars) ci.cancel();
    }
}
