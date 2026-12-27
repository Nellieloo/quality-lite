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
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Baby zombies: none at all, or adults that run like a baby; no baby zombie villagers. */
@Mixin(Zombie.class)
public abstract class ZombieMixin {
    private static final ThreadLocal<Boolean> QL_RUNNER = new ThreadLocal<>();
    private static final UUID QL_RUNNER_ID = UUID.fromString("a5d4c3f0-6b1e-4c53-9f42-1a2b3c4d5e6f");

    @Inject(method = "getSpawnAsBabyOdds", at = @At("HEAD"), cancellable = true)
    private static void ql$odds(RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        QLConfig.BabyZombies mode = QLConfig.babyZombies;
        if (mode == QLConfig.BabyZombies.ALLOW) return;
        if (mode == QLConfig.BabyZombies.RUNNERS && random.nextFloat() < 0.05F) QL_RUNNER.set(Boolean.TRUE);
        cir.setReturnValue(false);
    }

    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void ql$spawnStart(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, SpawnGroupData spawnData, net.minecraft.nbt.CompoundTag tag, CallbackInfoReturnable<SpawnGroupData> cir) {
        QL_RUNNER.remove();
    }

    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void ql$spawnEnd(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, SpawnGroupData spawnData, net.minecraft.nbt.CompoundTag tag, CallbackInfoReturnable<SpawnGroupData> cir) {
        Zombie self = (Zombie) (Object) this;
        if (Boolean.TRUE.equals(QL_RUNNER.get())) {
            QL_RUNNER.remove();
            AttributeInstance speed = self.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && speed.getModifier(QL_RUNNER_ID) == null) speed.addPermanentModifier(new AttributeModifier(QL_RUNNER_ID, "QL runner zombie", 0.5, AttributeModifier.Operation.MULTIPLY_BASE));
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
