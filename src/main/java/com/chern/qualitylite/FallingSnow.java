package com.chern.qualitylite;

import com.chern.qualitylite.QLConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Falling Snow: a snow layer that loses its support falls (as sand does) instead of breaking. The block update that would
 * have broken it only leaves a note here (see SnowLayerBlockMixin); two ticks later the layer falls if it is still unsupported.
 */
public final class FallingSnow {
    private static final class Note {
        final ResourceKey<Level> dimension;
        final BlockPos pos;
        int ticks = 2;

        Note(ResourceKey<Level> dimension, BlockPos pos) {
            this.dimension = dimension;
            this.pos = pos;
        }
    }

    private static final List<Note> NOTES = new ArrayList<>();

    public static void note(ServerLevel level, BlockPos pos) {
        synchronized (NOTES) {
            for (Note note : NOTES) if (note.pos.equals(pos) && note.dimension == level.dimension()) return;
            NOTES.add(new Note(level.dimension(), pos.immutable()));
        }
    }

    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || NOTES.isEmpty()) return;
        List<Note> due = new ArrayList<>();
        synchronized (NOTES) {
            if (NOTES.isEmpty()) return;
            Iterator<Note> it = NOTES.iterator();
            while (it.hasNext()) {
                Note note = it.next();
                if (--note.ticks > 0) continue;
                it.remove();
                due.add(note);
            }
        }
        // the layers fall outside the loop: letting one fall updates its neighbours, and that may add notes to the list
        for (Note note : due) {
            ServerLevel level = event.getServer().getLevel(note.dimension);
            if (level == null || !level.hasChunkAt(note.pos)) continue;
            BlockState state = level.getBlockState(note.pos);
            if (state.is(Blocks.SNOW) && !state.canSurvive(level, note.pos)) FallingBlockEntity.fall(level, note.pos, state);
        }
    }

    /**
     * A falling snow layer has landed at {@code pos}: if there is snow there already, the layers are added up (a full block is the most
     * one cell holds, the rest lies on top of it).
     *
     * @return true when the layer was merged (the entity is gone then), false when the landing is left to the game
     */
    public static boolean land(FallingBlockEntity entity, BlockState falling, ServerLevel level, BlockPos pos) {
        if (QLConfig.fallingSnowEffects) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, entity.getX(), entity.getY() + 0.125 * falling.getValue(SnowLayerBlock.LAYERS), entity.getZ(),
                    20, 0.35, 0.1, 0.35, 0.03);
            level.playSound(null, pos, SoundEvents.SNOW_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
        }
        BlockState there = level.getBlockState(pos);
        if (!there.is(Blocks.SNOW)) return false;
        int total = there.getValue(SnowLayerBlock.LAYERS) + falling.getValue(SnowLayerBlock.LAYERS);
        level.setBlock(pos, there.setValue(SnowLayerBlock.LAYERS, Math.min(total, 8)), 3);
        int rest = total - 8;
        if (rest > 0) {
            BlockPos above = pos.above();
            if (level.getBlockState(above).isAir()) {
                level.setBlock(above, falling.setValue(SnowLayerBlock.LAYERS, rest), 3);
            } else {
                Block.popResource(level, pos, new ItemStack(Items.SNOWBALL, rest));
            }
        }
        entity.discard();
        return true;
    }

    private FallingSnow() {}
}
