// Adapted from HT's TreeChop (https://github.com/hammertater/treechop), MIT License, Copyright (c) 2020 hammertater.
// See LICENSE_TreeChop_MIT.txt in the root of this jar.
package com.chern.qualitylite.chop;

import com.chern.qualitylite.TreeChop;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A log that has been chopped but not felled yet. It looks like the log it was (stripped, and cut away from the open
 * sides), behaves like it (hardness, sound, burning, drops) and keeps that log in its block entity.
 */
public class ChoppedLogBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** A log takes this many chops before it has nothing left to give. */
    public static final int MAX_CHOPS = 7;

    public ChoppedLogBlock(BlockBehaviour.Properties properties) {
        super(properties.dynamicShape().isViewBlocking((state, level, pos) -> false));
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new ChoppedLogEntity(pos, state);
    }

    // ---- placement ---------------------------------------------------------------------------------

    /** Open sides are the ones that do not touch another log (below: air or leaves). */
    public static ChoppedLogShape placementShape(Level level, BlockPos pos) {
        int open = 0;
        for (Direction side : Direction.values()) {
            BlockPos n = pos.relative(side);
            boolean isOpen = side == Direction.DOWN
                    ? level.isEmptyBlock(n) || TreeChop.isLeavesBlock(level.getBlockState(n))
                    : !TreeChop.isLog(level.getBlockState(n));
            if (isOpen) open |= ChoppedLogShape.bit(side);
        }
        return ChoppedLogShape.forOpenSides(open);
    }

    /** Waterlogged when it sits between at least two water sources, so a trunk standing in a pond does not leave holes. */
    public static boolean shouldWaterlog(Level level, BlockPos pos) {
        int sources = 0;
        for (Direction side : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP}) {
            if (level.getFluidState(pos.relative(side)).isSource()) sources++;
        }
        return sources >= 2;
    }

    // ---- the log it imitates -----------------------------------------------------------------------

    public BlockState imitated(BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ChoppedLogEntity entity && !(entity.getOriginalState().getBlock() instanceof ChoppedLogBlock)) {
            return entity.getOriginalState();
        }
        return Blocks.OAK_LOG.defaultBlockState();
    }

    @Override
    public float getDestroyProgress(@NotNull BlockState state, @NotNull Player player, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return (float) Math.min(0.35, imitated(level, pos).getDestroyProgress(player, level, pos));
    }

    @Override
    public float getFriction(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return imitated(level, pos).getFriction(level, pos, entity);
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return imitated(level, pos).getExplosionResistance(level, pos, explosion);
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return imitated(level, pos).getLightEmission(level, pos);
    }

    @Override
    public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        return imitated(level, pos).canHarvestBlock(level, pos, player);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return imitated(level, pos).getCloneItemStack(target, level, pos, player);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        BlockState original = imitated(level, pos);
        return original.getBlock().getCloneItemStack(level, pos, original);
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return imitated(level, pos).isFlammable(level, pos, face);
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return imitated(level, pos).getFlammability(level, pos, face);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return imitated(level, pos).getFireSpreadSpeed(level, pos, face);
    }

    @Override
    public boolean isFireSource(BlockState state, LevelReader level, BlockPos pos, Direction side) {
        return imitated(level, pos).isFireSource(level, pos, side);
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return imitated(level, pos).getSoundType(level, pos, entity);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return imitated(level, pos).canEntityDestroy(level, pos, entity);
    }

    // ---- shape -------------------------------------------------------------------------------------

    @NotNull
    @Override
    public VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        if (level.getBlockEntity(pos) instanceof ChoppedLogEntity entity) {
            AABB box = entity.getShape().getBoundingBox(entity.getRadius());
            final double scale = 1.0 / 16.0;
            return Shapes.box(box.minX * scale, box.minY * scale, box.minZ * scale, box.maxX * scale, box.maxY * scale, box.maxZ * scale);
        }
        return Shapes.block();
    }

    @NotNull
    @Override
    public VoxelShape getOcclusionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ChoppedLogEntity entity && entity.getOriginalState().isSolidRender(level, pos)) {
            return entity.getOcclusionShape(level, pos);
        }
        return Shapes.empty();
    }

    @Override
    public boolean useShapeForLightOcclusion(@NotNull BlockState state) {
        return false;
    }

    // ---- water, neighbours -------------------------------------------------------------------------

    @NotNull
    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @NotNull
    @Override
    public BlockState updateShape(BlockState state, @NotNull Direction side, @NotNull BlockState neighborState,
                                  @NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (level.getBlockEntity(pos) instanceof ChoppedLogEntity entity) entity.rerender();
        return super.updateShape(state, side, neighborState, level, pos, neighborPos);
    }

    /** What a chopped log drops when it is broken: whatever the log it was would drop. */
    @NotNull
    @Override
    public List<ItemStack> getDrops(@NotNull BlockState state, @NotNull LootParams.Builder builder) {
        List<ItemStack> stacks = new ArrayList<>(super.getDrops(state, builder));
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ChoppedLogEntity entity) {
            ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
            Entity player = builder.getOptionalParameter(LootContextParams.THIS_ENTITY);
            stacks.addAll(Block.getDrops(entity.getOriginalState(), builder.getLevel(), entity.getBlockPos(), entity, player,
                    tool == null ? ItemStack.EMPTY : tool));
        }
        return stacks;
    }
}
