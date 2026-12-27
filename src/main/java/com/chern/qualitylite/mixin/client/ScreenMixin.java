package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.MenuFx;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("TAIL"))
    private void ql$menuFx(Minecraft mc, int width, int height, CallbackInfo ci) {
        MenuFx.onInit((Screen) (Object) this);
    }

    /**
     * The widgets of a screen are drawn from outside, so that the slide-in and the growing of a button work whatever other mods
     * (FancyMenu) do inside the widget's own render method.
     */
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/Renderable;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
    private void ql$wrapWidget(Renderable renderable, GuiGraphics g, int mouseX, int mouseY, float partialTick, Operation<Void> original) {
        if (renderable instanceof AbstractWidget widget) {
            MenuFx.renderWidget(widget, g, () -> original.call(renderable, g, mouseX, mouseY, partialTick));
        } else {
            original.call(renderable, g, mouseX, mouseY, partialTick);
        }
    }
}
