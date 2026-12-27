package com.chern.qualitylite.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NBT stores the count in a signed byte (max 127). Larger counts are written to an extra int tag
 * "BigCount"; the byte keeps 127 so the stack stays readable (as a smaller one) without the mod.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Shadow
    private int count;

    @Inject(method = "save", at = @At("RETURN"))
    private void ql$saveBigCount(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        if (this.count > Byte.MAX_VALUE) {
            tag.putByte("Count", Byte.MAX_VALUE);
            tag.putInt("BigCount", this.count);
        }
    }

    @Inject(method = "<init>(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void ql$loadBigCount(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("BigCount", 3)) {
            this.count = tag.getInt("BigCount");
        }
    }
}
