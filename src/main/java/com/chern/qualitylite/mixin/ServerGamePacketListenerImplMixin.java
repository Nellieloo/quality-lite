package com.chern.qualitylite.mixin;

import com.chern.qualitylite.StackSizes;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Creative mode refuses stacks above 64 coming from the client. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @ModifyConstant(method = "handleSetCreativeModeSlot", constant = @Constant(intValue = 64))
    private int ql$creativeLimit(int vanilla) {
        return StackSizes.containerLimit();
    }
}
