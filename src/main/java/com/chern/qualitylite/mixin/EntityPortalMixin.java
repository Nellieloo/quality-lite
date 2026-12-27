package com.chern.qualitylite.mixin;

import com.chern.qualitylite.PortalLinks;
import com.chern.qualitylite.QLConfig;
import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** NetherPortalFix: looks for the portal a player came out of when they go back, and notes the portals they go through. */
@Mixin(Entity.class)
public abstract class EntityPortalMixin {
    @Shadow protected BlockPos portalEntrancePos;

    @Shadow protected abstract Optional<BlockUtil.FoundRectangle> getExitPortal(ServerLevel destination, BlockPos target, boolean toNether, WorldBorder border);

    private boolean ql$busy;

    @Inject(method = "getExitPortal", at = @At("HEAD"), cancellable = true)
    private void ql$useLinkedPortal(ServerLevel destination, BlockPos target, boolean toNether, WorldBorder border,
                                    CallbackInfoReturnable<Optional<BlockUtil.FoundRectangle>> cir) {
        if (ql$busy || !QLConfig.portalFix || !((Object) this instanceof ServerPlayer player) || portalEntrancePos == null) return;
        Level from = player.level();
        BlockPos source = PortalLinks.corner(from, portalEntrancePos);
        if (source == null) return;
        BlockPos linked = PortalLinks.get(destination).partner(PortalLinks.key(from.dimension(), source), destination.dimension());
        if (linked == null || !destination.getBlockState(linked).is(Blocks.NETHER_PORTAL)) return;
        ql$busy = true;
        try {
            Optional<BlockUtil.FoundRectangle> found = getExitPortal(destination, linked, toNether, border);
            if (found.isPresent()) cir.setReturnValue(found);
        } finally {
            ql$busy = false;
        }
    }

    @Inject(method = "getExitPortal", at = @At("RETURN"))
    private void ql$noteLink(ServerLevel destination, BlockPos target, boolean toNether, WorldBorder border,
                             CallbackInfoReturnable<Optional<BlockUtil.FoundRectangle>> cir) {
        if (ql$busy || !QLConfig.portalFix || !((Object) this instanceof ServerPlayer player) || portalEntrancePos == null) return;
        Optional<BlockUtil.FoundRectangle> found = cir.getReturnValue();
        if (found == null || found.isEmpty()) return;
        Level from = player.level();
        BlockPos source = PortalLinks.corner(from, portalEntrancePos);
        if (source != null) {
            PortalLinks.get(destination).link(PortalLinks.key(from.dimension(), source), PortalLinks.key(destination.dimension(), found.get().minCorner));
        }
    }
}
