package com.chern.qualitylite.anvil;

import com.chern.qualitylite.chop.QLBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.Collections;

/** What lies on an anvil: the two items of its screen (idea of Easy Anvils). Empty while somebody has the screen open. */
public class AnvilEntity extends BlockEntity {
    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);

    public AnvilEntity(BlockPos pos, BlockState state) {
        super(QLBlocks.ANVIL_ENTITY.get(), pos, state);
    }

    public ItemStack get(int slot) {
        return items.get(slot);
    }

    /** The screen is opened: the items go to its slots. */
    public void take(Container into) {
        boolean any = false;
        for (int i = 0; i < 2; i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) continue;
            any = true;
            items.set(i, ItemStack.EMPTY);
            into.setItem(i, stack);
        }
        if (any) sync();
    }

    /** The screen is closed: the items of its slots come back. */
    public void put(Container from) {
        boolean any = false;
        for (int i = 0; i < 2; i++) {
            ItemStack stack = from.removeItemNoUpdate(i);
            if (!stack.isEmpty() || !items.get(i).isEmpty()) any = true;
            items.set(i, stack);
        }
        if (any) sync();
    }

    private void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** The block is gone (broken, blown up, fell down): the items drop. They stay when the chunk is only unloaded. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level == null || level.isClientSide) return;
        ChunkAccess chunk = level.getChunkSource().getChunkNow(worldPosition.getX() >> 4, worldPosition.getZ() >> 4);
        if (chunk != null && !(chunk.getBlockState(worldPosition).getBlock() instanceof AnvilBlock)) {
            Containers.dropContents(level, worldPosition, items);
            Collections.fill(items, ItemStack.EMPTY);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Collections.fill(items, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
