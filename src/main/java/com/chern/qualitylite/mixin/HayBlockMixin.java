package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import net.minecraft.world.level.block.HayBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(HayBlock.class)
public abstract class HayBlockMixin {
    @ModifyArg(method = "fallOn",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;causeFallDamage(FFLnet/minecraft/world/damagesource/DamageSource;)Z"),
            index = 1)
    private float ql$hayMultiplier(float vanilla) {
        return QLConfig.fallEnabled ? QLConfig.hayMultiplier : vanilla;
    }
}
