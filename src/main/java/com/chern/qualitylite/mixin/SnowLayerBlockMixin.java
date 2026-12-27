package com.chern.qualitylite.mixin;

import com.chern.qualitylite.FallingSnow;
import com.chern.qualitylite.QLConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Falling Snow: a snow layer without support is left in place by the block update (which would break it) and falls a moment later. */
@Mixin(SnowLayerBlock.class)
public abstract class SnowLayerBlockMixin {
    @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
    private void ql$fall(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos,
                         CallbackInfoReturnable<BlockState> cir) {
        if (QLConfig.fallingSnow && level instanceof ServerLevel server && !state.canSurvive(level, pos)) {
            FallingSnow.note(server, pos);
            cir.setReturnValue(state);
        }
    }
}
