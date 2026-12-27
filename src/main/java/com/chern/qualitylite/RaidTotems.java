package com.chern.qualitylite;

import net.minecraft.world.entity.raid.Raider;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * NoRaidTotems: raiders that die in a raid do not drop totems of undying (the original is a datapack, this does the same in code).
 * The game takes a raider out of its raid as it dies, before the drops, so a raider is marked while it is still in the raid.
 */
public final class RaidTotems {
    private static final String IN_RAID = "qualitylite_in_raid";

    public static void onDamage(LivingDamageEvent.Pre event) {
        if (QLConfig.raidTotems && event.getEntity() instanceof Raider raider && raider.getCurrentRaid() != null) {
            raider.getPersistentData().putBoolean(IN_RAID, true);
        }
    }

    public static void onDrops(LivingDropsEvent event) {
        if (!QLConfig.raidTotems || !(event.getEntity() instanceof Raider raider)) return;
        if (raider.getCurrentRaid() == null && !raider.getPersistentData().getBoolean(IN_RAID)) return;
        event.getDrops().removeIf(drop -> QLConfig.raidTotemItems.contains(BuiltInRegistries.ITEM.getKey(drop.getItem().getItem())));
    }

    private RaidTotems() {}
}
