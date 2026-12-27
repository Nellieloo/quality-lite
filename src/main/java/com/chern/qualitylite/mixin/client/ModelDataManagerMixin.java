package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.ChoppedLogModel;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelDataManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Remembers the model data the game looked up last (for the breaking cracks of a chopped log, see ChoppedLogModel). */
@Mixin(value = ModelDataManager.class, remap = false)
public abstract class ModelDataManagerMixin {
    @Inject(method = "getAt(Lnet/minecraft/core/BlockPos;)Lnet/neoforged/neoforge/client/model/data/ModelData;", at = @At("RETURN"))
    private void ql$remember(BlockPos pos, CallbackInfoReturnable<ModelData> cir) {
        ChoppedLogModel.remember(cir.getReturnValue());
    }
}
