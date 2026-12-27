package com.chern.qualitylite.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets Mouse Tweaks click through the screen itself, so the creative inventory handles the click its own way. */
@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenInvoker {
    @Invoker("slotClicked")
    void ql$slotClicked(Slot slot, int slotId, int button, ClickType type);
}
