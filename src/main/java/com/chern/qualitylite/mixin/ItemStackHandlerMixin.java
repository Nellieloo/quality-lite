package com.chern.qualitylite.mixin;

import com.chern.qualitylite.StackSizes;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Item handlers (barrels, modded machines...) report 64 per slot by default. */
@Mixin(ItemStackHandler.class)
public abstract class ItemStackHandlerMixin {
    @Inject(method = "getSlotLimit", at = @At("RETURN"), cancellable = true)
    private void ql$slotLimit(int slot, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() == 64) {
            cir.setReturnValue(StackSizes.containerLimit());
        }
    }
}
