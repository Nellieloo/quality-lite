package com.chern.qualitylite;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.registries.ForgeRegistries;

/** Comfortable Campfires: players near a lit campfire (or another configured block) get potion effects. */
public final class Campfires {
    /** How often a player is checked, in ticks. */
    private static final int INTERVAL = 20;

    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER || !QLConfig.campfireEnabled) return;
        if (!(event.player instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive()) return;
        if ((player.tickCount + player.getId()) % INTERVAL != 0) return;
        QLConfig.EffectRule[] effects = QLConfig.campfireEffects;
        if (effects.length == 0 || QLConfig.campfireBlocks.length == 0) return;
        if (!nearSource(player.serverLevel(), player.position(), QLConfig.campfireRadius)) return;

        for (QLConfig.EffectRule rule : effects) {
            if (!ForgeRegistries.MOB_EFFECTS.containsKey(rule.id())) continue;
            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(rule.id());
            if (effect == null) continue;
            MobEffectInstance current = player.getEffect(effect);
            // leave stronger effects alone, and only refresh ours shortly before it runs out
            if (current != null && (current.getAmplifier() > rule.amplifier()
                    || (current.getAmplifier() == rule.amplifier() && current.getDuration() > INTERVAL))) continue;
            // ambient, no particles, but the icon stays visible
            player.addEffect(new MobEffectInstance(effect, QLConfig.campfireTicks, rule.amplifier(), true, false, true));
        }
    }

    private static boolean isSource(BlockState state) {
        for (QLConfig.BlockRule rule : QLConfig.campfireBlocks) {
            if (rule.matches(state)) {
                return !state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT);
            }
        }
        return false;
    }

    /** Looks for a source block within the radius, skipping chunk sections that cannot contain one. */
    private static boolean nearSource(ServerLevel level, Vec3 center, double radius) {
        int minX = Mth.floor(center.x - radius), maxX = Mth.floor(center.x + radius);
        int minY = Math.max(level.getMinBuildHeight(), Mth.floor(center.y - radius));
        int maxY = Math.min(level.getMaxBuildHeight() - 1, Mth.floor(center.y + radius));
        int minZ = Mth.floor(center.z - radius), maxZ = Mth.floor(center.z + radius);
        double r2 = radius * radius;
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
                    if (section.hasOnlyAir() || !section.maybeHas(Campfires::isSource)) continue;
                    int x0 = Math.max(minX, cx << 4), x1 = Math.min(maxX, (cx << 4) + 15);
                    int y0 = Math.max(minY, sy << 4), y1 = Math.min(maxY, (sy << 4) + 15);
                    int z0 = Math.max(minZ, cz << 4), z1 = Math.min(maxZ, (cz << 4) + 15);
                    for (int x = x0; x <= x1; x++) {
                        double dx = x + 0.5 - center.x;
                        for (int y = y0; y <= y1; y++) {
                            double dy = y + 0.5 - center.y;
                            for (int z = z0; z <= z1; z++) {
                                double dz = z + 0.5 - center.z;
                                if (dx * dx + dy * dy + dz * dz > r2) continue;
                                if (isSource(section.getBlockState(x & 15, y & 15, z & 15))) return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    private Campfires() {}
}
