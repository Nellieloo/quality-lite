package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.ClientChop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tree felling: a log that is only chopped stays in the client world. */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void ql$keepChoppedLog(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (ClientChop.keepBlock(Minecraft.getInstance(), pos)) cir.setReturnValue(false);
    }
}
