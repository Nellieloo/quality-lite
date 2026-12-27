package com.chern.qualitylite;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.BonemealEvent;
import net.minecraftforge.eventbus.api.Event;

/**
 * Universal Bone Meal: bone meal on plants the game leaves out. Cactus and sugar cane grow one block taller, nether wart ages a
 * step, chorus flowers grow and branch. The growing is written from scratch, only the idea is from the original mod.
 */
public final class UniversalBoneMeal {
    public static void onBonemeal(BonemealEvent event) {
        if (!QLConfig.boneMealEnabled || event.getLevel().isClientSide) return;
        if (grow(event.getLevel(), event.getPos(), event.getBlock())) event.setResult(Event.Result.ALLOW);
    }

    /** True when something grew, which is when the bone meal is used up. */
    private static boolean grow(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (QLConfig.boneMealPlants.contains(BuiltInRegistries.BLOCK.getKey(block))) return growUp(level, pos, block);
        if (QLConfig.boneMealWart && block instanceof NetherWartBlock) {
            int age = state.getValue(NetherWartBlock.AGE);
            if (age >= 3) return false;
            level.setBlock(pos, state.setValue(NetherWartBlock.AGE, age + 1), Block.UPDATE_CLIENTS);
            return true;
        }
        if (QLConfig.boneMealChorus) {
            if (block instanceof ChorusFlowerBlock) return growChorus(level, pos);
            if (state.is(Blocks.CHORUS_PLANT)) {
                BlockPos top = pos;
                while (level.getBlockState(top.above()).is(Blocks.CHORUS_PLANT)) top = top.above();
                BlockPos above = top.above();
                return level.getBlockState(above).getBlock() instanceof ChorusFlowerBlock && growChorus(level, above);
            }
        }
        return false;
    }

    /** The plant gets one more block on top, until it is max_stack_height tall. */
    private static boolean growUp(Level level, BlockPos pos, Block block) {
        BlockPos top = pos;
        while (level.getBlockState(top.above()).is(block)) top = top.above();
        int height = 1;
        for (BlockPos p = top.below(); level.getBlockState(p).is(block); p = p.below()) height++;
        BlockPos next = top.above();
        if (height >= QLConfig.boneMealHeight || !level.isEmptyBlock(next)) return false;
        BlockState grown = block.defaultBlockState();
        if (!grown.canSurvive(level, next)) return false;
        level.setBlockAndUpdate(next, grown);
        return true;
    }

    /** The flower does what it does on its own random ticks; they come until it has grown or branched. */
    private static boolean growChorus(Level level, BlockPos pos) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return false;
        BlockState before = level.getBlockState(pos);
        if (before.getValue(ChorusFlowerBlock.AGE) >= 5) return false;
        for (int i = 0; i < 40; i++) {
            BlockState now = level.getBlockState(pos);
            if (now != before) return true;
            now.randomTick(server, pos, level.random);
        }
        return level.getBlockState(pos) != before;
    }

    private UniversalBoneMeal() {}
}
