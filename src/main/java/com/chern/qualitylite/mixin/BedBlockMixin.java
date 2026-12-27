package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Beds Don't Explode: where a bed would blow up (Nether, End), show the "can't sleep" message instead. */
@Mixin(BedBlock.class)
public abstract class BedBlockMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void ql$noExplosion(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (!QLConfig.bedsSafe || BedBlock.canSetSpawn(level)) return;
        if (level.isClientSide) {
            cir.setReturnValue(InteractionResult.CONSUME);
        } else {
            player.displayClientMessage(Component.translatableWithFallback("qualitylite.bed.no_sleep",
                    "You can't sleep in this dimension"), true);
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
