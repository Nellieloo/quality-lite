package com.chern.qualitylite.mixin;

import com.chern.qualitylite.magic.TableItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;

/** The enchanting table remembers the item and the lapis lazuli left in it (idea of Easy Magic). */
@Mixin(EnchantingTableBlockEntity.class)
public abstract class EnchantTableBlockEntityMixin extends BlockEntity implements TableItems {
    @Unique private final NonNullList<ItemStack> ql$items = NonNullList.withSize(2, ItemStack.EMPTY);

    private EnchantTableBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public ItemStack ql$get(int slot) {
        return ql$items.get(slot);
    }

    @Override
    public void ql$take(Container into) {
        boolean any = false;
        for (int i = 0; i < 2; i++) {
            ItemStack stack = ql$items.get(i);
            if (stack.isEmpty()) continue;
            any = true;
            ql$items.set(i, ItemStack.EMPTY);
            into.setItem(i, stack);
        }
        if (any) ql$sync();
    }

    @Override
    public void ql$put(Container from) {
        boolean any = false;
        for (int i = 0; i < 2; i++) {
            ItemStack stack = from.removeItemNoUpdate(i);
            if (!stack.isEmpty() || !ql$items.get(i).isEmpty()) any = true;
            ql$items.set(i, stack);
        }
        if (any) ql$sync();
    }

    @Unique
    private void ql$sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void ql$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        ContainerHelper.saveAllItems(tag, ql$items, registries);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void ql$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        Collections.fill(ql$items, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, ql$items, registries);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The table is gone (broken, blown up): the items drop. They stay when the chunk is only unloaded. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level == null || level.isClientSide) return;
        ChunkAccess chunk = level.getChunkSource().getChunkNow(worldPosition.getX() >> 4, worldPosition.getZ() >> 4);
        if (chunk != null && !(chunk.getBlockState(worldPosition).getBlock() instanceof EnchantingTableBlock)) {
            Containers.dropContents(level, worldPosition, ql$items);
            Collections.fill(ql$items, ItemStack.EMPTY);
        }
    }
}
