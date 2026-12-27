package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.client.ItemFx;
import com.chern.qualitylite.client.ItemHighlighter;
import com.chern.qualitylite.client.MenuFx;
import com.chern.qualitylite.client.SwapAnimator;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow protected Slot hoveredSlot;
    @Unique private boolean ql$zoomed, ql$wiggled;

    protected AbstractContainerScreenMixin(Component title) {
        super(title);
    }

    /** The light square over the slot under the pointer: the item itself grows there instead. */
    @Inject(method = "renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;IIF)V", at = @At("HEAD"), cancellable = true)
    private void ql$noHighlight(GuiGraphics g, Slot slot, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (QLConfig.noSlotHighlight) ci.cancel();
    }


    @Inject(method = "render", at = @At("HEAD"))
    private void ql$swapUpdate(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        SwapAnimator.update((AbstractContainerScreen<?>) (Object) this, leftPos, topPos, mouseX, mouseY);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void ql$itemFx(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ItemFx.frame((AbstractContainerScreen<?>) (Object) this, hoveredSlot, mouseX);
        ItemHighlighter.seen(hoveredSlot);
    }

    @Inject(method = "renderSlot", at = @At("HEAD"))
    private void ql$zoomIn(GuiGraphics g, Slot slot, CallbackInfo ci) {
        ql$zoomed = ItemFx.pushZoom(g, slot);
    }

    @Inject(method = "renderSlot", at = @At("RETURN"))
    private void ql$zoomOut(GuiGraphics g, Slot slot, CallbackInfo ci) {
        ItemHighlighter.draw(g, slot);
        if (ql$zoomed) g.pose().popPose();
        ql$zoomed = false;
    }

    @Inject(method = "renderFloatingItem", at = @At("HEAD"))
    private void ql$wiggleIn(GuiGraphics g, ItemStack stack, int x, int y, String text, CallbackInfo ci) {
        ql$wiggled = ItemFx.pushWiggle(g, (AbstractContainerScreen<?>) (Object) this, stack, x, y);
    }

    @Inject(method = "renderFloatingItem", at = @At("RETURN"))
    private void ql$wiggleOut(GuiGraphics g, ItemStack stack, int x, int y, String text, CallbackInfo ci) {
        if (ql$wiggled) g.pose().popPose();
        ql$wiggled = false;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void ql$swapGhosts(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Font f = this.font;
        SwapAnimator.renderGhosts(g, (AbstractContainerScreen<?>) (Object) this, leftPos, topPos, f);
    }

    /** First Slot#getItem() call in renderSlot is the stack that gets drawn in the slot. */
    @Redirect(method = "renderSlot",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;", ordinal = 0))
    private ItemStack ql$displayedStack(Slot slot) {
        return SwapAnimator.displayStack(slot, slot.getItem());
    }
}
