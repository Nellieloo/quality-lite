package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.DynamicCrosshair;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void ql$dynamicCrosshair(GuiGraphics g, DeltaTracker tracker, CallbackInfo ci) {
        if (DynamicCrosshair.hidden(Minecraft.getInstance())) ci.cancel();
    }
}
