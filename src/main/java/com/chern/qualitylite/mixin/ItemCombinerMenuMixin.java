package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.anvil.AnvilEntity;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Closing the anvil screen puts the two items back on the anvil instead of throwing them at the player. */
@Mixin(ItemCombinerMenu.class)
public abstract class ItemCombinerMenuMixin {
    @Shadow @Final protected Container inputSlots;
    @Shadow @Final protected ContainerLevelAccess access;

    @Inject(method = "removed", at = @At("HEAD"))
    private void ql$keepOnAnvil(Player player, CallbackInfo ci) {
        if (!QLConfig.anvilKeep || !((Object) this instanceof AnvilMenu)) return;
        access.execute((level, pos) -> {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof AnvilEntity anvil) anvil.put(inputSlots);
        });
    }
}
