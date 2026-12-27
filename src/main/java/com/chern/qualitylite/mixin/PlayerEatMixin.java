package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Always Eat (off by default): a full hunger bar no longer stops you from eating. */
@Mixin(Player.class)
public abstract class PlayerEatMixin {
    @Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
    private void ql$alwaysEat(boolean canAlwaysEat, CallbackInfoReturnable<Boolean> cir) {
        if (QLConfig.alwaysEat) cir.setReturnValue(true);
    }
}
