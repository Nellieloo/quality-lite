package com.chern.qualitylite.mixin;

import com.chern.qualitylite.FallEffects;
import com.chern.qualitylite.QLConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
    /**
     * Vanilla resets the fall distance while moving through the water surface (before the splash is handled).
     * Ignore water in that check; the reset still happens in updateInWaterStateAndDoWaterCurrentPushing.
     */
    @ModifyArg(method = "move",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/ClipContext;<init>(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/ClipContext$Block;Lnet/minecraft/world/level/ClipContext$Fluid;Lnet/minecraft/world/entity/Entity;)V"),
            index = 3)
    private ClipContext.Fluid ql$keepFallDistanceInWater(ClipContext.Fluid fluid) {
        return QLConfig.fallEnabled ? ClipContext.Fluid.NONE : fluid;
    }

    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;doWaterSplashEffect()V"))
    private void ql$waterFallDamage(CallbackInfo ci) {
        FallEffects.onWaterSplash((Entity) (Object) this);
    }
}
