package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Realistic Nametag: the name over an entity is not drawn while a block is between it and the camera. Idea of the mod of that name. */
public final class RealisticNametag {
    public static boolean hidden(Entity entity) {
        if (!QLConfig.realisticNametag) return false;
        Minecraft mc = Minecraft.getInstance();
        Entity camera = mc.getCameraEntity();
        if (mc.level == null || camera == null || entity == camera || entity.getVehicle() == camera) return false;
        if (!QLConfig.nametagSpectator && mc.player != null && mc.player.isSpectator()) return false;
        Vec3 from = mc.gameRenderer.getMainCamera().getPosition();
        // the name is seen when the line to its place or to the middle of the entity is free
        Vec3 tag = new Vec3(entity.getX(), entity.getY() + entity.getBbHeight() + 0.5, entity.getZ());
        Vec3 body = new Vec3(entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ());
        return blocked(mc, from, tag, camera) && blocked(mc, from, body, camera);
    }

    private static boolean blocked(Minecraft mc, Vec3 from, Vec3 to, Entity camera) {
        return mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, camera)).getType() == HitResult.Type.BLOCK;
    }

    private RealisticNametag() {}
}
