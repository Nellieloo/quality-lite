package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Baby zombies: none at all, or adults that run like a baby; no baby zombie villagers. */
@Mixin(Zombie.class)
public abstract class ZombieMixin {
    private static final ThreadLocal<Boolean> QL_RUNNER = new ThreadLocal<>();
    private static final ResourceLocation QL_RUNNER_ID = ResourceLocation.fromNamespaceAndPath("qualitylite", "runner_zombie");

    @Inject(method = "getSpawnAsBabyOdds", at = @At("HEAD"), cancellable = true)
    private static void ql$odds(RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        QLConfig.BabyZombies mode = QLConfig.babyZombies;
        if (mode == QLConfig.BabyZombies.ALLOW) return;
        if (mode == QLConfig.BabyZombies.RUNNERS && random.nextFloat() < 0.05F) QL_RUNNER.set(Boolean.TRUE);
        cir.setReturnValue(false);
    }

    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void ql$spawnStart(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, SpawnGroupData spawnData, CallbackInfoReturnable<SpawnGroupData> cir) {
        QL_RUNNER.remove();
    }

    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void ql$spawnEnd(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, SpawnGroupData spawnData, CallbackInfoReturnable<SpawnGroupData> cir) {
        Zombie self = (Zombie) (Object) this;
        if (Boolean.TRUE.equals(QL_RUNNER.get())) {
            QL_RUNNER.remove();
            AttributeInstance speed = self.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && !speed.hasModifier(QL_RUNNER_ID)) speed.addPermanentModifier(new AttributeModifier(QL_RUNNER_ID, 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        if (spawnType != MobSpawnType.CONVERSION && self.isBaby()
                && (QLConfig.babyZombies != QLConfig.BabyZombies.ALLOW || (QLConfig.noBabyZombieVillagers && self instanceof ZombieVillager))) {
            self.setBaby(false);
            Entity vehicle = self.getVehicle();
            if (vehicle instanceof Chicken chicken) {
                self.stopRiding();
                chicken.setChickenJockey(false);
            }
        }
    }
}
