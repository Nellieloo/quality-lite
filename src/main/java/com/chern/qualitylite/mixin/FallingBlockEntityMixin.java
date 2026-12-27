package com.chern.qualitylite.mixin;

import com.chern.qualitylite.FallingSnow;
import com.chern.qualitylite.QLConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Falling Snow: a falling snow layer that lands on a snow layer is added to it (vanilla would break it into snowballs, or replace the
 * layer under it). The injection sits right where the entity has landed and starts to look for a place (the check for a moving piston).
 */
@Mixin(FallingBlockEntity.class)
public abstract class FallingBlockEntityMixin {
    @Shadow
    private BlockState blockState;

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z", ordinal = 0), cancellable = true)
    private void ql$landOnSnow(CallbackInfo ci) {
        FallingBlockEntity self = (FallingBlockEntity) (Object) this;
        if (QLConfig.fallingSnow && blockState.is(Blocks.SNOW) && self.level() instanceof ServerLevel level
                && FallingSnow.land(self, blockState, level, self.blockPosition())) {
            ci.cancel();
        }
    }
}
