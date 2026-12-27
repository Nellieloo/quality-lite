package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.CutThrough;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    /** Cut Through: after the game has picked what is under the crosshair. */
    @Inject(method = "pick(F)V", at = @At("RETURN"))
    private void ql$cutThrough(float partialTick, CallbackInfo ci) {
        CutThrough.apply(Minecraft.getInstance());
    }
}
