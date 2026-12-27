package com.chern.qualitylite;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

/** Provocation and Baiting. Switched off in the config they exist but cannot be found, bought or applied, and do nothing. */
public class AggroEnchantment extends Enchantment {
    private final boolean baiting;

    public AggroEnchantment(boolean baiting) {
        super(Rarity.RARE, EnchantmentCategory.BREAKABLE, new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND});
        this.baiting = baiting;
    }

    public boolean isOn() {
        return baiting ? QLConfig.aggroBaiting : QLConfig.aggroProvocation;
    }

    @Override
    public int getMaxLevel() {
        return baiting ? 3 : 5;
    }

    @Override
    public int getMinCost(int level) {
        return 5 + 10 * level;
    }

    @Override
    public int getMaxCost(int level) {
        return getMinCost(level) + 30;
    }

    @Override
    public boolean canEnchant(ItemStack stack) {
        return isOn() && super.canEnchant(stack);
    }

    @Override
    public boolean isAllowedOnBooks() {
        return isOn();
    }

    @Override
    public boolean isDiscoverable() {
        return isOn();
    }

    @Override
    public boolean isTradeable() {
        return isOn();
    }
}
