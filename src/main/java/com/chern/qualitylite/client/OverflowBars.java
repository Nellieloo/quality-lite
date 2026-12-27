package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.QualityLite;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/**
 * Overflowing Bars (idea of the mod of the same name, written anew): health and armor are always drawn as one row of ten icons;
 * what does not fit in the row is drawn over it in the next colour, layer by layer. Absorption gets a row of its own.
 * Client only. The caller passes the "left height" of the HUD and gets the new one, or -1 when it did not draw anything.
 */
public final class OverflowBars {
    private static final String P = "textures/gui/ob/";
    /** Grey hearts of the same shape as those of the game, for the layers that get a colour of their own. */
    private static final ResourceLocation GRAY_HEART = rl("heart_full"), GRAY_HEART_HALF = rl("heart_half");
    private static final int HEART_RED = 0xFF3030, ABSORB_YELLOW = 0xFFC21A, ARMOR_WHITE = 0xFFFFFF;

    private static int lastHealth = -1, blinkEnd;

    private static ResourceLocation rl(String name) {
        return ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, P + name + ".png");
    }

    private static Player player() {
        Minecraft mc = Minecraft.getInstance();
        if (!QLConfig.obEnabled || mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return null;
        return mc.getCameraEntity() instanceof Player p ? p : null;
    }

    /** Draws health and absorption; returns the new left height or -1 to leave the vanilla bar alone. */
    public static int health(GuiGraphics g, int left) {
        Player p = player();
        if (p == null) return -1;
        int max = Mth.ceil(p.getMaxHealth()), hp = Mth.ceil(p.getHealth()), abs = Mth.ceil(p.getAbsorptionAmount());
        if (hp < lastHealth) blinkEnd = p.tickCount + 20;
        lastHealth = hp;
        boolean blink = p.tickCount < blinkEnd && ((blinkEnd - p.tickCount) / 3) % 2 == 1;
        int x0 = g.guiWidth() / 2 - 91, y = g.guiHeight() - left;
        float[] fx = effect(p);
        String state = p.hasEffect(MobEffects.POISON) ? "poisoned_" : p.hasEffect(MobEffects.WITHER) ? "withered_"
                : p.isFullyFrozen() ? "frozen_" : "";
        boolean hardcore = p.level().getLevelData().isHardcore();
        int hpSlots = Math.min(10, (Math.max(max, hp) + 1) / 2);
        boolean low = hp + abs <= 4;
        int regen = p.hasEffect(MobEffects.REGENERATION) ? p.tickCount % (hpSlots + 5) : -1;
        RenderSystem.enableBlend();
        bar(g, Kind.HEALTH, x0, y, hpSlots, hp, QLConfig.obHealth, fx, state, blink, hardcore, p.tickCount, low, regen);
        left += 10;
        if (abs > 0) {
            int absSlots = Math.min(10, (abs + 1) / 2);
            bar(g, Kind.ABSORPTION, x0, g.guiHeight() - left, absSlots, abs, QLConfig.obAbsorption, null, "", false, hardcore, p.tickCount, false, -1);
            left += 10;
        }
        g.setColor(1F, 1F, 1F, 1F);
        return left;
    }

    /** Draws the armor row (only when there is armor); returns the new left height or -1. */
    public static int armor(GuiGraphics g, int left) {
        Player p = player();
        if (p == null || !QLConfig.obArmorOn) return -1;
        int armor = p.getArmorValue();
        if (armor <= 0) return left;
        RenderSystem.enableBlend();
        bar(g, Kind.ARMOR, g.guiWidth() / 2 - 91, g.guiHeight() - left, 10, armor, QLConfig.obArmor, null, "", false, false, p.tickCount, false, -1);
        g.setColor(1F, 1F, 1F, 1F);
        return left + 10;
    }

    /** Tint of poison, wither and freezing: {r, g, b, strength}. */
    private static float[] effect(Player p) {
        if (p.hasEffect(MobEffects.WITHER)) return new float[]{0.18F, 0.18F, 0.18F, 0.7F};
        if (p.hasEffect(MobEffects.POISON)) return new float[]{0.55F, 0.65F, 0.05F, 0.6F};
        if (p.getTicksFrozen() >= p.getTicksRequiredToFreeze()) return new float[]{0.6F, 0.85F, 1F, 0.6F};
        return null;
    }

    private static void tint(GuiGraphics g, int rgb, float[] fx) {
        float r = (rgb >> 16 & 255) / 255F, gr = (rgb >> 8 & 255) / 255F, b = (rgb & 255) / 255F;
        if (fx != null) {
            r = Mth.lerp(fx[3], r, fx[0]);
            gr = Mth.lerp(fx[3], gr, fx[1]);
            b = Mth.lerp(fx[3], b, fx[2]);
        }
        g.setColor(r, gr, b, 1F);
    }

    private static void sprite(GuiGraphics g, String name, int x, int y) {
        g.blitSprite(ResourceLocation.withDefaultNamespace("hud/" + name), x, y, 9, 9);
    }

    private static void container(GuiGraphics g, Kind kind, boolean blink, boolean hardcore, int x, int y) {
        if (kind == Kind.ARMOR) sprite(g, "armor_empty", x, y);
        else sprite(g, "heart/container" + (hardcore ? "_hardcore" : "") + (blink ? "_blinking" : ""), x, y);
    }

    private static void vanilla(GuiGraphics g, Kind kind, String state, boolean half, boolean hardcore, int x, int y) {
        String part = half ? "half" : "full";
        if (kind == Kind.ARMOR) {
            sprite(g, "armor_" + part, x, y);
            return;
        }
        String name = kind == Kind.ABSORPTION ? "absorbing_" : state;
        sprite(g, "heart/" + name + (hardcore ? "hardcore_" : "") + part, x, y);
    }

    private enum Kind { HEALTH, ABSORPTION, ARMOR }

    /**
     * One icon of a layer. The first layer in its usual colour is the icon of the game itself (resource packs apply);
     * other layers are the same shape tinted. The armor icon of the game is grey already, so it is tinted as it is.
     */
    private static void layer(GuiGraphics g, Kind kind, int layer, int[] colors, float[] fx, String state,
                              boolean half, boolean hardcore, int x, int y) {
        int color = colors[layer % colors.length];
        int usual = kind == Kind.HEALTH ? HEART_RED : kind == Kind.ABSORPTION ? ABSORB_YELLOW : ARMOR_WHITE;
        if (layer == 0 && color == usual) {
            g.setColor(1F, 1F, 1F, 1F);
            vanilla(g, kind, state, half, hardcore, x, y);
            return;
        }
        tint(g, color, fx);
        if (kind == Kind.ARMOR) vanilla(g, kind, state, half, false, x, y);
        else g.blit(half ? GRAY_HEART_HALF : GRAY_HEART, x, y, 0, 0, 9, 9, 9, 9);
    }

    private static void bar(GuiGraphics g, Kind kind, int x0, int y, int slots, int value, int[] colors, float[] fx, String state,
                            boolean blink, boolean hardcore, int ticks, boolean low, int regen) {
        int top = value > 0 ? (value - 1) / 20 : 0;
        int amount = value - top * 20;
        for (int i = 0; i < slots; i++) {
            int x = x0 + i * 8, yy = y;
            if (i == regen) yy -= 2;
            if (low) yy += ((ticks * 0x9E3779B1 + i * 0x85EBCA6B) >>> 30) & 1;
            g.setColor(1F, 1F, 1F, 1F);
            container(g, kind, blink, hardcore, x, yy);
            if (top > 0) layer(g, kind, top - 1, colors, fx, state, false, hardcore, x, yy);
            int a = Mth.clamp(amount - 2 * i, 0, 2);
            if (a > 0) layer(g, kind, top, colors, fx, state, a == 1, hardcore, x, yy);
        }
    }

    private OverflowBars() {}
}
