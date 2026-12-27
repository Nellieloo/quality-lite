package com.chern.qualitylite;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shift + right click with a name tag renames it without an anvil (server side). */
public final class NameTags {
    public static void handle(ServerPlayer player, int hand, String name) {
        if (!QLConfig.anvilNameTag) return;
        ItemStack stack = player.getItemInHand(hand == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!stack.is(Items.NAME_TAG)) return;
        name = name.strip();
        if (name.length() > 50) name = name.substring(0, 50);
        if (name.isEmpty()) {
            stack.remove(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
        } else {
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal(name));
        }
        player.inventoryMenu.broadcastChanges();
    }

    private NameTags() {}
}
