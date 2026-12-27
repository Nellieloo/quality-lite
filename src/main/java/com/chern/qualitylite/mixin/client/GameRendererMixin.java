package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.client.CutThrough;
import com.chern.qualitylite.client.MenuFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    /** The blur of the game fades in with the screen instead of appearing at once. */
    @ModifyArg(method = "processBlurEffect", index = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;setUniform(Ljava/lang/String;F)V"))
    private float ql$blurFade(float radius) {
        return QLConfig.menuBlur ? Math.max(1F, radius * MenuFx.blurFade()) : radius;
    }

    /** Cut Through: after the game has picked what is under the crosshair. */
    @Inject(method = "pick(F)V", at = @At("RETURN"))
    private void ql$cutThrough(float partialTick, CallbackInfo ci) {
        CutThrough.apply(Minecraft.getInstance());
    }
}
