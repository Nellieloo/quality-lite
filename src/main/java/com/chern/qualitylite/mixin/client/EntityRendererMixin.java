package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.RealisticNametag;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void ql$realisticNametag(Entity entity, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partialTick, CallbackInfo ci) {
        if (RealisticNametag.hidden(entity)) ci.cancel();
    }
}
