package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import net.minecraft.server.players.SleepStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Smooth sleep: the night is never skipped at once (see WorldRules). */
@Mixin(SleepStatus.class)
public abstract class SleepStatusMixin {
    @Inject(method = "areEnoughSleeping", at = @At("HEAD"), cancellable = true)
    private void ql$smooth(int percentage, CallbackInfoReturnable<Boolean> cir) {
        if (QLConfig.smoothSleep) cir.setReturnValue(false);
    }
}
