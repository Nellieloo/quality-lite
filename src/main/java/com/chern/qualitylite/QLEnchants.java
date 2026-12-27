package com.chern.qualitylite;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceLocation;

/** Provocation and Baiting are data-driven enchantments (data/qualitylite/enchantment); this only looks their level up. */
public final class QLEnchants {
    public static final ResourceKey<Enchantment> PROVOCATION = key("provocation");
    public static final ResourceKey<Enchantment> BAITING = key("baiting");

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, path));
    }

    public static int level(Level level, ItemStack stack, ResourceKey<Enchantment> key) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key)
                .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack)).orElse(0);
    }

    private QLEnchants() {}
}
