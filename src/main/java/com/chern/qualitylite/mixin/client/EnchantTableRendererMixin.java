package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.magic.TableItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.EnchantmentTableBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The item that lies on the table floats above its book, pieces of lapis lazuli go round it. */
@Mixin(EnchantTableRenderer.class)
public abstract class EnchantTableRendererMixin {
    @Inject(method = "render(Lnet/minecraft/world/level/block/entity/EnchantmentTableBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("TAIL"))
    private void ql$items(EnchantmentTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (!QLConfig.magicHover || table.getLevel() == null) return;
        TableItems items = (TableItems) (Object) table;
        ItemStack item = items.ql$get(0), lapis = items.ql$get(1);
        if (item.isEmpty() && lapis.isEmpty()) return;
        float time = table.time + partialTick;
        int above = LevelRenderer.getLightColor(table.getLevel(), table.getBlockPos().above());
        float bob = Mth.sin(time * 0.08F) * 0.04F;
        // the item in the middle above the book, turning slowly
        if (!item.isEmpty()) ql$draw(table, item, 0.5F, 1.25F + bob, 0.5F, time * 2F, 0.9F, pose, buffers, above);
        // and up to three pieces of lapis lazuli going round it
        int pieces = lapis.isEmpty() ? 0 : Math.min(3, lapis.getCount());
        for (int i = 0; i < pieces; i++) {
            float angle = time * 3F + i * 360F / pieces;
            float rad = angle * Mth.DEG_TO_RAD;
            ql$draw(table, lapis, 0.5F + Mth.cos(rad) * 0.45F, 1.31F + Mth.sin(time * 0.1F + i * 2.1F) * 0.05F,
                    0.5F + Mth.sin(rad) * 0.45F, 90F - angle, 0.45F, pose, buffers, above);
        }
    }

    private static void ql$draw(EnchantmentTableBlockEntity table, ItemStack stack, float x, float y, float z, float yaw, float scale,
                                PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, table.getLevel(), 0);
        pose.popPose();
    }
}
