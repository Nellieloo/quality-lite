package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.client.MenuFx;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetMixin {
    @Shadow protected float alpha;
    @Shadow public boolean visible;
    @Shadow public abstract int getX();
    @Shadow public abstract int getY();
    @Shadow public abstract int getWidth();
    @Shadow public abstract int getHeight();

    @Unique private boolean ql$fx;
    @Unique private float ql$alpha;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void ql$in(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ql$fx = false;
        if (!visible) return;
        float[] state = MenuFx.widgetState((AbstractWidget) (Object) this);
        if (state == null) return;
        // text with an alpha below 4/255 is drawn fully opaque, so a widget that is not yet visible is not drawn at all
        if (state[2] < 0.05F) {
            ci.cancel();
            return;
        }
        ql$fx = true;
        // sizes and positions are kept to whole device pixels, otherwise the edges of the button show seams
        float gs = (float) net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
        int w = getWidth(), h = getHeight();
        float sw = Math.max(w, Math.round(w * state[1] * gs) / gs), sh = Math.max(h, Math.round(h * state[1] * gs) / gs);
        float x0 = Math.round((getX() - (sw - w) / 2F) * gs) / gs, y0 = Math.round((getY() - (sh - h) / 2F + state[0]) * gs) / gs;
        g.pose().pushPose();
        g.pose().translate(x0, y0, 0);
        g.pose().scale(sw / w, sh / h, 1F);
        g.pose().translate(-getX(), -getY(), 0);
        ql$alpha = alpha;
        alpha = ql$alpha * state[2];
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void ql$out(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!ql$fx) return;
        ql$fx = false;
        alpha = ql$alpha;
        g.pose().popPose();
    }
}
