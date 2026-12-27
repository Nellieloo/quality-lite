package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Advancement toasts (idea, pictures and layout of the standard style: Fancy Toasts by Bivrik, MIT): the toast comes out at
 * the top centre of the screen. The picture is one sheet, textures/gui/toast/&lt;style&gt;.png (256x256), so a resource pack
 * can replace it. STANDARD is the composition of the original; the other three animations move the whole toast.
 */
public final class FancyToasts {
    private static final int W = 162, H = 60;
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();
    private static Object texturesFor;
    private static State current;

    /** The clocks of one toast. */
    public static final class State {
        long start = -1, seen;
    }

    private static float clamp(float v) {
        return v < 0F ? 0F : Math.min(v, 1F);
    }

    /** Where a phase that begins at the tick "from" and lasts "length" ticks is at the tick "now": 0..1. */
    private static float phase(float now, float from, float length) {
        return clamp((now - from) / length);
    }

    private static float pow8(float t) {
        float s = t * t;
        s *= s;
        return s * s;
    }

    private static float out8(float t) {
        return 1F - pow8(1F - t);
    }

    private static float elastic(float t) {
        if (t <= 0F) return 0F;
        if (t >= 1F) return 1F;
        return (float) (Math.pow(2, -10 * t) * Math.sin((t * 10 - 0.75) * (2 * Math.PI / 3))) + 1F;
    }

    private static float outBack(float t) {
        float c1 = 1.70158F, c3 = c1 + 1F, u = t - 1F;
        return 1F + c3 * u * u * u + c1 * u * u;
    }

    private static float outBounce(float t) {
        float n = 7.5625F, d = 2.75F;
        if (t < 1F / d) return n * t * t;
        if (t < 2F / d) { t -= 1.5F / d; return n * t * t + 0.75F; }
        if (t < 2.5F / d) { t -= 2.25F / d; return n * t * t + 0.9375F; }
        t -= 2.625F / d;
        return n * t * t + 0.984375F;
    }

    private static ResourceLocation texture() {
        Minecraft mc = Minecraft.getInstance();
        if (texturesFor != mc.getResourceManager()) {
            TEXTURES.clear();
            texturesFor = mc.getResourceManager();
        }
        return TEXTURES.computeIfAbsent(QLConfig.toastStyle, k -> {
            ResourceLocation rl = ResourceLocation.tryParse("qualitylite:textures/gui/toast/" + k + ".png");
            if (rl == null || mc.getResourceManager().getResource(rl).isEmpty()) {
                rl = ResourceLocation.tryParse("qualitylite:textures/gui/toast/default.png");
            }
            return rl;
        });
    }

    /** The sound of a new toast of this type (0 task, 1 goal, 2 challenge), as set in the config; an empty id is silence. */
    public static void sound(int type) {
        String id = QLConfig.toastSounds[type];
        if (id.isEmpty() || QLConfig.toastVolume <= 0) return;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(rl), 1.0F, QLConfig.toastVolume / 100F));
    }

    public static Toast.Visibility render(GuiGraphics g, ToastComponent tc, long t, int type, Component header, Component title, ItemStack icon, State s) {
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        // they all come out at one place, so only one at a time: the others wait for their turn
        if (current != s && current != null && now - current.seen < 250L) return Toast.Visibility.SHOW;
        current = s;
        s.seen = now;
        if (s.start < 0) {
            s.start = now;
            sound(type);
        }
        float tick = (now - s.start) / 50F;
        float fade = Math.max(60F, (float) (QLConfig.toastSeconds * 20.0 * tc.getNotificationDisplayTimeMultiplier()));
        if (tick >= fade + 40F) {
            current = null;
            return Toast.Visibility.HIDE;
        }

        QLConfig.ToastAnimation anim = QLConfig.toastAnim;
        boolean standard = anim == QLConfig.ToastAnimation.STANDARD;
        float out = phase(tick, fade, 40F);
        float dy = -(H + 30F) * pow8(out), rot = 0F;
        if (!standard) {
            float in = phase(tick, 0F, 14F);
            float hidden = -(H + 20F);
            dy += switch (anim) {
                case PLAYFUL -> hidden * (1F - outBack(in));
                case QUIRKY -> hidden * (1F - outBounce(in));
                default -> hidden * (1F - in * in);
            };
            if (anim == QLConfig.ToastAnimation.QUIRKY) rot = 10F * (1F - out8(in)) - 12F * out;
        }

        ResourceLocation sheet = texture();
        PoseStack pose = g.pose();
        pose.pushPose();
        // the game has put the toast at the right edge: move it to the top centre
        float atX = pose.last().pose().m30(), atY = pose.last().pose().m31();
        pose.translate((g.guiWidth() - W) / 2F - atX, 6F - atY + dy, 0F);
        if (rot != 0F) {
            pose.translate(W / 2F, H / 2F, 0F);
            pose.mulPose(Axis.ZP.rotationDegrees(rot));
            pose.translate(-W / 2F, -H / 2F, 0F);
        }

        // the dark panel with the little tag, slides down
        if (!standard || tick >= 31F) {
            pose.pushPose();
            if (standard) pose.translate(0F, -200F * (1F - out8(phase(tick, 31F, 20F))), 0F);
            g.blit(sheet, 0, 20, 0F, 0F, W, 40, 256, 256);
            g.blit(sheet, 144, 54, 0F, 108F, 9, 14, 256, 256);
            pose.popPose();
        }
        // the coloured bar of the type, grows from the middle
        if (!standard || tick >= 32F) {
            float sx = standard ? out8(phase(tick, 32F, 14F)) : 1F;
            pose.pushPose();
            pose.translate(81F, 0F, 0F);
            pose.scale(sx, 1F, 1F);
            pose.translate(-81F, 0F, 0F);
            g.blit(sheet, 0, 5, 0F, 40F + 14F * type, W, 14, 256, 256);
            pose.popPose();
        }
        // the frame with the item, drops in and then floats a little
        pose.pushPose();
        float grow = standard ? out8(phase(tick, 0F, 40F)) : 1F;
        pose.translate(81F, 13F, 0F);
        pose.scale(grow, grow, 1F);
        pose.translate(-81F, -13F, 0F);
        if (standard) pose.translate(0F, -40F * (1F - elastic(phase(tick, 0F, 40F))), 0F);
        pose.translate(0F, (float) Math.sin(tick * 0.0625F * 1.6F) * 1.5F - 5F, 0F);
        if (grow > 0.01F) {
            g.blit(sheet, 68, 0, 26F * type, 82F, 26, 26, 256, 256);
            g.renderFakeItem(icon, 73, 5);
        }
        pose.popPose();

        float text = standard ? phase(tick, 40F, 20F) : 1F;
        int a = (int) (text * 255F);
        if (a > 3) {
            pose.pushPose();
            pose.translate(0F, 0F, 200F);
            int accent = (type == 2 ? 0xFF88FF : 0xFFFF00) | a << 24;
            int white = 0xFFFFFF | a << 24;
            g.drawCenteredString(mc.font, header, 81, 25, accent);
            List<FormattedCharSequence> lines = mc.font.split(title, 142);
            if (lines.size() == 1) {
                g.drawCenteredString(mc.font, lines.get(0), 81, 42, white);
            } else if (lines.size() > 1) {
                g.drawCenteredString(mc.font, lines.get(0), 81, 38, white);
                FormattedCharSequence second = lines.size() == 2 ? lines.get(1)
                        : FormattedCharSequence.composite(lines.get(1), FormattedCharSequence.forward("...", net.minecraft.network.chat.Style.EMPTY));
                g.drawCenteredString(mc.font, second, 81, 47, white);
            }
            pose.popPose();
        }
        pose.popPose();
        return Toast.Visibility.SHOW;
    }

    private FancyToasts() {}
}
