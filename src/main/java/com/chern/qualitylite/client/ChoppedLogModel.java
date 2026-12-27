// Adapted from HT's TreeChop (https://github.com/hammertater/treechop), MIT License, Copyright (c) 2020 hammertater.
// See LICENSE_TreeChop_MIT.txt in the root of this jar.
package com.chern.qualitylite.client;

import com.chern.qualitylite.TreeChop;
import com.chern.qualitylite.chop.ChoppedLogEntity;
import com.chern.qualitylite.chop.ChoppedLogShape;
import com.chern.qualitylite.chop.QLBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The model of a chopped log, made on the fly: the quads of the (stripped) log it was, cut down to what is left of it.
 * A closed side next to another full log also draws that log's cut face, so the trunk shows no bark where it was chopped.
 */
public class ChoppedLogModel implements IDynamicBakedModel {
    private static final ModelProperty<Map<Direction, BlockState>> STRIPPED_NEIGHBORS = new ModelProperty<>();
    private static final ModelProperty<BlockState> STRIPPED_STATE = new ModelProperty<>();
    private static final ModelProperty<Integer> RADIUS = new ModelProperty<>();
    private static final ModelProperty<ChoppedLogShape> SHAPE = new ModelProperty<>();

    private static final Direction[] SIDES = {Direction.UP, Direction.DOWN, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, null};
    private static TextureAtlasSprite defaultSprite;
    /** The model data the game looked up last (see ModelDataManagerMixin): the cracks of the block being broken are drawn right after it. */
    private static volatile ModelData lastLookup;

    public static void remember(ModelData data) {
        lastLookup = data;
    }

    /** Swaps the (empty) models of the block for this one. */
    public static void replaceModels(ModelEvent.ModifyBakingResult event) {
        ModelResourceLocation oakLog = BlockModelShaper.stateToModelLocation(Blocks.OAK_LOG.defaultBlockState());
        BakedModel oak = event.getModels().get(oakLog);
        if (oak != null) defaultSprite = oak.getParticleIcon();
        for (BlockState state : QLBlocks.CHOPPED_LOG.get().getStateDefinition().getPossibleStates()) {
            event.getModels().put(BlockModelShaper.stateToModelLocation(state), new ChoppedLogModel());
        }
    }

    // ---- data from the block entity ----------------------------------------------------------------

    /** The log as it looks stripped (what the cut shows). Logs that cannot be stripped keep their own look. */
    private static BlockState stripped(BlockState state) {
        BlockState result = AxeItem.getAxeStrippingState(state);
        return result != null ? result : state;
    }

    public static ModelData modelData(ChoppedLogEntity entity) {
        BlockAndTintGetter level = entity.getLevel();
        BlockPos pos = entity.getBlockPos();
        BlockState original = entity.getOriginalState();
        Map<Direction, BlockState> neighbors = new EnumMap<>(Direction.class);
        if (level != null && original.isSolidRender(level, pos)) {
            entity.streamSolidSides(level, pos).forEach(side -> neighbors.put(side, stripped(level.getBlockState(pos.relative(side)))));
        }
        return ModelData.builder()
                .with(STRIPPED_NEIGHBORS, neighbors)
                .with(STRIPPED_STATE, stripped(original))
                .with(RADIUS, entity.getRadius())
                .with(SHAPE, entity.getShape())
                .build();
    }

    // ---- the model ---------------------------------------------------------------------------------

    private static BakedModel modelOf(BlockState state) {
        return Minecraft.getInstance().getModelManager().getModel(BlockModelShaper.stateToModelLocation(state));
    }

    @NotNull
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource random,
                                    @NotNull ModelData data, @Nullable RenderType renderType) {
        if (side != null) return Collections.emptyList();
        // Some mods (Flerovium draws the breaking cracks with its own model wrapper) ask through the old getQuads that carries no model
        // data, and the cracks would be drawn on the whole cell. The cracks are the only drawing with no render type, and the game has
        // just looked the data of the block up, so the data of that lookup is used.
        if (data.get(SHAPE) == null && renderType == null) {
            ModelData last = lastLookup;
            if (last != null && last.get(SHAPE) != null) data = last;
        }
        BlockState strippedState = or(data.get(STRIPPED_STATE), Blocks.STRIPPED_OAK_LOG.defaultBlockState());
        Map<Direction, BlockState> neighbors = or(data.get(STRIPPED_NEIGHBORS), Collections.emptyMap());
        ChoppedLogShape shape = or(data.get(SHAPE), ChoppedLogShape.PILLAR_Y);
        int radius = or(data.get(RADIUS), 8);

        AABB box = shape.getBoundingBox(radius);
        Vector3d mins = new Vector3d(box.minX, box.minY, box.minZ);
        Vector3d maxes = new Vector3d(box.maxX, box.maxY, box.maxZ);

        List<BakedQuad> quads = new ArrayList<>();
        BakedModel model = modelOf(strippedState);
        for (Direction direction : SIDES) {
            for (BakedQuad quad : model.getQuads(strippedState, direction, random)) quads.add(ModelUtil.trimQuad(quad, mins, maxes));
        }
        // the cut faces of the neighbours lie on the border of the cell; the breaking cracks (drawn with no render type) must
        // not land on them, they would hang in the air next to the thin log
        if (renderType != null) neighbors.forEach((closed, neighborState) -> {
            Vector3d shift = new Vector3d(closed.getStepX() * 16, closed.getStepY() * 16, closed.getStepZ() * 16);
            for (BakedQuad quad : modelOf(neighborState).getQuads(neighborState, closed.getOpposite(), random)) {
                quads.add(ModelUtil.translateQuad(quad, shift));
            }
        });
        return quads;
    }

    @NotNull
    @Override
    public ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand, @NotNull ModelData data) {
        return ChunkRenderTypeSet.of(RenderType.cutout());
    }

    @NotNull
    @Override
    public TextureAtlasSprite getParticleIcon(@NotNull ModelData data) {
        BlockState state = or(data.get(STRIPPED_STATE), Blocks.STRIPPED_OAK_LOG.defaultBlockState());
        return modelOf(state).getParticleIcon();
    }

    @SuppressWarnings("deprecation")
    @NotNull
    @Override
    public TextureAtlasSprite getParticleIcon() {
        return defaultSprite;
    }

    @Override
    public boolean useAmbientOcclusion() { return true; }

    @Override
    public boolean isGui3d() { return false; }

    @Override
    public boolean usesBlockLight() { return true; }

    @Override
    public boolean isCustomRenderer() { return false; }

    @SuppressWarnings("deprecation")
    @NotNull
    @Override
    public ItemTransforms getTransforms() { return ItemTransforms.NO_TRANSFORMS; }

    @NotNull
    @Override
    public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }

    private static <T> T or(T value, T fallback) {
        return value != null ? value : fallback;
    }
}
