package com.chern.qualitylite.client;

import com.chern.qualitylite.QualityLite;
import com.google.common.collect.Multimap;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Draws Quark's attribute row in a different order: the attributes Quark has an icon for, then the mining speed and harvest level,
 * and only then the extra attributes that other mods add (Quark marks those with a yellow [+] or an icon from a resource pack).
 * Quark draws its row in one go and offers no hook in between, so the row is put together from Quark's own helper methods, called
 * by name; each icon and number is still drawn by Quark. When a helper is missing (another Quark version) {@link #available()} says
 * so and the values simply go behind the whole row. Adapted from the author's own Mining Speed Info mod.
 */
final class QuarkAttributeRow {
    private static final String TOOLTIPS = "org.violetmoon.quark.content.client.tooltip.AttributeTooltips";
    private static final String CLIENT_UTIL = "org.violetmoon.quark.base.client.handler.ClientUtil";
    private static final String DEFAULTS = "/assets/quark/attribute_tooltips.json";
    private static final int SLOT_ICON_U = 193, SLOT_ICON_V = 35, SLOT_ICON_SIZE = 9, SLOT_ICON_SHEET = 256, SLOT_ADVANCE = 20;
    private static final int MORE_COLOR = 0xFFFF55;

    private static boolean lookedUp, usable;
    private static Method slotOf, canShow, primarySlot, modifiers, equippedModifiers, iconOf, valueOf, render;
    private static ResourceLocation slotIcons;
    private static Set<ResourceLocation> builtIn = Set.of();

    static boolean available() {
        lookUp();
        return usable;
    }

    /** @return false when the row could not be drawn this way (nothing was drawn then) */
    static boolean render(Object panel, ItemStack stack, Font font, int tooltipX, int tooltipY, GuiGraphics graphics) {
        if (Screen.hasShiftDown()) return false;
        try {
            return drawRow(panel, stack, font, tooltipX, tooltipY, graphics);
        } catch (Throwable error) {
            QualityLite.LOGGER.error("Could not draw Quark's attribute row, the mining speed goes behind it from now on", error);
            usable = false;
            return false;
        }
    }

    private static boolean drawRow(Object panel, ItemStack stack, Font font, int tooltipX, int tooltipY, GuiGraphics graphics)
            throws ReflectiveOperationException {
        Minecraft mc = Minecraft.getInstance();
        Object slot = slotOf.invoke(panel);
        int x = tooltipX;
        int y = tooltipY - QuarkMiningRow.ROW_OFFSET;
        if (!(boolean) canShow.invoke(null, stack, slot)) return false;

        Multimap<?, ?> own = (Multimap<?, ?>) modifiers.invoke(null, stack, slot);
        Multimap<?, ?> equipped = (Multimap<?, ?>) equippedModifiers.invoke(null, mc.player, stack, own, slot);
        List<Object> base = new ArrayList<>(), extra = new ArrayList<>();
        boolean showSlots = false, anyToRender = false, anyWithoutIcon = false;
        Object primary = primarySlot.invoke(null, stack);
        for (Object key : own.keySet()) {
            boolean hasIcon = iconOf.invoke(null, key) != null;
            if (hasIcon && !slot.equals(primary)) showSlots = true;
            if (!hasIcon) anyWithoutIcon = true;
            (isExtra(key) ? extra : base).add(key);
            if ((double) valueOf.invoke(null, mc.player, slot, stack, own, key) != 0.0) anyToRender = true;
        }
        // what the equipped item has and this one lacks: Quark shows those with a zero and an arrow
        List<Object> missingBase = new ArrayList<>(), missingExtra = new ArrayList<>();
        for (Object key : equipped.keySet()) {
            if (!own.containsKey(key)) (isExtra(key) ? missingExtra : missingBase).add(key);
        }
        if (!anyToRender) return false;

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 500);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        if (showSlots) {
            graphics.blit(slotIcons, x, y, (float) (SLOT_ICON_U + ((Enum<?>) slot).ordinal() * SLOT_ICON_SIZE), (float) SLOT_ICON_V,
                    SLOT_ICON_SIZE, SLOT_ICON_SIZE, SLOT_ICON_SHEET, SLOT_ICON_SHEET);
            x += SLOT_ADVANCE;
        }
        x = renderAll(graphics, base, slot, x, y, stack, own, mc, false, equipped);
        x = renderAll(graphics, missingBase, slot, x, y, stack, own, mc, true, equipped);
        pose.popPose();

        x = QuarkMiningRow.renderValues(stack, font, x, tooltipY, graphics);

        pose.pushPose();
        pose.translate(0, 0, 500);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        x = renderAll(graphics, extra, slot, x, y, stack, own, mc, false, equipped);
        x = renderAll(graphics, missingExtra, slot, x, y, stack, own, mc, true, equipped);
        if (anyWithoutIcon) graphics.drawString(font, "[+]", x + 1, y + 1, MORE_COLOR, true);
        pose.popPose();
        return true;
    }

    private static int renderAll(GuiGraphics graphics, List<Object> keys, Object slot, int x, int y, ItemStack stack, Multimap<?, ?> own,
                                 Minecraft mc, boolean forceIfZero, Multimap<?, ?> equipped) throws ReflectiveOperationException {
        for (Object key : keys) {
            x = (int) render.invoke(null, graphics, key, slot, x, y, stack, own, mc, forceIfZero, equipped,
                    forceIfZero ? null : new LinkedHashSet<>());
        }
        return x;
    }

    private static boolean isExtra(Object attribute) {
        ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey((Attribute) attribute);
        return id != null && !builtIn.isEmpty() && !builtIn.contains(id);
    }

    private static void lookUp() {
        if (lookedUp) return;
        lookedUp = true;
        try {
            Class<?> tooltips = Class.forName(TOOLTIPS);
            slotOf = Class.forName("org.violetmoon.quark.content.client.tooltip.AttributeTooltips$AttributeComponent").getMethod("slot");
            canShow = method(tooltips, "canShowAttributes", 2);
            primarySlot = method(tooltips, "getPrimarySlot", 1);
            modifiers = method(tooltips, "getModifiers", 2);
            equippedModifiers = method(tooltips, "getModifiersOnEquipped", 4);
            iconOf = method(tooltips, "getIconForAttribute", 1);
            valueOf = method(tooltips, "getAttribute", 5);
            render = method(tooltips, "renderAttribute", 11);
            slotIcons = (ResourceLocation) Class.forName(CLIENT_UTIL).getField("GENERAL_ICONS").get(null);
            builtIn = readBuiltIn(tooltips);
            usable = !builtIn.isEmpty();
            if (usable) QualityLite.LOGGER.info("Quark's attribute row will carry the extra attributes behind the mining speed");
        } catch (Throwable ignored) {
            usable = false; // a Quark that builds its row in some other way: the values stay behind its row
        }
    }

    private static Method method(Class<?> owner, String name, int arguments) throws NoSuchMethodException {
        for (Method candidate : owner.getDeclaredMethods()) {
            if (candidate.getName().equals(name) && candidate.getParameterCount() == arguments) {
                candidate.setAccessible(true);
                return candidate;
            }
        }
        throw new NoSuchMethodException(name);
    }

    /** The attributes Quark's own file gives an icon, read from the file that comes with Quark. */
    private static Set<ResourceLocation> readBuiltIn(Class<?> quark) throws Exception {
        Set<ResourceLocation> ids = new HashSet<>();
        try (InputStream stream = defaults(quark)) {
            if (stream == null) return ids;
            JsonElement root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            for (String key : root.getAsJsonObject().keySet()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) ids.add(id);
            }
        }
        return ids;
    }

    /** The file as it comes with Quark: a resource pack that adds icons replaces it in the resource manager, so the jar is asked first. */
    private static InputStream defaults(Class<?> quark) throws Exception {
        InputStream stream = quark.getResourceAsStream(DEFAULTS);
        if (stream != null) return stream;
        List<Resource> stack = Minecraft.getInstance().getResourceManager().getResourceStack(ResourceLocation.fromNamespaceAndPath("quark", "attribute_tooltips.json"));
        return stack.isEmpty() ? null : stack.get(0).open();
    }

    private QuarkAttributeRow() {}
}
