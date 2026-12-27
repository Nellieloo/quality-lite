package com.chern.qualitylite;

import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class QLEnchants {
    public static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, QualityLite.MOD_ID);

    public static final RegistryObject<Enchantment> PROVOCATION = ENCHANTMENTS.register("provocation", () -> new AggroEnchantment(false));
    public static final RegistryObject<Enchantment> BAITING = ENCHANTMENTS.register("baiting", () -> new AggroEnchantment(true));

    private QLEnchants() {}
}
