package com.chern.qualitylite.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The shared entity flags (the byte the game sends to every client) are protected; the lying pose lives in one of its bits. */
@Mixin(Entity.class)
public interface EntityFlagsInvoker {
    @Invoker("getSharedFlag")
    boolean ql$getSharedFlag(int flag);

    @Invoker("setSharedFlag")
    void ql$setSharedFlag(int flag, boolean value);
}
