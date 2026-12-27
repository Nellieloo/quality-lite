package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bee Fix, MC-234364: a dying bee turns over all the way (180 degrees, like spiders), not just 90. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "getFlipDegrees", at = @At("HEAD"), cancellable = true)
    private void ql$beeFlip(LivingEntity entity, CallbackInfoReturnable<Float> cir) {
        if (QLConfig.beeFixEnabled && QLConfig.beeFixDeath && (Object) this instanceof BeeRenderer) cir.setReturnValue(180.0F);
    }
}
