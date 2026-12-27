package com.chern.qualitylite.client;

import com.chern.qualitylite.QLNet;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** The enchantments of the offers of the enchanting table, as the server sent them. */
public final class ClientMagic {
    private static int container = -1;
    private static List<List<QLNet.HintLine>> offers = List.of();

    public static void received(int containerId, List<List<QLNet.HintLine>> lists) {
        container = containerId;
        offers = lists;
    }

    public static List<Component> lines(int containerId, int slot) {
        List<Component> result = new ArrayList<>();
        if (containerId != container || slot >= offers.size() || Minecraft.getInstance().level == null) return result;
        for (QLNet.HintLine line : offers.get(slot)) {
            Component name = Minecraft.getInstance().level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolder(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, net.minecraft.resources.ResourceLocation.parse(line.id()))).map(h -> net.minecraft.world.item.enchantment.Enchantment.getFullname(h, line.level())).orElse(null);
            if (name != null) result.add(name.copy().withStyle(ChatFormatting.GRAY));
        }
        return result;
    }

    private ClientMagic() {}
}
