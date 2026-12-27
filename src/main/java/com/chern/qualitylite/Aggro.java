package com.chern.qualitylite;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Aggro Fix: a mob keeps count of how much damage each attacker has done to it and goes after the one with the most, instead of
 * whoever hit it last. Provocation makes damage count for more, Baiting draws the attention of the mobs around. Written from
 * scratch, the idea and the enchantments are from the original mod.
 */
public final class Aggro {
    private static final class Threat {
        final Map<UUID, Double> amounts = new HashMap<>();
        final Map<UUID, Long> seen = new HashMap<>();
    }

    private static final Map<Mob, Threat> TABLES = new WeakHashMap<>();

    private static int levels(LivingEntity entity, net.minecraft.world.item.enchantment.Enchantment enchantment) {
        return EnchantmentHelper.getTagEnchantmentLevel(enchantment, entity.getMainHandItem())
                + EnchantmentHelper.getTagEnchantmentLevel(enchantment, entity.getOffhandItem());
    }

    private static void add(Mob mob, LivingEntity attacker, double amount) {
        Threat threat = TABLES.computeIfAbsent(mob, m -> new Threat());
        threat.amounts.merge(attacker.getUUID(), amount, Double::sum);
        threat.seen.put(attacker.getUUID(), mob.level().getGameTime());
    }

    public static void onDamage(LivingDamageEvent event) {
        if (!QLConfig.aggroEnabled || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == mob) return;
        double factor = QLConfig.aggroProvocation ? 1 + levels(attacker, QLEnchants.PROVOCATION.get()) : 1;
        add(mob, attacker, event.getAmount() * factor);
    }

    /** Every few ticks a mob that has been hurt goes for whoever has done it the most damage. */
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (TABLES.isEmpty() || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide || mob.tickCount % 5 != 0) return;
        Threat threat = TABLES.get(mob);
        if (threat == null) return;
        ServerLevel level = (ServerLevel) mob.level();
        long now = level.getGameTime();
        LivingEntity best = null;
        double bestAmount = 0;
        Iterator<Map.Entry<UUID, Double>> it = threat.amounts.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Double> entry = it.next();
            Entity entity = level.getEntity(entry.getKey());
            boolean expired = now - threat.seen.getOrDefault(entry.getKey(), 0L) > QLConfig.aggroMemoryTicks;
            if (expired || !(entity instanceof LivingEntity attacker) || !attacker.isAlive()) {
                it.remove();
                threat.seen.remove(entry.getKey());
                continue;
            }
            if ((attacker instanceof Player p && (p.isCreative() || p.isSpectator())) || !mob.canAttack(attacker)) continue;
            if (entry.getValue() > bestAmount) {
                bestAmount = entry.getValue();
                best = attacker;
            }
        }
        if (threat.amounts.isEmpty()) {
            TABLES.remove(mob);
            return;
        }
        if (best == null) return;
        if (mob.getTarget() != best) mob.setTarget(best);
        if (mob.getLastHurtByMob() != best) mob.setLastHurtByMob(best);
    }

    /** Baiting: using the item sends every hostile mob around after the player. */
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (!QLConfig.aggroEnabled || !QLConfig.aggroBaiting || player.level().isClientSide || player.isSpectator()) return;
        ItemStack stack = event.getItemStack();
        int level = EnchantmentHelper.getTagEnchantmentLevel(QLEnchants.BAITING.get(), stack);
        if (level <= 0 || player.getCooldowns().isOnCooldown(stack.getItem())) return;
        double r = QLConfig.baitRadius;
        AABB box = player.getBoundingBox().inflate(r);
        boolean any = false;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, box, m -> m instanceof Enemy && m.isAlive() && m.canAttack(player))) {
            add(mob, player, QLConfig.baitAmount * level);
            mob.setTarget(player);
            mob.setLastHurtByMob(player);
            any = true;
        }
        if (any) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.6F, 1.4F);
        }
        if (QLConfig.baitCooldown > 0) player.getCooldowns().addCooldown(stack.getItem(), QLConfig.baitCooldown);
    }

    private Aggro() {}
}
