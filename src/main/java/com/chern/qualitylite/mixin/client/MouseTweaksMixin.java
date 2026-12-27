package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.MouseTweaks;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/** Mouse Tweaks: hooks the mouse buttons of every container screen. */
@Mixin(AbstractContainerScreen.class)
public abstract class MouseTweaksMixin {
    @Shadow protected boolean isQuickCrafting;
    @Shadow private boolean skipNextRelease;
    @Shadow @org.spongepowered.asm.mixin.Final protected Set<Slot> quickCraftSlots;

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void ql$press(double mx, double my, int button, CallbackInfoReturnable<Boolean> cir) {
        if (!MouseTweaks.active(this)) return;
        if (MouseTweaks.onPress((AbstractContainerScreen<?>) (Object) this, mx, my, button)) cir.setReturnValue(true);
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"))
    private void ql$drag(double mx, double my, int button, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
        if (!MouseTweaks.active(this)) return;
        if (MouseTweaks.onDrag((AbstractContainerScreen<?>) (Object) this, mx, my, button)) {
            // an item was picked up by dragging: drop vanilla's "spread the stack" drag and its release click
            isQuickCrafting = false;
            quickCraftSlots.clear();
            skipNextRelease = true;
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void ql$release(double mx, double my, int button, CallbackInfoReturnable<Boolean> cir) {
        if (!MouseTweaks.active(this)) return;
        if (MouseTweaks.onRelease(button)) cir.setReturnValue(true);
    }
}
