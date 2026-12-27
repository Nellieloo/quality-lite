package com.chern.qualitylite;

import com.chern.qualitylite.mixin.EntityFlagsInvoker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Sitting and lying down anywhere (the idea of the Personality mod, written from scratch).
 * <p>
 * Sitting: an invisible marker armor stand is put under the player and the player rides it, which is the sitting pose the game
 * already has; the player stands up with the sneak key (as when leaving any vehicle) or the sit key.
 * Lying: the swimming (crawling) pose is forced on land. Whether a player is lying is kept in an unused bit of the entity flags
 * that the game already sends to every client, so everybody sees it and no packet is needed for that.
 */
public final class Poses {
    public static final int SIT = 0, LIE = 1;
    /** Bit 2 of the shared entity flags is not used by the game any more. */
    private static final int LYING_FLAG = 2;
    private static final String SEAT_TAG = "qualitylite_seat";
    /** How far below the ground the player's feet are while sitting (the legs stretch out in front at hip height). */
    private static final double SIT_DROP = 0.6;
    /** A passenger sits 0.35 lower than the vehicle it rides. */
    private static final double RIDING_OFFSET = 0.35;

    private record Seat(ResourceKey<Level> dimension, Vec3 standUp) {}

    private static final Map<UUID, Seat> SEATS = new HashMap<>();

    public static boolean isLying(Player player) {
        return ((EntityFlagsInvoker) player).ql$getSharedFlag(LYING_FLAG);
    }

    private static void setLying(Player player, boolean lying) {
        ((EntityFlagsInvoker) player).ql$setSharedFlag(LYING_FLAG, lying);
    }

    private static boolean isSeat(Entity entity) {
        return entity != null && entity.getTags().contains(SEAT_TAG);
    }

    private static boolean canChangePose(ServerPlayer player) {
        return player.isAlive() && player.onGround() && !player.isPassenger() && !player.isSleeping() && !player.isFallFlying()
                && !player.isInWaterOrBubble() && !player.isInLava() && !player.getAbilities().flying && !player.isSpectator();
    }

    // ---- requests from the client ------------------------------------------------------------------

    public static void handle(ServerPlayer player, int action) {
        if (action == SIT) toggleSit(player);
        else if (action == LIE) toggleLie(player);
    }

    private static void toggleSit(ServerPlayer player) {
        if (!QLConfig.sittingEnabled) return;
        Entity vehicle = player.getVehicle();
        if (vehicle != null) {
            if (isSeat(vehicle)) player.stopRiding();
            return;
        }
        if (!canChangePose(player)) return;
        setLying(player, false);
        ServerLevel level = player.serverLevel();
        double y = player.getY() - SIT_DROP + RIDING_OFFSET;

        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:armor_stand");
        tag.put("Pos", list(player.getX(), y, player.getZ()));
        tag.put("Rotation", floats(player.getYRot(), 0.0F));
        tag.putBoolean("Marker", true);
        tag.putBoolean("Invisible", true);
        tag.putBoolean("NoGravity", true);
        tag.putBoolean("Invulnerable", true);
        ListTag tags = new ListTag();
        tags.add(StringTag.valueOf(SEAT_TAG));
        tag.put("Tags", tags);
        Entity seat = EntityType.create(tag, level).orElse(null);
        if (seat == null) return;
        SEATS.put(seat.getUUID(), new Seat(level.dimension(), player.position()));
        if (!level.addFreshEntity(seat)) {
            SEATS.remove(seat.getUUID());
            return;
        }
        player.startRiding(seat, true);
    }

    private static void toggleLie(ServerPlayer player) {
        if (!QLConfig.lyingEnabled) return;
        if (isLying(player)) {
            setLying(player, false);
        } else if (canChangePose(player)) {
            setLying(player, true);
        }
    }

    private static ListTag list(double... values) {
        ListTag list = new ListTag();
        for (double v : values) list.add(DoubleTag.valueOf(v));
        return list;
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) list.add(FloatTag.valueOf(v));
        return list;
    }

    // ---- events --------------------------------------------------------------------------------------

    /** Both sides: forces the crawling pose on a lying player; the server also stops lying that cannot go on. */
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Player player = event.player;
        boolean lying = isLying(player);
        if (lying && !player.level().isClientSide) {
            if (!QLConfig.lyingEnabled || !player.isAlive() || player.isPassenger() || player.isSleeping() || player.isFallFlying()
                    || player.isInWaterOrBubble() || player.getAbilities().flying) {
                setLying(player, false);
                lying = false;
            }
        }
        Pose forced = player.getForcedPose();
        if (lying) {
            if (forced != Pose.SWIMMING) player.setForcedPose(Pose.SWIMMING);
        } else if (forced == Pose.SWIMMING) {
            player.setForcedPose(null);
        }
    }

    /** Standing up: the player goes back to where they sat, and the seat goes away. */
    public static void onMount(EntityMountEvent event) {
        if (event.getLevel().isClientSide || event.isMounting() || !isSeat(event.getEntityBeingMounted())) return;
        Entity seat = event.getEntityBeingMounted();
        Seat info = SEATS.remove(seat.getUUID());
        if (!(event.getEntityMounting() instanceof ServerPlayer player)) {
            seat.discard();
            return;
        }
        MinecraftServer server = player.server;
        server.execute(() -> {
            seat.discard();
            if (info != null && !player.isRemoved() && !player.isPassenger()) {
                player.connection.teleport(info.standUp().x, info.standUp().y, info.standUp().z, player.getYRot(), player.getXRot());
            }
        });
    }

    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isSeat(player.getVehicle())) return;
        Entity seat = player.getVehicle();
        Seat info = SEATS.remove(seat.getUUID());
        player.stopRiding();
        if (info != null) player.setPos(info.standUp());
        seat.discard();
    }

    /** A seat that is loaded from a save (the server stopped while someone sat) has nobody to serve any more. */
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof ArmorStand stand) || !isSeat(stand)) return;
        if (!SEATS.containsKey(stand.getUUID())) event.setCanceled(true);
    }

    /** Safety net: a seat nobody sits on is removed. */
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SEATS.isEmpty() || event.getServer().getTickCount() % 20 != 0) return;
        Iterator<Map.Entry<UUID, Seat>> it = SEATS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Seat> entry = it.next();
            ServerLevel level = event.getServer().getLevel(entry.getValue().dimension());
            Entity seat = level == null ? null : level.getEntity(entry.getKey());
            if (seat == null) {
                it.remove();
            } else if (seat.getPassengers().isEmpty()) {
                seat.discard();
                it.remove();
            }
        }
    }

    private Poses() {}
}
