package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLItemCache;
import com.chern.qualitylite.StackSizes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Shadow
    public abstract Item getItem();

    /** Every stack-size query on a stack ends up here (NeoForge's IItemExtension#getMaxStackSize included). */
    @Inject(method = "getMaxStackSize", at = @At("RETURN"), cancellable = true)
    private void ql$maxStackSize(CallbackInfoReturnable<Integer> cir) {
        int epoch = StackSizes.epoch;
        if (epoch == 0) return;                                  // config not loaded yet
        Item item = getItem();
        int current = cir.getReturnValueI();
        if (current != item.getDefaultMaxStackSize()) return;    // this very stack carries its own max_stack_size
        QLItemCache cache = (QLItemCache) (Object) item;
        long cached = cache.ql$getCache();
        if ((int) (cached >>> 32) != epoch) {
            int size = StackSizes.resolve(item, current);
            cached = ((long) epoch << 32) | (size & 0xFFFFFFFFL);
            cache.ql$setCache(cached);
        }
        cir.setReturnValue((int) cached);
    }

    /**
     * The "count" field of ItemStack.CODEC (used for every NBT save of inventories, chests...) is limited to
     * 1..99. The constant lives in the codec lambda; the number is that of the NeoForge 21.1.x build.
     */
    @ModifyArg(method = "lambda$static$3", index = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ExtraCodecs;intRange(II)Lcom/mojang/serialization/Codec;"))
    private static int ql$countLimit(int vanilla) {
        // the argument, not the constant itself: KubeJS replaces that constant and has to find it
        return vanilla == 99 ? StackSizes.containerLimit() : vanilla;
    }
}
