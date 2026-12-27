package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No Lava Dripping: lava from pointed dripstone does not fill cauldrons. */
@Mixin(PointedDripstoneBlock.class)
public abstract class PointedDripstoneMixin {
    @Inject(method = "findFillableCauldronBelowStalactiteTip", at = @At("HEAD"), cancellable = true)
    private static void ql$noLava(Level level, BlockPos pos, Fluid fluid, CallbackInfoReturnable<BlockPos> cir) {
        if (QLConfig.noLavaDripping && fluid == Fluids.LAVA) cir.setReturnValue(null);
    }
}
