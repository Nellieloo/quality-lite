package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Two small effects on items in container screens: the item under the pointer grows, the carried item sways. */
public final class ItemFx {
    private static Slot zoomSlot;
    private static float zoom;
    private static long last = System.nanoTime();

    private static boolean haveMouse;
    private static int lastMouseX;
    private static float mouseSpeed, angle, angularSpeed;

    /** Once per rendered screen frame. */
    public static void frame(AbstractContainerScreen<?> screen, Slot hovered, int mouseX) {
        long now = System.nanoTime();
        float dt = Math.max(0.0005F, Math.min(0.05F, (now - last) / 1.0E9F));
        last = now;

        Slot target = QLConfig.hoverZoomEnabled && hovered != null && hovered.hasItem() ? hovered : null;
        if (target != zoomSlot) {
            zoomSlot = target;
            zoom = 0;
        }
        zoom = Math.min(1F, zoom + dt / 0.09F);

        if (!QLConfig.wiggleEnabled || screen.getMenu().getCarried().isEmpty()) {
            haveMouse = false;
            angle = 0;
            angularSpeed = 0;
            mouseSpeed = 0;
            return;
        }
        float speed = haveMouse ? (mouseX - lastMouseX) / dt : 0;
        haveMouse = true;
        lastMouseX = mouseX;
        mouseSpeed += (speed - mouseSpeed) * Math.min(1F, dt * 14F);
        float limit = 45F * QLConfig.wigglePercent / 100F;
        float goal = Math.max(-limit, Math.min(limit, mouseSpeed * 0.04F * QLConfig.wigglePercent / 100F));
        // a spring that follows the goal and swings past it a little
        angularSpeed += (120F * (goal - angle) - 7F * angularSpeed) * dt;
        angle += angularSpeed * dt;
        angle = Math.max(-limit * 1.4F, Math.min(limit * 1.4F, angle));
    }

    /** Starts the growing of the item in this slot. Returns whether a pose was pushed (to be popped after the slot is drawn). */
    public static boolean pushZoom(GuiGraphics g, Slot slot) {
        if (slot != zoomSlot || zoom <= 0F) return false;
        float t = 1F - (1F - zoom) * (1F - zoom);
        float scale = 1F + (QLConfig.hoverZoomPercent / 100F - 1F) * t;
        if (scale <= 1.001F) return false;
        g.pose().pushPose();
        g.pose().translate(slot.x + 8, slot.y + 8, 0);
        g.pose().scale(scale, scale, 1F);
        g.pose().translate(-(slot.x + 8), -(slot.y + 8), 0);
        return true;
    }

    /** Hangs the carried item from the top of the stack and swings it. Returns whether a pose was pushed. */
    public static boolean pushWiggle(GuiGraphics g, AbstractContainerScreen<?> screen, ItemStack stack, int x, int y) {
        if (stack != screen.getMenu().getCarried()) return false;
        // the carried item keeps the size it grew to under the pointer
        float scale = QLConfig.hoverZoomEnabled ? QLConfig.hoverZoomPercent / 100F : 1F;
        boolean swing = QLConfig.wiggleEnabled && Math.abs(angle) >= 0.05F;
        if (!swing && scale <= 1.001F) return false;
        g.pose().pushPose();
        if (swing) {
            g.pose().translate(x + 8, y + 2, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
            g.pose().translate(-(x + 8), -(y + 2), 0);
        }
        g.pose().translate(x + 8, y + 8, 0);
        g.pose().scale(scale, scale, 1F);
        g.pose().translate(-(x + 8), -(y + 8), 0);
        return true;
    }

    private ItemFx() {}
}
