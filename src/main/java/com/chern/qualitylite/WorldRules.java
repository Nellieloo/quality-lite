package com.chern.qualitylite;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;

import java.util.Map;
import java.util.WeakHashMap;

/** The "zombie update": zombie villagers, phantoms, sleeping and the length of the day and night. */
public final class WorldRules {
    private static final Map<ServerLevel, double[]> ACC = new WeakHashMap<>();

    private WorldRules() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(WorldRules::onSpawn);
        MinecraftForge.EVENT_BUS.addListener(WorldRules::onSleep);
        MinecraftForge.EVENT_BUS.addListener(WorldRules::onLevelTick);
    }

    private static void onSpawn(MobSpawnEvent.FinalizeSpawn e) {
        if (!QLConfig.noZombieVillagers || !(e.getEntity() instanceof ZombieVillager) || !blocked(e.getSpawnType())) return;
        e.setSpawnCancelled(true);
        e.getEntity().discard();
    }

    private static void onSleep(PlayerSleepInBedEvent e) {
        Player player = e.getEntity();
        if (!QLConfig.noNightSkip || player.level().isClientSide || player.level().isDay()
                || !player.level().dimensionType().bedWorks()) return;
        e.getOptionalPos().ifPresent(pos -> noSleep(player, pos));
        e.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
    }

    private static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel level) tickLevel(level);
    }

    private static boolean blocked(MobSpawnType t) {
        return t == MobSpawnType.NATURAL || t == MobSpawnType.CHUNK_GENERATION || t == MobSpawnType.STRUCTURE
                || t == MobSpawnType.SPAWNER || t == MobSpawnType.EVENT || t == MobSpawnType.PATROL || t == MobSpawnType.REINFORCEMENT;
    }

    private static void noSleep(Player player, net.minecraft.core.BlockPos pos) {
        if (player instanceof ServerPlayer sp) {
            sp.setRespawnPosition(sp.level().dimension(), pos, sp.getYRot(), false, true);
            sp.displayClientMessage(Component.translatableWithFallback("qualitylite.sleep.cant", "You can't fall asleep"), true);
        }
    }

    private static void tickLevel(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) return;
        MinecraftServer server = level.getServer();
        if (QLConfig.noPhantoms && level.getGameTime() % 200 == 0) {
            GameRules.BooleanValue rule = server.getGameRules().getRule(GameRules.RULE_DOINSOMNIA);
            if (rule.get()) rule.set(false, server);
        }
        double day = QLConfig.dayLength, night = QLConfig.nightLength;
        boolean smooth = QLConfig.smoothSleep;
        if (day == 1.0 && night == 1.0 && !smooth) return;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) return;
        long start = level.getDayTime();
        long dt = start;
        double[] acc = ACC.computeIfAbsent(level, k -> new double[1]);
        if (day != 1.0 || night != 1.0) {
            long prev = Math.floorMod(dt - 1, 24000L);
            acc[0] += 1.0 / (prev < 12500 ? day : night) - 1.0;
            long whole = (long) acc[0];
            if (whole != 0) {
                acc[0] -= whole;
                dt += whole;
            }
        }
        boolean sleeping = false;
        if (smooth) {
            long phase = Math.floorMod(dt, 24000L);
            if (phase >= 12542 && phase < 23460) {
                int n = 0;
                for (ServerPlayer p : level.players()) if (p.isSleeping() && !p.isSpectator()) n++;
                if (n > 0) {
                    dt += (long) n * QLConfig.smoothSleepSpeed;
                    sleeping = true;
                }
            }
        }
        if (dt != start) {
            level.setDayTime(dt);
            if (sleeping && dt / 24000L > start / 24000L && level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)
                    && (level.isRaining() || level.isThundering())) {
                level.setWeatherParameters(6000, 0, false, false);
            }
        }
        if (day != 1.0 || night != 1.0 || sleeping) {
            server.getPlayerList().broadcastAll(new ClientboundSetTimePacket(level.getGameTime(), level.getDayTime(), true), level.dimension());
        }
    }
}
