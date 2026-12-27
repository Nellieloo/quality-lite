package com.chern.qualitylite.mixin;

import com.chern.qualitylite.PortalLinks;
import com.chern.qualitylite.QLConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Optional;

/** NetherPortalFix: looks for the portal a player came out of when they go back, and notes the portals they go through. */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalBlockMixin {
    /** The trip being worked out (the game does it on one thread, and the three hooks below belong to the same call). */
    private record Trip(ServerPlayer player, BlockPos source, ServerLevel destination) {}

    private static final ThreadLocal<Trip> ql$trip = new ThreadLocal<>();

    @ModifyVariable(method = "getExitPortal", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private BlockPos ql$useLinkedPortal(BlockPos target, ServerLevel destination, Entity entity, BlockPos entrance, BlockPos target2,
                                        boolean toNether, WorldBorder border) {
        ql$trip.remove();
        if (!QLConfig.portalFix || !(entity instanceof ServerPlayer player)) return target;
        Level from = player.level();
        BlockPos source = PortalLinks.corner(from, entrance);
        if (source == null) return target;
        ql$trip.set(new Trip(player, source, destination));
        BlockPos linked = PortalLinks.get(destination).partner(PortalLinks.key(from.dimension(), source), destination.dimension());
        return linked != null && destination.getBlockState(linked).is(Blocks.NETHER_PORTAL) ? linked : target;
    }

    @ModifyExpressionValue(method = "getExitPortal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/portal/PortalForcer;findClosestPortalPosition(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/level/border/WorldBorder;)Ljava/util/Optional;"))
    private Optional<BlockPos> ql$noteFound(Optional<BlockPos> found) {
        Trip trip = ql$trip.get();
        if (trip != null && found.isPresent()) {
            BlockPos corner = PortalLinks.corner(trip.destination(), found.get());
            if (corner != null) note(trip, corner);
        }
        return found;
    }

    @ModifyExpressionValue(method = "getExitPortal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/portal/PortalForcer;createPortal(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction$Axis;)Ljava/util/Optional;"))
    private Optional<BlockUtil.FoundRectangle> ql$noteCreated(Optional<BlockUtil.FoundRectangle> created) {
        Trip trip = ql$trip.get();
        if (trip != null && created.isPresent()) note(trip, created.get().minCorner);
        return created;
    }

    private static void note(Trip trip, BlockPos corner) {
        Level from = trip.player().level();
        PortalLinks.get(trip.destination()).link(PortalLinks.key(from.dimension(), trip.source()), PortalLinks.key(trip.destination().dimension(), corner));
    }
}
