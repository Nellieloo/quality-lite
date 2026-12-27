package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.rpo.PackOverrides;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Coerce;

/** When the packs fail to load, vanilla turns them all off: the default packs are turned on instead (a few times per session). */
@Mixin(Minecraft.class)
public abstract class RpoMinecraftMixin {
    @Shadow @Final private PackRepository resourcePackRepository;

    @Inject(method = "clearResourcePacksOnError",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/PackRepository;setSelected(Ljava/util/Collection;)V", shift = At.Shift.AFTER))
    private void ql$defaultPacks(Throwable error, Component message, @Coerce Object cookie, CallbackInfo ci) {
        resourcePackRepository.setSelected(PackOverrides.getDefaultResourcePacks(true));
    }
}
