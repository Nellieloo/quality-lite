package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.QualityLite;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import org.joml.Matrix4f;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * The mining speed and the harvest level inside Quark's attribute tooltip: right behind the values Quark shows itself, on the same
 * row, each with an icon and Quark's green/red arrow against the tool in the main hand. Quark is never a compile-time dependency:
 * its attribute panel is found by name and wrapped (Quark hands the panel out through the tooltip component factory, so a wrapper
 * registered after Quark's own takes its place), and nothing of Quark's code is touched. When anything looks different from what is
 * expected the plain tooltip lines are used instead.
 */
public final class QuarkMiningRow {
    private static final String MODULE = "org.violetmoon.quark.content.client.module.ImprovedTooltipsModule";
    private static final String PANEL = "org.violetmoon.quark.content.client.tooltip.AttributeTooltips$AttributeComponent";
    private static final String QUARK_CLIENT = "org.violetmoon.quark.base.QuarkClient";

    private static final ResourceLocation SPEED_ICON = ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, "textures/gui/mining_speed.png");
    private static final ResourceLocation LEVEL_ICON = ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, "textures/gui/harvest_level.png");
    private static final ResourceLocation UPGRADE = ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, "textures/gui/upgrade.png");
    private static final ResourceLocation DOWNGRADE = ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, "textures/gui/downgrade.png");

    /** Quark draws its values one pixel above the row's y, leaves this gap after a value, and the text 12 pixels right of the icon. */
    static final int ROW_OFFSET = 1, GAP = 8, IMAGE = 9, ARROW = 13, TEXT_OFFSET = 12;

    private static boolean lookedUp;
    private static Class<?> moduleClass, panelClass;
    private static Method stackAccessor;
    private static Field tickerTotal;
    private static Object ticker;
    private static boolean active;

    /** Hands the loader a wrapper for Quark's panel. It runs last on purpose so it wins over the registration Quark does. */
    public static void onRegisterFactories(RegisterClientTooltipComponentFactoriesEvent event) {
        lookUp();
        if (panelClass != null) register(event, panelClass.asSubclass(TooltipComponent.class));
    }

    private static <T extends TooltipComponent> void register(RegisterClientTooltipComponentFactoriesEvent event, Class<T> panel) {
        event.register(panel, QuarkMiningRow::wrap);
    }

    private static <T extends TooltipComponent> ClientTooltipComponent wrap(T component) {
        ClientTooltipComponent panel = (ClientTooltipComponent) component;
        if (!QLConfig.miningSpeedInfo || !QLConfig.miningSpeedQuark) return panel;
        try {
            ItemStack stack = (ItemStack) stackAccessor.invoke(component);
            if (stack != null && width(stack, Minecraft.getInstance().font) > 0) return new Panel(panel, stack);
        } catch (Throwable ignored) {
        }
        return panel;
    }

    private static void lookUp() {
        if (lookedUp) return;
        lookedUp = true;
        try {
            moduleClass = Class.forName(MODULE);
            panelClass = Class.forName(PANEL);
            stackAccessor = panelClass.getMethod("stack");
            QualityLite.LOGGER.info("Quark found: its attribute panel will carry the mining speed");
        } catch (Throwable ignored) {
            moduleClass = null;
            panelClass = null;
            return;
        }
        try {
            Class<?> quark = Class.forName(QUARK_CLIENT);
            Field field = quark.getField("ticker");
            ticker = field.get(null);
            tickerTotal = field.getType().getField("total");
        } catch (Throwable ignored) {
            tickerTotal = null;
        }
    }

    private static boolean flag(String name, boolean fallback) {
        try {
            return moduleClass.getField(name).getBoolean(null);
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    /** Whether the values really end up in Quark's panel: Quark draws its attribute tooltips and the panel was drawn at least once. */
    static boolean drawsValues() {
        lookUp();
        return moduleClass != null && active && flag("attributeTooltips", true);
    }

    /** Quark moves its arrows one pixel down for half of every 20 ticks; the same clock keeps both arrows on one pixel. */
    private static int arrowOffset() {
        if (!flag("animateUpDownArrows", true) || tickerTotal == null) return 0;
        try {
            return tickerTotal.getFloat(ticker) % 20F < 10F ? 1 : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    // ---- the values ---------------------------------------------------------------------------------

    private record Value(ResourceLocation icon, Component text, int comparison) {}

    private static ChatFormatting color(int comparison) {
        return comparison > 0 ? ChatFormatting.GREEN : comparison < 0 ? ChatFormatting.RED : ChatFormatting.WHITE;
    }

    private static List<Value> values(ItemStack stack) {
        List<Value> values = new ArrayList<>(2);
        MiningSpeedTooltip.Speed speed = MiningSpeedTooltip.speedOf(stack);
        if (speed == null) return values;
        ItemStack held = MiningSpeedTooltip.held();
        int comparison = 0;
        MiningSpeedTooltip.Speed other = held == null ? null : MiningSpeedTooltip.speedOf(held);
        if (other != null) comparison = Float.compare(speed.total(), other.total());
        values.add(new Value(SPEED_ICON, Component.literal(MiningSpeedTooltip.format(speed.total())).withStyle(color(comparison)), comparison));
        int level = QLConfig.miningSpeedLevel ? MiningSpeedTooltip.levelOf(stack) : -1;
        if (level >= 0) {
            int heldLevel = held == null ? -1 : MiningSpeedTooltip.levelOf(held);
            int levelComparison = heldLevel < 0 ? 0 : Integer.compare(level, heldLevel);
            values.add(new Value(LEVEL_ICON, Component.literal(Integer.toString(level)).withStyle(color(levelComparison)), levelComparison));
        }
        return values;
    }

    private static int advance(Font font, Value value) {
        return TEXT_OFFSET + font.width(value.text()) + GAP;
    }

    /** How much room the values need, so that the tooltip is wide enough. */
    static int width(ItemStack stack, Font font) {
        int width = 0;
        for (Value value : values(stack)) width += advance(font, value);
        return Math.max(0, width - GAP);
    }

    /** Draws the values from x on and returns where the next icon of the row goes. */
    static int renderValues(ItemStack stack, Font font, int x, int tooltipY, GuiGraphics graphics) {
        // Quark draws nothing while sneak is held (the plain lines are shown then), and neither do the values
        if (Screen.hasShiftDown()) return x;
        List<Value> values = values(stack);
        if (values.isEmpty()) return x;
        if (!active) QualityLite.LOGGER.info("Mining speed values are now drawn inside Quark's attribute panel");
        active = true;
        int y = tooltipY - ROW_OFFSET;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 500);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        for (Value value : values) {
            graphics.blit(value.icon(), x, y, 0, 0, IMAGE, IMAGE, IMAGE, IMAGE);
            if (value.comparison() != 0) {
                graphics.blit(value.comparison() > 0 ? UPGRADE : DOWNGRADE, x - 2, y - 2 + arrowOffset(), 0, 0, ARROW, ARROW, ARROW, ARROW);
            }
            graphics.drawString(font, value.text(), x + TEXT_OFFSET, y + 1, -1);
            x += advance(font, value);
        }
        pose.popPose();
        return x;
    }

    // ---- the wrapper --------------------------------------------------------------------------------

    /** Quark's attribute panel plus the values behind it. */
    private static final class Panel implements TooltipComponent, ClientTooltipComponent {
        private final ClientTooltipComponent panel;
        private final ItemStack stack;

        Panel(ClientTooltipComponent panel, ItemStack stack) {
            this.panel = panel;
            this.stack = stack;
        }

        @Override
        public int getHeight() {
            return panel.getHeight();
        }

        @Override
        public int getWidth(Font font) {
            return panel.getWidth(font) + GAP + width(stack, font);
        }

        @Override
        public void renderText(Font font, int x, int y, Matrix4f pose, MultiBufferSource.BufferSource buffers) {
            panel.renderText(font, x, y, pose, buffers);
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            if (QuarkAttributeRow.available() && QuarkAttributeRow.render(panel, stack, font, x, y, graphics)) return;
            panel.renderImage(font, x, y, graphics);
            renderValues(stack, font, x + panel.getWidth(font) + GAP, y, graphics);
        }
    }

    private QuarkMiningRow() {}
}
