// Adapted from HT's TreeChop (https://github.com/hammertater/treechop), MIT License, Copyright (c) 2020 hammertater.
// See LICENSE_TreeChop_MIT.txt in the root of this jar.
package com.chern.qualitylite.chop;

import com.chern.qualitylite.TreeChop;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Stream;

/** What a chopped log remembers: the block it was, how it was cut and how many chops it has taken. */
public class ChoppedLogEntity extends BlockEntity {
    private BlockState originalState = Blocks.OAK_LOG.defaultBlockState();
    private ChoppedLogShape shape = ChoppedLogShape.PILLAR_Y;
    private int chops = 1;

    public ChoppedLogEntity(BlockPos pos, BlockState state) {
        super(QLBlocks.CHOPPED_LOG_ENTITY.get(), pos, state);
    }

    public BlockState getOriginalState() { return originalState; }

    public ChoppedLogShape getShape() { return shape; }

    public int getChops() { return chops; }

    /** Edge of the box that is left, in sixteenths: 8 untouched, 1 after the last chop. */
    public int getRadius() {
        return Math.max(ChoppedLogShape.MAX_RADIUS - chops, 1);
    }

    /** The block was just made from a log. */
    public void init(BlockState original, ChoppedLogShape shape, int chops) {
        this.originalState = original;
        this.shape = shape;
        this.chops = chops;
        sync();
    }

    public void addChop() {
        chops = Math.min(chops + 1, ChoppedLogBlock.MAX_CHOPS);
        sync();
    }

    private void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("OriginalState", NbtUtils.writeBlockState(originalState));
        tag.putInt("Chops", chops);
        tag.putInt("Shape", shape.ordinal());
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int hash = Objects.hash(originalState, shape, chops);
        originalState = tag.contains("OriginalState", 10)
                ? NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("OriginalState"))
                : Blocks.OAK_LOG.defaultBlockState();
        chops = Math.max(1, Math.min(tag.getInt("Chops"), ChoppedLogBlock.MAX_CHOPS));
        ChoppedLogShape[] shapes = ChoppedLogShape.values();
        shape = shapes[Math.floorMod(tag.getInt("Shape"), shapes.length)];
        if (hash != Objects.hash(originalState, shape, chops)) rerenderNeighborhood();
    }

    @NotNull
    @Override
    public CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Client only: build the model data for the chunk renderer. */
    @NotNull
    @Override
    public ModelData getModelData() {
        return com.chern.qualitylite.client.ChoppedLogModel.modelData(this);
    }

    /** Client only: the chunk has to be rebuilt, and the model data asked for again. */
    public void rerender() {
        if (level != null && level.isClientSide()) {
            com.chern.qualitylite.client.ChopClient.rerender(worldPosition, getBlockState());
            requestModelDataUpdate();
        }
    }

    private void rerenderNeighborhood() {
        if (level != null && level.isClientSide()) {
            rerender();
            for (Direction dir : Direction.values()) {
                if (level.getBlockEntity(worldPosition.relative(dir)) instanceof ChoppedLogEntity neighbor) neighbor.rerender();
            }
        }
    }

    /** Sides that are closed by a neighbouring full log: their bark is not drawn, the cut texture is. */
    public Stream<Direction> streamSolidSides(BlockGetter level, BlockPos pos) {
        return Arrays.stream(Direction.values())
                .filter(direction -> !shape.isSideOpen(direction))
                .filter(direction -> {
                    BlockPos neighborPos = pos.relative(direction);
                    BlockState neighbor = level.getBlockState(neighborPos);
                    return TreeChop.isLog(neighbor) && neighbor.isCollisionShapeFullBlock(level, neighborPos);
                });
    }

    public VoxelShape getOcclusionShape(BlockGetter level, BlockPos pos) {
        return Shapes.or(Shapes.empty(),
                streamSolidSides(level, pos).map(ChoppedLogShape::faceSlab).toArray(VoxelShape[]::new));
    }
}
