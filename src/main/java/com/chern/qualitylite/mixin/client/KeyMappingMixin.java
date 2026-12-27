package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.DefaultOptions;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The default key of a mapping is the one that options.txt of the default configs gives: the Reset buttons of the controls screen use it. */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Shadow @Final @Mutable private InputConstants.Key defaultKey;
    @Shadow @Final private String name;
    @Shadow private boolean isDown;

    /** The movement keys count while a screen is open (InvMove): the key context "in game" is not met then. */
    @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
    private void ql$movesInScreen(CallbackInfoReturnable<Boolean> cir) {
        if (com.chern.qualitylite.client.InvMove.moves((KeyMapping) (Object) this) && !com.chern.qualitylite.client.HiddenKeys.is((KeyMapping) (Object) this)) cir.setReturnValue(isDown);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void ql$defaultKey(CallbackInfo ci) {
        String key = DefaultOptions.defaultKey(name);
        if (key == null) return;
        try {
            defaultKey = InputConstants.getKey(key);
        } catch (RuntimeException ignored) {}
    }

    @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
    private void ql$hiddenDown(CallbackInfoReturnable<Boolean> cir) {
        if (com.chern.qualitylite.client.HiddenKeys.is((KeyMapping) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "consumeClick", at = @At("HEAD"), cancellable = true)
    private void ql$hiddenClick(CallbackInfoReturnable<Boolean> cir) {
        if (com.chern.qualitylite.client.HiddenKeys.is((KeyMapping) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "matches", at = @At("HEAD"), cancellable = true)
    private void ql$hiddenMatches(int keyCode, int scanCode, CallbackInfoReturnable<Boolean> cir) {
        if (com.chern.qualitylite.client.HiddenKeys.is((KeyMapping) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "matchesMouse", at = @At("HEAD"), cancellable = true)
    private void ql$hiddenMouse(int button, CallbackInfoReturnable<Boolean> cir) {
        if (com.chern.qualitylite.client.HiddenKeys.is((KeyMapping) (Object) this)) cir.setReturnValue(false);
    }
}
