package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.ItemFx;
import com.chern.qualitylite.client.ItemHighlighter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sophisticated Backpacks and Storage have their own render and renderSlot that never reach the vanilla ones: the growing
 * item under the pointer and the new item mark are hooked there as well.
 */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase", remap = false)
public abstract class SophisticatedScreenMixin {
    @Unique private boolean ql$zoomed;

    @Inject(method = {"render", "m_88315_"}, at = @At("HEAD"), require = 0, remap = false)
    private void ql$itemFx(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        ItemFx.frame(screen, screen.getSlotUnderMouse(), mouseX);
        ItemHighlighter.seen(screen.getSlotUnderMouse());
    }

    @Inject(method = {"renderSlot", "m_280092_"}, at = @At("HEAD"), require = 0, remap = false)
    private void ql$zoomIn(GuiGraphics g, Slot slot, CallbackInfo ci) {
        ql$zoomed = ItemFx.pushZoom(g, slot);
    }

    @Inject(method = {"renderSlot", "m_280092_"}, at = @At("RETURN"), require = 0, remap = false)
    private void ql$zoomOut(GuiGraphics g, Slot slot, CallbackInfo ci) {
        ItemHighlighter.draw(g, slot);
        if (ql$zoomed) g.pose().popPose();
        ql$zoomed = false;
    }
}
