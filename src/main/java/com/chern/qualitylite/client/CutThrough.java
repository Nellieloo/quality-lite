package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Cut Through: a swing of a weapon goes through blocks that have no collision (tall grass, flowers and the like) and hits the
 * mob behind them instead of the block. The idea is that of the mod of the same name, the code is written from scratch.
 * Client only: the server does not look at what is between you and the mob.
 */
public final class CutThrough {
    /** After the game has picked what is under the crosshair. */
    public static void apply(Minecraft mc) {
        if (!QLConfig.cutThrough) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        Player player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null) return;
        if (QLConfig.cutThroughWeapons && !isWeapon(player.getMainHandItem())) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        if (!state.getCollisionShape(mc.level, pos).isEmpty() || QLConfig.anyBlock(QLConfig.cutThroughExcluded, state)) return;

        double reach = reach(mc, player);
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.x * reach, look.y * reach, look.z * reach);
        AABB box = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0);
        EntityHitResult found = ProjectileUtil.getEntityHitResult(player, eye, end, box, e -> !e.isSpectator() && e.isPickable(), reach * reach);
        if (found != null) {
            mc.hitResult = found;
            mc.crosshairPickEntity = found.getEntity();
        }
    }

    private static double reach(Minecraft mc, Player player) {
        return player.entityInteractionRange();
    }

    private static boolean isWeapon(ItemStack stack) {
        for (ItemAttributeModifiers.Entry entry : stack.getAttributeModifiers().modifiers()) {
            if (entry.attribute().is(Attributes.ATTACK_DAMAGE)) return true;
        }
        return false;
    }

    private CutThrough() {}
}
