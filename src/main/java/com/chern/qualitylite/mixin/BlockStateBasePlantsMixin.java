package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Plant growth speed: random ticks of plants are skipped or repeated. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBasePlantsMixin {
    private static final ThreadLocal<Boolean> QL_REPEAT = new ThreadLocal<>();

    private static boolean ql$plant(Block b) {
        return b instanceof CropBlock || b instanceof StemBlock || b instanceof SaplingBlock || b instanceof CocoaBlock
                || b instanceof NetherWartBlock || b instanceof SweetBerryBushBlock || b instanceof SugarCaneBlock
                || b instanceof CactusBlock || b instanceof BambooStalkBlock || b instanceof BambooSaplingBlock
                || b instanceof GrowingPlantHeadBlock || b instanceof PitcherCropBlock || b instanceof ChorusFlowerBlock;
    }

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void ql$slow(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        double speed = QLConfig.plantGrowth;
        if (speed < 1.0 && ql$plant(((BlockState) (Object) this).getBlock()) && random.nextDouble() >= speed) ci.cancel();
    }

    @Inject(method = "randomTick", at = @At("RETURN"))
    private void ql$fast(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        double speed = QLConfig.plantGrowth;
        if (speed <= 1.0 || QL_REPEAT.get() != null) return;
        BlockState self = (BlockState) (Object) this;
        if (!ql$plant(self.getBlock())) return;
        int extra = (int) (speed - 1.0);
        if (random.nextDouble() < speed - 1.0 - extra) extra++;
        if (extra <= 0) return;
        QL_REPEAT.set(Boolean.TRUE);
        try {
            for (int i = 0; i < extra; i++) {
                BlockState now = level.getBlockState(pos);
                if (now.getBlock() != self.getBlock() || !now.isRandomlyTicking()) break;
                now.randomTick(level, pos, random);
            }
        } finally {
            QL_REPEAT.remove();
        }
    }
}
