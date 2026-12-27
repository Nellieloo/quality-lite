package com.chern.qualitylite;

import com.chern.qualitylite.mixin.BaseSpawnerAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Harder Spawners (the ideas of the original mod, written from scratch): no torches next to a spawner, slower to break, the spawner
 * pokes the player who is breaking it, and now and then a spawner fails (breaks, maybe with an explosion, or is stunned for a while).
 */
public final class HarderSpawners {
    private static final int REVENGE_TICKS = 60;

    // ---- slower to break, and revenge --------------------------------------------------------------

    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!QLConfig.spawnersEnabled || !(event.getState().getBlock() instanceof SpawnerBlock)) return;
        if (QLConfig.spawnerSpeed > 1.0) event.setNewSpeed((float) (event.getNewSpeed() / QLConfig.spawnerSpeed));
        Player player = event.getEntity();
        if (!player.level().isClientSide && !player.isCreative() && !player.isSpectator() && event.getPosition().isPresent()) {
            revenge(player, event.getPosition().get());
        }
    }

    private static long nextCue;

    /**
     * While the player keeps breaking the spawner it groans (as in the original mod), smokes, and puts its effects on them;
     * the effects wear off 3 seconds after they stop.
     */
    private static void revenge(Player player, BlockPos pos) {
        if (!(player.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (QLConfig.spawnerRevengeSound && now >= nextCue) {
            nextCue = now + 2 + level.random.nextInt(3);
            level.playSound(null, pos, SoundEvents.ENDERMAN_HURT, SoundSource.AMBIENT, 0.11F, 0.3F);
            for (int i = 0; i < 6; i++) {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + level.random.nextDouble(), pos.getY() + 0.95,
                        pos.getZ() + level.random.nextDouble(), 0, (level.random.nextDouble() - 0.5) * 0.06, 0.05,
                        (level.random.nextDouble() - 0.5) * 0.06, 1.0);
            }
        }
        boolean renewed = false;
        for (QLConfig.EffectRule rule : QLConfig.spawnerRevengeEffects) {
            Holder<MobEffect> effect = BuiltInRegistries.MOB_EFFECT.getHolder(rule.id()).orElse(null);
            if (effect == null) continue;
            MobEffectInstance current = player.getEffect(effect);
            if (current != null && current.getAmplifier() >= rule.amplifier() && current.getDuration() > REVENGE_TICKS / 2) continue;
            player.addEffect(new MobEffectInstance(effect, REVENGE_TICKS, rule.amplifier(), true, true));
            renewed = true;
        }
        if (renewed && QLConfig.spawnerRevengeSound) {
            level.playSound(null, pos, SoundEvents.ENDERMAN_AMBIENT, SoundSource.AMBIENT, 0.9F, 0.25F);
        }
    }

    // ---- no light ------------------------------------------------------------------------------------

    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!QLConfig.spawnersEnabled || QLConfig.spawnerLightRadius <= 0 || !(event.getLevel() instanceof ServerLevel level)) return;
        BlockState placed = event.getPlacedBlock();
        BlockPos pos = event.getPos();
        if (placed.getLightEmission(level, pos) < QLConfig.spawnerLightLevel || !nearSpawner(level, pos)) return;
        event.setCanceled(true);
        putOut(level, pos);
    }

    /** Lava from a bucket is stopped on the click (there is no bucket event any more). */
    public static void onBucket(PlayerInteractEvent.RightClickItem event) {
        if (!QLConfig.spawnersEnabled || QLConfig.spawnerLightRadius <= 0 || event.getLevel().isClientSide) return;
        if (!(event.getItemStack().getItem() instanceof BucketItem bucket)) return;
        Player player = event.getEntity();
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()));
        BlockHitResult hit = event.getLevel().clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        if (bucket.content.defaultFluidState().createLegacyBlock().getLightEmission() < QLConfig.spawnerLightLevel) return;
        BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
        if (!nearSpawner(event.getLevel(), pos)) return;
        event.setCanceled(true);
        putOut(event.getLevel(), pos);
    }

    private static boolean nearSpawner(LevelAccessor level, BlockPos pos) {
        int r = QLConfig.spawnerLightRadius;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            if (level.getBlockState(p).getBlock() instanceof SpawnerBlock) return true;
        }
        return false;
    }

    private static void putOut(LevelAccessor level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1.0F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.01);
        }
    }

    // ---- wearing out ---------------------------------------------------------------------------------

    public static void onSpawn(FinalizeSpawnEvent event) {
        if (!QLConfig.spawnersEnabled || QLConfig.spawnerFail <= 0.0) return;
        BlockEntity spawnerBlock = event.getSpawner() == null ? null : event.getSpawner().left().orElse(null);
        if (!(spawnerBlock instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity spawnerEntity)
                || !(event.getEntity().level() instanceof ServerLevel level)) return;
        BaseSpawner spawner = spawnerEntity.getSpawner();
        if (QLConfig.EntityRule.any(QLConfig.spawnerImmune, event.getEntity().getType())) return;
        if (level.random.nextDouble() * 100.0 >= QLConfig.spawnerFail) return;
        fail(level, spawnerBlock.getBlockPos(), spawner);
    }

    private static void fail(ServerLevel level, BlockPos pos, BaseSpawner spawner) {
        if (QLConfig.spawnerStun > 0) {
            ((BaseSpawnerAccessor) spawner).ql$setSpawnDelay(Math.min(QLConfig.spawnerStun * 1200, 32767));
            putOut(level, pos);
            return;
        }
        level.destroyBlock(pos, false);
        if (level.random.nextDouble() * 100.0 < QLConfig.spawnerExplode) {
            level.explode((Entity) null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3.0F, Level.ExplosionInteraction.BLOCK);
        }
    }

    private HarderSpawners() {}
}
