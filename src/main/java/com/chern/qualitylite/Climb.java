package com.chern.qualitylite;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Hanging on a ledge (idea of Ledge Climb): the search for an edge and the server side of the state.
 * The movement itself is done by the client (see client/ClimbClient).
 */
public final class Climb {
    public static final byte NONE = 0, HANG = 1, UP = 2;
    /** How high above the feet the edge may be. */
    private static final double LOW = 1.4, HIGH = 2.2;
    private static final double MAX_GAP = 0.32;
    private static final Map<UUID, Integer> SERVER = new HashMap<>();

    /**
     * The distance from the player at {@code pos} to a wall in the direction {@code dir} that has a free edge the hands can reach,
     * or NaN if there is none.
     */
    public static double find(Player player, Direction dir, Vec3 pos) {
        Level level = player.level();
        double half = player.getBbWidth() / 2.0;
        boolean alongX = dir.getAxis() == Direction.Axis.X;
        int sign = dir.getAxisDirection().getStep();
        double front = (alongX ? pos.x : pos.z) * sign + half;
        double side = alongX ? pos.z : pos.x;
        double low = pos.y + LOW, high = pos.y + HIGH;
        for (double reach : new double[]{0.02, 0.17, 0.33}) {
            double x = pos.x + dir.getStepX() * (half + reach);
            double z = pos.z + dir.getStepZ() * (half + reach);
            for (int y = (int) Math.floor(low) - 1; y <= (int) Math.floor(high); y++) {
                BlockPos at = BlockPos.containing(x, y, z);
                if (!level.isLoaded(at)) continue;
                BlockState state = level.getBlockState(at);
                if (state.getBlock().getFriction() > 0.9F) continue;   // ice
                for (AABB local : state.getCollisionShape(level, at).toAabbs()) {
                    AABB box = local.move(at);
                    double face = sign > 0 ? (alongX ? box.minX : box.minZ) : -(alongX ? box.maxX : box.maxZ);
                    double gap = face - front;
                    if (gap < -0.05 || gap > MAX_GAP) continue;
                    double min = alongX ? box.minZ : box.minX, max = alongX ? box.maxZ : box.maxX;
                    if (side < min - 0.05 || side > max + 0.05) continue;
                    double top = box.maxY;
                    if (top < low || top > high) continue;
                    double s = Math.max(min + 0.03, Math.min(max - 0.03, side));
                    // the edge itself must be free: nothing on top of it and nothing right in front of it
                    if (!level.noCollision(slab(alongX, sign, face + 0.01, face + 0.05, s, top + 0.01, top + 0.3))) continue;
                    if (!level.noCollision(slab(alongX, sign, face - 0.05, face - 0.01, s, top - 0.05, top + 0.05))) continue;
                    return Math.max(0.0, gap);
                }
            }
        }
        return Double.NaN;
    }

    private static AABB slab(boolean alongX, int sign, double from, double to, double side, double y1, double y2) {
        double a = from * sign, b = to * sign;
        return alongX
                ? new AABB(Math.min(a, b), y1, side - 0.05, Math.max(a, b), y2, side + 0.05)
                : new AABB(side - 0.05, y1, Math.min(a, b), side + 0.05, y2, Math.max(a, b));
    }

    /** A packet of the client: it starts, keeps up or ends hanging. */
    public static boolean handle(ServerPlayer player, byte state) {
        if (state == NONE) {
            SERVER.remove(player.getUUID());
        } else {
            if (!QLConfig.climbEnabled) return false;
            SERVER.put(player.getUUID(), 40);
        }
        player.resetFallDistance();
        return true;
    }

    /** No fall damage piles up while hanging. */
    public static void tick(ServerPlayer player) {
        Integer left = SERVER.get(player.getUUID());
        if (left == null) return;
        if (left <= 0) {
            SERVER.remove(player.getUUID());
            return;
        }
        SERVER.put(player.getUUID(), left - 1);
        player.resetFallDistance();
    }

    private Climb() {}
}
