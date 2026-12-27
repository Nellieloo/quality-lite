package com.chern.qualitylite.compat;

import net.minecraft.world.level.block.Block;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Jade support: what the tree under the crosshair needs to fall. Jade finds this class on its own, it is not needed otherwise. */
@WailaPlugin
public class JadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(JadeChopProvider.INSTANCE, Block.class);
        registration.usePickedResult(com.chern.qualitylite.chop.QLBlocks.CHOPPED_LOG.get());
        registration.addConfig(JadeChopProvider.SHOW_TREE_BLOCKS, true);
        registration.addConfig(JadeChopProvider.SHOW_CHOPS_LEFT, true);
    }
}
