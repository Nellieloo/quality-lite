package com.chern.qualitylite.mixin;

import com.chern.qualitylite.StackSizes;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every stack-size query (Item and ItemStack, Forge's IForgeItem included) ends up here. */
@Mixin(Item.class)
public abstract class ItemMixin {
    /** (epoch << 32) | size, written in one go so another thread never sees a half-updated pair. */
    @Unique
    private long ql$cache;

    @Inject(method = "getMaxStackSize", at = @At("RETURN"), cancellable = true)
    private void ql$maxStackSize(CallbackInfoReturnable<Integer> cir) {
        int epoch = StackSizes.epoch;
        if (epoch == 0) return;                                  // config not loaded yet
        long cached = ql$cache;
        if ((int) (cached >>> 32) != epoch) {
            int size = StackSizes.resolve((Item) (Object) this, cir.getReturnValueI());
            ql$cache = cached = ((long) epoch << 32) | (size & 0xFFFFFFFFL);
        }
        cir.setReturnValue((int) cached);
    }
}
