package com.chern.qualitylite;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Thorny Bush Protection: anything worn on the legs keeps sweet berry bushes (and the other thorny damage types) from hurting. */
public final class ThornyBush {
    public static void onAttack(LivingIncomingDamageEvent event) {
        if (!QLConfig.thornyEnabled) return;
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity.getItemBySlot(EquipmentSlot.LEGS).isEmpty()) return;
        if (isThorny(event.getSource())) event.setCanceled(true);
    }

    private static boolean isThorny(DamageSource source) {
        ResourceLocation id = source.typeHolder().unwrapKey().map(key -> key.location()).orElse(null);
        return id != null && QLConfig.thornyTypes.contains(id);
    }

    private ThornyBush() {}
}
