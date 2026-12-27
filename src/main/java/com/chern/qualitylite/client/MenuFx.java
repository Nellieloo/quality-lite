package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Menu animations (client only): the buttons of a screen slide in one after another from below and fade in, the window of a
 * container slides up, the blur behind a screen fades in, and a button grows a little under the pointer.
 * The idea is that of EaseGUI and Subtle GUI Tweaks; the code is written from scratch.
 */
public final class MenuFx {
    // times at 100 percent speed, in milliseconds
    private static final float BUTTON_MS = 200F, CASCADE_MS = 45F, CONTAINER_MS = 450F, BLUR_MS = 300F;
    private static final float HOVER_MS = 170F;

    private static Screen current;
    private static long openedAt = System.nanoTime();
    private static final Map<AbstractWidget, Float> DELAY = new IdentityHashMap<>();
    private static final Map<AbstractWidget, Hover> HOVER = new IdentityHashMap<>();
    private static final float[] STATE = new float[3];

    private static final class Hover {
        float progress;
        long last = System.nanoTime();
    }

    private static Boolean easegui;

    /** The slide-in animations are on, and EaseGUI (which does the same, so both would play at once) is not what takes care of them. */
    private static boolean animOn() {
        if (!QLConfig.menuAnimEnabled) return false;
        if (!QLConfig.menuAnimYield) return true;
        if (easegui == null) {
            easegui = net.neoforged.fml.ModList.get().isLoaded("easegui");
            if (easegui) com.chern.qualitylite.QualityLite.LOGGER.info("EaseGUI is installed: its animations are used, the menu animation of Quality Lite stays off");
        }
        return !easegui;
    }

    private static float speed() {
        return Math.max(0.1F, QLConfig.menuAnimSpeed / 100F);
    }

    /** Whatever the loading overlay hides (the title screen at the start of the game) has not been seen yet: the clock waits. */
    private static float elapsedMs() {
        if (net.minecraft.client.Minecraft.getInstance().getOverlay() != null) openedAt = System.nanoTime();
        return (System.nanoTime() - openedAt) / 1.0E6F;
    }

    private static float easeOutBack(float t) {
        float c1 = 1.70158F, c3 = c1 + 1F, u = t - 1F;
        return 1F + c3 * u * u * u + c1 * u * u;
    }

    private static float easeOutCubic(float t) {
        float u = 1F - t;
        return 1F - u * u * u;
    }

    private static float smooth(float t) {
        return t * t * (3F - 2F * t);
    }

    private static float clamp(float v) {
        return v < 0F ? 0F : Math.min(v, 1F);
    }

    /** At the end of Screen#init: a screen shown for the first time starts its animations. */
    public static void onInit(Screen screen) {
        HOVER.clear();
        if (screen == current) return;
        // coming from a screen of Curios and the like (the button that goes back to the inventory): no sliding either
        stayStill = screen instanceof AbstractContainerScreen && System.nanoTime() - skippedSeenAt < 300_000_000L;
        current = screen;
        openedAt = System.nanoTime();
        DELAY.clear();
        if (!animOn() || screen instanceof AbstractContainerScreen) return;
        List<AbstractWidget> widgets = new ArrayList<>();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget w && (w instanceof AbstractButton || w instanceof AbstractSliderButton)) widgets.add(w);
        }
        // the lowest row first, widgets of one row together
        widgets.sort((a, b) -> Integer.compare(b.getY(), a.getY()));
        int rank = -1, lastY = Integer.MIN_VALUE;
        for (AbstractWidget w : widgets) {
            if (w.getY() != lastY) {
                rank++;
                lastY = w.getY();
            }
            DELAY.put(w, rank * CASCADE_MS);
        }
    }

    /** {dy, scale, alpha} for this widget now, or null when it is drawn as usual. */
    public static float[] widgetState(AbstractWidget w) {
        float dy = 0F, scale = 1F, alpha = 1F;
        Float delay = DELAY.get(w);
        if (delay == null && animOn() && (w instanceof AbstractButton || w instanceof AbstractSliderButton)
                && !(current instanceof AbstractContainerScreen) && !DELAY.containsKey(w) && elapsedMs() < 800F) {
            // a widget that is not among the children of the screen (a screen built by another mod): the lower, the earlier
            int height = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledHeight();
            delay = Math.max(0F, (height - w.getY()) / 24F) * CASCADE_MS;
            DELAY.put(w, delay);
        }
        if (delay != null) {
            float duration = BUTTON_MS / speed();
            float p = clamp((elapsedMs() - delay / speed()) / duration);
            if (p < 1F) {
                dy = QLConfig.menuAnimOffset * (1F - easeOutCubic(p));
                alpha = clamp(p * 1.4F);
            }
        }
        if (QLConfig.buttonZoomEnabled && w instanceof AbstractButton && w.active) {
            Hover h = HOVER.get(w);
            boolean over = w.isHovered();   // not focused: a clicked button keeps the focus
            if (h == null && over) {
                h = new Hover();
                HOVER.put(w, h);
            }
            if (h != null) {
                long now = System.nanoTime();
                float dt = Math.min(0.05F, (now - h.last) / 1.0E9F);
                h.last = now;
                h.progress = clamp(h.progress + (over ? dt : -dt) * 1000F / HOVER_MS);
                scale = 1F + (QLConfig.buttonZoomPercent / 100F - 1F) * smooth(h.progress);
                if (!over && h.progress <= 0F) HOVER.remove(w);
            }
        }
        if (dy == 0F && alpha == 1F && scale == 1F) return null;
        STATE[0] = dy;
        STATE[1] = scale;
        STATE[2] = alpha;
        return STATE;
    }

    /** How far below its place the window of a container is now (0 when it is not sliding). */
    private static float containerOffset() {
        if (!animOn() || stayStill || !QLConfig.containerAnim || QLConfig.menuAnimOffset <= 0) return 0F;
        float p = clamp(elapsedMs() / (CONTAINER_MS / speed()));
        return p >= 1F ? 0F : QLConfig.menuAnimOffset * 1.3F * (1F - easeOutCubic(p));
    }

    /** Draws a widget with its slide-in, fade and growing. */
    public static void renderWidget(AbstractWidget w, GuiGraphics g, Runnable draw) {
        float[] state = widgetState(w);
        if (state == null) {
            draw.run();
            return;
        }
        // text with an alpha below 4/255 is drawn fully opaque, so a widget that is not yet visible is not drawn at all
        if (state[2] < 0.05F) return;
        // sizes and positions are kept to whole device pixels, otherwise the edges of the button show seams
        float gs = (float) net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
        int width = w.getWidth(), height = w.getHeight();
        float sw = Math.max(width, Math.round(width * state[1] * gs) / gs), sh = Math.max(height, Math.round(height * state[1] * gs) / gs);
        float x0 = Math.round((w.getX() - (sw - width) / 2F) * gs) / gs, y0 = Math.round((w.getY() - (sh - height) / 2F + state[0]) * gs) / gs;
        float alpha = ((com.chern.qualitylite.mixin.client.AbstractWidgetAccessor) w).ql$getAlpha();
        g.pose().pushPose();
        try {
            g.pose().translate(x0, y0, 0);
            g.pose().scale(sw / width, sh / height, 1F);
            g.pose().translate(-w.getX(), -w.getY(), 0);
            w.setAlpha(alpha * state[2]);
            draw.run();
        } finally {
            w.setAlpha(alpha);
            g.pose().popPose();
        }
    }

    /** Starts the slide of a container window. Returns whether a pose was pushed. */
    public static boolean pushContainer(GuiGraphics g) {
        float dy = containerOffset();
        if (dy == 0F) return false;
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(0, dy, 0);
        return true;
    }

    private static boolean slidScreen;
    /** When a screen of another mod (Curios...) was last drawn, and whether the screen that replaced it is to stay still. */
    private static long skippedSeenAt;
    private static boolean stayStill;

    /** Screens of other mods that are not to slide (see skip_screens). */
    private static boolean skipped(Screen screen) {
        String name = screen.getClass().getName();
        for (String prefix : QLConfig.noSlideScreens) if (name.startsWith(prefix)) return true;
        return false;
    }

    /**
     * Before a container screen is drawn: everything of it moves, whoever draws it (the picture of a creative tab, the page number
     * above the tabs, the overlay of EMI). Called first among the listeners.
     */
    public static void screenFirst(GuiGraphics g, Screen screen) {
        slidScreen = false;
        float chat = ChatAnim.inputOffset(screen);
        if (chat > 0F) {
            g.pose().pushPose();
            g.pose().translate(0, chat, 0);
            slidScreen = true;
            return;
        }
        if (screen instanceof AbstractContainerScreen && skipped(screen)) skippedSeenAt = System.nanoTime();
        if (!(screen instanceof AbstractContainerScreen) || skipped(screen)) return;
        float dy = containerOffset();
        if (dy == 0F) return;
        g.pose().pushPose();
        g.pose().translate(0, dy, 0);
        // the strip that the darkening of the background would leave bare at the top
        g.fill(0, (int) -Math.ceil(dy) - 1, screen.width, 0, 0xC0101010);
        slidScreen = true;
    }

    private static boolean emiMoved;
    private static java.lang.reflect.Method emiMatrices;

    private static PoseStack emiPose(Object context) {
        try {
            if (emiMatrices == null) emiMatrices = context.getClass().getMethod("matrices");
            return (PoseStack) emiMatrices.invoke(context);
        } catch (Throwable t) {
            return null;
        }
    }

    /** EMI is about to draw: it is moved back to where the window was before it started sliding (see the option "overlays"). */
    public static void emiBegin(Object context) {
        emiMoved = false;
        if (!slidScreen || QLConfig.menuAnimOverlays) return;
        float dy = containerOffset();
        if (dy == 0F) return;
        PoseStack pose = emiPose(context);
        if (pose == null) return;
        pose.pushPose();
        pose.translate(0, -dy, 0);
        emiMoved = true;
    }

    public static void emiEnd(Object context) {
        if (!emiMoved) return;
        emiMoved = false;
        PoseStack pose = emiPose(context);
        if (pose != null) pose.popPose();
    }

    /** After the screen and everything drawn over it. Called last among the listeners. */
    public static void screenLast(GuiGraphics g) {
        if (!slidScreen) return;
        slidScreen = false;
        g.pose().popPose();
    }

    /** How far the blur behind a screen has come: 0 to 1. */
    public static float blurFade() {
        if (!animOn()) return 1F;
        return easeOutCubic(clamp(elapsedMs() / (BLUR_MS / speed())));
    }

    private MenuFx() {}
}
