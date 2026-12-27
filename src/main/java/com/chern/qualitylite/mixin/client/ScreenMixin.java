package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.MenuFx;
import com.chern.qualitylite.client.ScreenBlur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("TAIL"))
    private void ql$menuFx(Minecraft mc, int width, int height, CallbackInfo ci) {
        MenuFx.onInit((Screen) (Object) this);
    }

    /** The blur of the newer versions behind screens drawn over a world. */
    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"))
    private void ql$blur(GuiGraphics g, CallbackInfo ci) {
        ScreenBlur.apply();
    }
}
