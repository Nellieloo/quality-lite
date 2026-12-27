package com.chern.qualitylite.mixin;

import com.chern.qualitylite.StackSizes;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The default container limit is 99. Every real limit is min(container limit, item limit), so raising the
 * container side is enough. Containers that override the method (1 for single-item slots) are untouched.
 * Only the returned value is looked at (not the constant inside), so KubeJS, which changes that constant, still finds it.
 */
@Mixin(Container.class)
public interface ContainerMixin {
    @Inject(method = "getMaxStackSize", at = @At("RETURN"), cancellable = true, require = 0)
    private void qualitylite$limit(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() == 99) cir.setReturnValue(StackSizes.containerLimit());
    }
}
