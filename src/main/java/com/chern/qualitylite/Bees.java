package com.chern.qualitylite;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;

/**
 * Realistic Bees (smaller bees, more of them, no campfire damage; the hive part is in BeehiveBlockEntityMixin) and the common
 * part of Bee Fix. Written from scratch; the ideas are from the original mods.
 */
public final class Bees {
    /** The size of a bee, for both sides: the hitbox follows it, the client scales the model. */
    public static void onSize(EntityEvent.Size event) {
        if (!QLConfig.realisticBees || QLConfig.beeScale == 1.0 || !(event.getEntity() instanceof Bee)) return;
        event.setNewSize(event.getNewSize().scale((float) QLConfig.beeScale), true);
    }

    /** Whenever a bee spawns on its own, a few more spawn next to it. */
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (!QLConfig.realisticBees || QLConfig.beeExtraSpawns <= 0 || !(event.getEntity() instanceof Bee)) return;
        MobSpawnType type = event.getSpawnType();
        if (type != MobSpawnType.NATURAL && type != MobSpawnType.CHUNK_GENERATION) return;
        ServerLevelAccessor level = event.getLevel();
        for (int i = 0; i < QLConfig.beeExtraSpawns; i++) {
            for (int attempt = 0; attempt < 6; attempt++) {      // a few tries: the spot may be taken by a block
                Bee extra = EntityType.BEE.create(level.getLevel());
                if (extra == null) return;
                double x = event.getX() + (level.getRandom().nextDouble() - 0.5) * 6.0;
                double z = event.getZ() + (level.getRandom().nextDouble() - 0.5) * 6.0;
                double y = event.getY() + level.getRandom().nextInt(3);
                extra.moveTo(x, y, z, level.getRandom().nextFloat() * 360.0F, 0.0F);
                if (!level.noCollision(extra)) continue;
                extra.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), type, null, null);
                level.addFreshEntityWithPassengers(extra);
                break;
            }
        }
    }

    /** Bees are not hurt by a campfire they fly through. */
    public static void onAttack(LivingAttackEvent event) {
        if (!QLConfig.realisticBees || !QLConfig.beeCampfireSafe || !(event.getEntity() instanceof Bee bee)) return;
        if (event.getSource().is(DamageTypes.IN_FIRE) && bee.level().getBlockState(bee.blockPosition()).getBlock() instanceof CampfireBlock) {
            event.setCanceled(true);
        }
    }

    /**
     * Bee Fix, bees fall when they are not flying anywhere (MC-190042): a bee that has never been given a place to fly to keeps
     * gravity until it is, and drops. A bee hovers in place, so it gets no gravity from the start (a bee that has stung is
     * dying and falls).
     */
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!QLConfig.beeFixEnabled || !QLConfig.beeFixGravity || !(event.getEntity() instanceof Bee bee)) return;
        if (!bee.isNoGravity() && bee.isAlive() && !bee.hasStung() && !bee.level().isClientSide) bee.setNoGravity(true);
    }

    private Bees() {}
}
