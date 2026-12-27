package com.chern.qualitylite;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Break My Fall: blocks that break or change under a landing entity, and fall damage in water. */
public final class FallEffects {
    /** Landing handler: breaks the block the entity stands in and the one it lands on. */
    public static void onFall(LivingFallEvent event) {
        if (!QLConfig.fallEnabled) return;
        LivingEntity entity = event.getEntity();
        Level level = entity.level();
        if (level.isClientSide) return;
        float distance = event.getDistance();
        BlockPos feet = entity.blockPosition();
        BlockPos below = feet.below();
        breakAt(level, feet, distance, entity);
        breakAt(level, below, distance, entity);
        if (QLConfig.grassToDirt >= 0 && distance >= QLConfig.grassToDirt
                && level.getBlockState(below).is(Blocks.GRASS_BLOCK)) {
            level.setBlock(below, Blocks.DIRT.defaultBlockState(), 3);
        }
    }

    private static void breakAt(Level level, BlockPos pos, float distance, Entity entity) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0) return;
        for (QLConfig.BlockRule rule : QLConfig.breakRules) {
            if (rule.matches(state)) {
                if (distance >= rule.distance()) level.destroyBlock(pos, rule.drops(), entity);
                return;
            }
        }
    }

    /**
     * Called right before the splash effect of an entity that has just entered water, while its fall
     * distance is still intact (vanilla resets it a moment later).
     */
    public static void onWaterSplash(Entity entity) {
        if (!QLConfig.fallEnabled || !(entity instanceof LivingEntity)) return;
        Level level = entity.level();
        if (level.isClientSide || entity.fallDistance < QLConfig.waterMinDistance) return;
        BlockPos feet = entity.blockPosition();
        if (!level.getFluidState(feet).is(FluidTags.WATER)) return;
        int depth = 1;
        while (depth < 256 && level.getFluidState(feet.below(depth)).is(FluidTags.WATER)) depth++;
        int[] percent = QLConfig.waterPercent;
        float multiplier = percent[Math.min(depth, percent.length) - 1] / 100F;
        if (multiplier > 0) entity.causeFallDamage(entity.fallDistance + depth, multiplier, entity.damageSources().fall());
    }

    private FallEffects() {}
}
