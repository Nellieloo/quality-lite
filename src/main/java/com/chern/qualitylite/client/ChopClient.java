package com.chern.qualitylite.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Client calls made from common classes (kept apart so a dedicated server never loads the client classes). */
public final class ChopClient {
    public static void rerender(BlockPos pos, BlockState state) {
        Minecraft.getInstance().levelRenderer.setBlockDirty(pos, Blocks.AIR.defaultBlockState(), state);
    }

    private ChopClient() {}
}
