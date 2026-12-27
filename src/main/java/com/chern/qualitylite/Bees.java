package com.chern.qualitylite;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Realistic Bees (smaller bees, more of them, no campfire damage; the hive part is in BeehiveBlockEntityMixin) and the common
 * part of Bee Fix. Written from scratch; the ideas are from the original mods.
 */
public final class Bees {
    private static final net.minecraft.resources.ResourceLocation SCALE_ID =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, "bee_scale");

    /** The size of a bee: the scale attribute (a transient modifier, applied whenever the bee joins a level) shrinks the hitbox and the model. */
    public static void onJoin(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Bee bee) || event.getLevel().isClientSide) return;
        var scale = bee.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
        if (scale == null) return;
        scale.removeModifier(SCALE_ID);
        if (QLConfig.realisticBees && QLConfig.beeScale != 1.0) {
            scale.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(SCALE_ID, QLConfig.beeScale - 1.0,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Whenever a bee spawns on its own, a few more spawn next to it. */
    public static void onSpawn(FinalizeSpawnEvent event) {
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
                extra.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), type, null);
                level.addFreshEntityWithPassengers(extra);
                break;
            }
        }
    }

    /** Bees are not hurt by a campfire they fly through. */
    public static void onAttack(LivingIncomingDamageEvent event) {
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
    public static void onTick(EntityTickEvent.Post event) {
        if (!QLConfig.beeFixEnabled || !QLConfig.beeFixGravity || !(event.getEntity() instanceof Bee bee)) return;
        if (!bee.isNoGravity() && bee.isAlive() && !bee.hasStung() && !bee.level().isClientSide) bee.setNoGravity(true);
    }

    private Bees() {}
}
