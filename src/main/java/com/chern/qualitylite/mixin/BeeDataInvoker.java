package com.chern.qualitylite.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** One more tick of a bee inside a hive (Realistic Bees: honey comes faster with more bees). */
@Mixin(targets = "net.minecraft.world.level.block.entity.BeehiveBlockEntity$BeeData")
public interface BeeDataInvoker {
    @Invoker("tick")
    boolean ql$tick();
}
