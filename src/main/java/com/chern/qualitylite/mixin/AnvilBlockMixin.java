package com.chern.qualitylite.mixin;

import com.chern.qualitylite.anvil.AnvilEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** Anvils get a block entity that remembers the items left in them. */
@Mixin(AnvilBlock.class)
public abstract class AnvilBlockMixin implements EntityBlock {
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AnvilEntity(pos, state);
    }
}
