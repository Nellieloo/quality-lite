package com.chern.qualitylite.client;

import com.chern.qualitylite.anvil.AnvilEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;

/**
 * The items left on an anvil lie flat on its top, as in Easy Anvils: small, on the quarters of the long side, the first one on
 * the left and the second one on the right of whoever looks at them, both upright for that viewer.
 */
public class AnvilRenderer implements BlockEntityRenderer<AnvilEntity> {
    public AnvilRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(AnvilEntity anvil, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (anvil.getLevel() == null) return;
        ItemStack first = anvil.get(0), second = anvil.get(1);
        if (first.isEmpty() && second.isEmpty()) return;
        boolean alongX = anvil.getBlockState().hasProperty(AnvilBlock.FACING) && anvil.getBlockState().getValue(AnvilBlock.FACING).getAxis() == Direction.Axis.X;
        int above = LevelRenderer.getLightColor(anvil.getLevel(), anvil.getBlockPos().above());
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        // is the viewer on the positive side across the long side (south of one along X, east of one along Z)?
        boolean positive = alongX ? camera.z > anvil.getBlockPos().getZ() + 0.5 : camera.x > anvil.getBlockPos().getX() + 0.5;
        float yaw = alongX ? (positive ? 0F : 180F) : (positive ? 90F : -90F);
        // where the left hand side of that viewer is, along the long side
        float left = alongX == positive ? 0.25F : 0.75F;
        draw(anvil, first, left, yaw, alongX, pose, buffers, above);
        draw(anvil, second, 1F - left, yaw, alongX, pose, buffers, above);
    }

    private static void draw(AnvilEntity anvil, ItemStack stack, float along, float yaw, boolean alongX, PoseStack pose, MultiBufferSource buffers, int light) {
        if (stack.isEmpty()) return;
        ItemRenderer items = Minecraft.getInstance().getItemRenderer();
        // only blocks stand on the anvil: a tool whose model (resource pack, other mod) calls itself three-dimensional lies flat too
        boolean block = stack.getItem() instanceof net.minecraft.world.item.BlockItem
                && items.getModel(stack, anvil.getLevel(), null, 0).isGui3d();
        pose.pushPose();
        pose.translate(alongX ? along : 0.5, block ? 1.1 : 1.0125, alongX ? 0.5 : along);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        if (!block) pose.mulPose(Axis.XP.rotationDegrees(-90F));
        pose.scale(0.375F, 0.375F, 0.375F);
        items.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, anvil.getLevel(), 0);
        pose.popPose();
    }
}
