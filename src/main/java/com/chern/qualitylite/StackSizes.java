package com.chern.qualitylite;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;

/** Resolves the stack size of an item from the config. The result is cached per Item by ItemMixin. */
public final class StackSizes {
    /** 0 = config not loaded yet (vanilla values are used and nothing is cached). Bumped on every change. */
    public static volatile int epoch;

    public static void invalidate() {
        int e = epoch + 1;
        epoch = e == 0 ? 1 : e;
    }

    /** Value that replaces vanilla's hard-coded 64 for container / slot limits. */
    public static int containerLimit() {
        return QLConfig.containerLimit;
    }

    public static int resolve(Item item, int vanilla) {
        if (!QLConfig.stacksEnabled) return vanilla;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        for (QLConfig.Rule rule : QLConfig.rules) {
            if (rule.matches(item, key)) return rule.size();
        }
        if (item instanceof PotionItem) return QLConfig.potions;
        if (item == Items.BOOK || item == Items.ENCHANTED_BOOK || item == Items.WRITABLE_BOOK || item == Items.WRITTEN_BOOK) {
            return QLConfig.books;
        }
        if (vanilla <= 1) return vanilla;          // tools, armour, buckets... keep not stacking
        if (item.isEdible()) return QLConfig.food;
        if (item instanceof BlockItem) return QLConfig.blocks;
        return QLConfig.items;
    }

    private StackSizes() {}
}
