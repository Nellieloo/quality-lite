package com.chern.qualitylite.mixin;

import com.chern.qualitylite.StackSizes;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * The default container limit is 64. Every real limit is min(container limit, item limit), so raising the
 * container side is enough. Containers that override the method (1 for single-item slots) are untouched.
 */
@Mixin(Container.class)
public interface ContainerMixin {
    /**
     * @author qualitylite
     * @reason the interface default is a plain "return 64"
     */
    @Overwrite
    default int getMaxStackSize() {
        return StackSizes.containerLimit();
    }
}
