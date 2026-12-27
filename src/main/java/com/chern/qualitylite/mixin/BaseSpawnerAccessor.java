package com.chern.qualitylite.mixin;

import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Harder Spawners: a stunned spawner is one whose next spawn is far away. */
@Mixin(BaseSpawner.class)
public interface BaseSpawnerAccessor {
    @Accessor("spawnDelay")
    void ql$setSpawnDelay(int delay);
}
