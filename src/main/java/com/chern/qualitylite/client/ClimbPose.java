package com.chern.qualitylite.client;

import com.chern.qualitylite.Climb;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** The poses of hanging on a ledge and of pulling up. */
public final class ClimbPose {
    public static void apply(HumanoidModel<?> model, Player player, float age) {
        ClimbClient.View view = ClimbClient.view(player, age - Mth.floor(age));
        if (view == null) return;
        float sway = Mth.cos(age * 0.09F) * 0.05F;
        model.head.yRot = Mth.clamp(model.head.yRot, -1.3F, 1.3F);
        if (view.state() == Climb.UP) {
            float t = Mth.clamp(view.age() / 10F, 0F, 1F);
            float reach = t < 0.3F ? 1F - 11F * (t - 0.3F) * (t - 0.3F) : 1F - (t - 0.3F) / 0.7F;
            arm(model.rightArm, -2.9F * reach, 0.05F);
            arm(model.leftArm, -2.9F * reach, -0.05F);
            model.rightLeg.xRot = -0.9F * reach;
            model.leftLeg.xRot = -0.3F * reach;
        } else if (view.side() == 0) {
            // both hands on the edge; they work along it while the player moves
            float step = Mth.sin((float) (player.getX() + player.getZ()) * 7F) * 0.25F;
            arm(model.rightArm, -2.75F, -0.15F - step - sway);
            arm(model.leftArm, -2.75F, 0.15F - step + sway);
            leg(model.rightLeg, sway, 0.04F);
            leg(model.leftLeg, -sway, -0.04F);
        } else if (view.side() > 0) {
            // turned to the right: the wall is on the left, one hand holds on
            arm(model.leftArm, 0F, -1.85F);
            arm(model.rightArm, 0F, 0.3F + sway);
            leg(model.leftLeg, sway, -0.26F);
            leg(model.rightLeg, -sway, -0.42F);
        } else {
            arm(model.rightArm, 0F, 1.85F);
            arm(model.leftArm, 0F, -0.3F - sway);
            leg(model.rightLeg, sway, 0.26F);
            leg(model.leftLeg, -sway, 0.42F);
        }
        model.hat.copyFrom(model.head);
    }

    /** Leans the body over the edge while pulling up. */
    public static void rotate(Player player, PoseStack pose, float partial) {
        ClimbClient.View view = ClimbClient.view(player, partial);
        if (view == null || view.state() != Climb.UP) return;
        float t = Mth.clamp(view.age() / 10F, 0F, 1F);
        float lean = Mth.sin(t * Mth.PI) * 45F;
        pose.translate(0.0, 0.9, 0.0);
        pose.mulPose(Axis.XN.rotationDegrees(lean));
        pose.translate(0.0, -0.9, 0.0);
    }

    private static void arm(ModelPart part, float x, float z) {
        part.xRot = x;
        part.yRot = 0F;
        part.zRot = z;
    }

    private static void leg(ModelPart part, float x, float z) {
        part.xRot = x;
        part.yRot = 0F;
        part.zRot = z;
    }

    private ClimbPose() {}
}
