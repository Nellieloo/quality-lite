package com.chern.qualitylite.chop;

import com.chern.qualitylite.QualityLite;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The one block of the mod (it has no item: it only exists where a tree is being chopped). */
public final class QLBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, QualityLite.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, QualityLite.MOD_ID);

    public static final DeferredHolder<Block, Block> CHOPPED_LOG = BLOCKS.register("chopped_log",
            () -> new ChoppedLogBlock(BlockBehaviour.Properties.of()
                    .mapColor(state -> MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChoppedLogEntity>> CHOPPED_LOG_ENTITY = ENTITIES.register("chopped_log",
            () -> BlockEntityType.Builder.of(ChoppedLogEntity::new, CHOPPED_LOG.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.chern.qualitylite.anvil.AnvilEntity>> ANVIL_ENTITY = ENTITIES.register("anvil",
            () -> new BlockEntityType<com.chern.qualitylite.anvil.AnvilEntity>(com.chern.qualitylite.anvil.AnvilEntity::new,
                    java.util.Set.of(net.minecraft.world.level.block.Blocks.ANVIL, net.minecraft.world.level.block.Blocks.CHIPPED_ANVIL, net.minecraft.world.level.block.Blocks.DAMAGED_ANVIL), null) {
                // anvils of other mods (BetterEnd and the like) extend the vanilla one and so get this block entity too
                @Override
                public boolean isValid(net.minecraft.world.level.block.state.BlockState state) {
                    return state.getBlock() instanceof net.minecraft.world.level.block.AnvilBlock;
                }
            });

    private QLBlocks() {}
}
