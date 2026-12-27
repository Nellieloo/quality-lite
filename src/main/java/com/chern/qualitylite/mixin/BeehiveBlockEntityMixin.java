package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Realistic Bees: bigger hives, honey that comes faster with more bees in them, and bees born in hives. */
@Mixin(BeehiveBlockEntity.class)
public abstract class BeehiveBlockEntityMixin {
    @Shadow @Final private List<?> stored;

    @Shadow public abstract boolean isFull();

    @Shadow public abstract void addOccupant(net.minecraft.world.entity.Entity entity, boolean hasNectar);

    /** Vanilla has room for 3 bees. */
    @ModifyConstant(method = "isFull", constant = @Constant(intValue = 3))
    private int ql$roomForFull(int vanilla) {
        return QLConfig.realisticBees ? QLConfig.beesPerHive : vanilla;
    }

    @ModifyConstant(method = "addOccupantWithPresetTicks", constant = @Constant(intValue = 3))
    private int ql$roomForAdd(int vanilla) {
        return QLConfig.realisticBees ? QLConfig.beesPerHive : vanilla;
    }

    /** A bee carrying nectar stays in the hive this long before it is released (and the honey is made). */
    @ModifyConstant(method = "storeBee", constant = @Constant(intValue = 2400))
    private int ql$nectarTime(int vanilla) {
        return ql$faster(vanilla);
    }

    @ModifyConstant(method = "storeBee", constant = @Constant(intValue = 600))
    private int ql$emptyTime(int vanilla) {
        return ql$faster(vanilla);
    }

    private int ql$faster(int ticks) {
        if (!QLConfig.realisticBees || !QLConfig.beeFastHoney || QLConfig.beeFastPercent <= 0) return ticks;
        double factor = 1.0 + QLConfig.beeFastPercent / 100.0 * stored.size();
        return Math.max(20, (int) (ticks / factor));
    }

    /** A hive full of honey with room for more bees uses it up to hatch a baby bee. */
    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void ql$birth(Level level, BlockPos pos, BlockState state, BeehiveBlockEntity hive, CallbackInfo ci) {
        if (!QLConfig.realisticBees || !QLConfig.beeBirths || level.getGameTime() % 20 != 0) return;
        if (hive.isFull() || !state.hasProperty(BeehiveBlock.HONEY_LEVEL) || state.getValue(BeehiveBlock.HONEY_LEVEL) < 5) return;
        if (level.random.nextInt(Math.max(1, QLConfig.beeBirthTicks / 20)) != 0) return;
        Bee baby = EntityType.BEE.create(level);
        if (baby == null) return;
        baby.setBaby(true);
        baby.moveTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        hive.addOccupant(baby, false);
        level.setBlock(pos, state.setValue(BeehiveBlock.HONEY_LEVEL, 0), 3);
    }
}
