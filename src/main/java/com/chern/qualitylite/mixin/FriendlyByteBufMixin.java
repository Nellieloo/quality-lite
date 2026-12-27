package com.chern.qualitylite.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Item stacks go over the wire with a one-byte count. Both methods are replaced by the vanilla (Forge
 * 47) bodies with the count sent as a VarInt. The format does not depend on the config, so it is
 * the same on every machine that has the mod.
 */
@Mixin(FriendlyByteBuf.class)
public abstract class FriendlyByteBufMixin {
    @Inject(method = "writeItemStack", at = @At("HEAD"), cancellable = true, remap = false)
    private void ql$writeStack(ItemStack stack, boolean limitedTag, CallbackInfoReturnable<FriendlyByteBuf> cir) {
        FriendlyByteBuf buf = (FriendlyByteBuf) (Object) this;
        if (stack.isEmpty()) {
            buf.writeBoolean(false);
        } else {
            buf.writeBoolean(true);
            Item item = stack.getItem();
            buf.writeId(BuiltInRegistries.ITEM, item);
            buf.writeVarInt(stack.getCount());
            CompoundTag tag = null;
            if (item.isDamageable(stack) || item.shouldOverrideMultiplayerNbt()) {
                tag = limitedTag ? stack.getShareTag() : stack.getTag();
            }
            buf.writeNbt(tag);
        }
        cir.setReturnValue(buf);
    }

    @Inject(method = "readItem", at = @At("HEAD"), cancellable = true)
    private void ql$readStack(CallbackInfoReturnable<ItemStack> cir) {
        FriendlyByteBuf buf = (FriendlyByteBuf) (Object) this;
        if (!buf.readBoolean()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        Item item = buf.readById(BuiltInRegistries.ITEM);
        int count = buf.readVarInt();
        ItemStack stack = new ItemStack(item, count);
        stack.readShareTag(buf.readNbt());
        cir.setReturnValue(stack);
    }
}
