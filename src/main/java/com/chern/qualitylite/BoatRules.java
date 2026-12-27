package com.chern.qualitylite;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

/** Harder Monster Boats: monsters stay out of boats (the boat takes no damage), and everything jumps out of a boat when damaged. */
public final class BoatRules {
    public static void onMount(EntityMountEvent event) {
        if (!QLConfig.boatsEnabled || !event.isMounting()) return;
        if (!(event.getEntityBeingMounted() instanceof Boat) || !(event.getEntity() instanceof Monster monster)) return;
        if (monster.level().isClientSide) return;
        if (!QLConfig.EntityRule.any(QLConfig.boatBoard, monster.getType()) && event.isCancelable()) {
            event.setCanceled(true);
        }
    }

    public static void onDamage(LivingDamageEvent event) {
        if (!QLConfig.boatsEnabled) return;
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player || entity.level().isClientSide) return;
        if (entity.getVehicle() instanceof Boat && !QLConfig.EntityRule.any(QLConfig.boatStay, entity.getType())) {
            entity.stopRiding();
        }
    }

    private BoatRules() {}
}
