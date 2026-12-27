package com.chern.qualitylite.mixin;

import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A bundle item weighs 64 / maxStackSize, which rounds to 0 above 64 and would make bundles infinite. */
@Mixin(BundleItem.class)
public abstract class BundleItemMixin {
    @Inject(method = "getWeight", at = @At("RETURN"), cancellable = true)
    private static void ql$minWeight(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() < 1) {
            cir.setReturnValue(1);
        }
    }
}
