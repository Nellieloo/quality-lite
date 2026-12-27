package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.MenuFx;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The item list, search and buttons of EMI are drawn by its own screen manager. While the window of a container slides up they
 * are moved back, so that they stay where they are (unless the option "overlays" lets them slide too). Without EMI nothing happens.
 */
@Pseudo
@Mixin(targets = "dev.emi.emi.screen.EmiScreenManager", remap = false)
public abstract class EmiScreenManagerMixin {
    @Inject(method = "drawBackground", at = @At("HEAD"), require = 0, remap = false)
    private static void ql$backgroundIn(@Coerce Object context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MenuFx.emiBegin(context);
    }

    @Inject(method = "drawBackground", at = @At("RETURN"), require = 0, remap = false)
    private static void ql$backgroundOut(@Coerce Object context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MenuFx.emiEnd(context);
    }

    @Inject(method = "render", at = @At("HEAD"), require = 0, remap = false)
    private static void ql$renderIn(@Coerce Object context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MenuFx.emiBegin(context);
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0, remap = false)
    private static void ql$renderOut(@Coerce Object context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MenuFx.emiEnd(context);
    }

    @Inject(method = "drawForeground", at = @At("HEAD"), require = 0, remap = false)
    private static void ql$foregroundIn(@Coerce Object context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MenuFx.emiBegin(context);
    }

    @Inject(method = "drawForeground", at = @At("RETURN"), require = 0, remap = false)
    private static void ql$foregroundOut(@Coerce Object context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MenuFx.emiEnd(context);
    }
}
