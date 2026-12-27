package com.chern.qualitylite.compat;

import com.chern.qualitylite.QualityLite;
import com.chern.qualitylite.client.ClientChop;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Adds the size of the tree and the chops it still needs to the Jade tooltip of a log. */
public enum JadeChopProvider implements IBlockComponentProvider {
    INSTANCE;

    public static final ResourceLocation SHOW_TREE_BLOCKS = ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, "show_tree_blocks");
    public static final ResourceLocation SHOW_CHOPS_LEFT = ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, "show_chops_left");
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, "chop");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        ClientChop.Info info = ClientChop.info(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState(), accessor.getPlayer());
        if (info == null) return;
        if (config.get(SHOW_TREE_BLOCKS)) {
            tooltip.add(Component.translatable("qualitylite.jade.tree_blocks", info.logs()));
        }
        if (config.get(SHOW_CHOPS_LEFT)) {
            int left = Math.max(0, info.needed() - info.done());
            boolean showLeft = com.chern.qualitylite.QLConfig.chopJadeLeft, showProgress = com.chern.qualitylite.QLConfig.chopJadeProgress;
            if (showLeft && showProgress) {
                tooltip.add(Component.translatable("qualitylite.jade.chops_both", left, info.done(), info.needed()));
            } else if (showLeft) {
                tooltip.add(Component.translatable("qualitylite.jade.chops_left", left));
            } else if (showProgress) {
                tooltip.add(Component.translatable("qualitylite.jade.chops", info.done(), info.needed()));
            }
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
