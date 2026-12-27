package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The description of an effect in a tooltip when the pointer is over its icon in the inventory (idea of Effect Insights).
 * Descriptions are read from the language files in the formats of Effect Insights ("&lt;effect key&gt;.desc"), Just Enough Effect Descriptions
 * ("&lt;effect key&gt;.description") and Potion Descriptions ("description.&lt;effect key&gt;"), so the texts of other mods and packs work.
 */
public final class EffectInsights {
    private static boolean valid, compact;
    private static int offset;
    private static Boolean original;

    private static boolean realOneInstalled() {
        if (original == null) original = net.neoforged.fml.ModList.get().isLoaded("effectdescriptions") || net.neoforged.fml.ModList.get().isLoaded("effectinsights");
        return original;
    }

    public static void onFrame(ScreenEvent.Render.Pre e) {
        valid = false;
    }

    /** The place of the effect widgets, as the screen has settled it (other mods may move them). */
    public static void onEffects(ScreenEvent.RenderInventoryMobEffects e) {
        compact = e.isCompact();
        offset = e.getHorizontalOffset();
        valid = true;
    }

    public static void onRender(ScreenEvent.Render.Post e) {
        if (!valid || !QLConfig.effectInsights || realOneInstalled() || !(e.getScreen() instanceof EffectRenderingInventoryScreen<?> screen)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        List<MobEffectInstance> effects = new ArrayList<>();
        for (MobEffectInstance instance : mc.player.getActiveEffects()) {
            if (net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions.of(instance.getEffect().value()).isVisibleInInventory(instance)) effects.add(instance);
        }
        if (effects.isEmpty()) return;
        effects.sort(null);
        int step = effects.size() > 5 ? 132 / (effects.size() - 1) : 33;
        int mx = e.getMouseX(), my = e.getMouseY();
        if (mx < offset || mx > offset + (compact ? 33 : 121)) return;
        int y = ((AbstractContainerScreen<?>) screen).getGuiTop();
        MobEffectInstance hovered = null;
        for (MobEffectInstance instance : effects) {
            if (my >= y && my <= y + step) hovered = instance;
            y += step;
        }
        if (hovered == null) return;

        List<FormattedCharSequence> lines = new ArrayList<>();
        if (QLConfig.effectInsightsName || compact) lines.add(name(mc, hovered).getVisualOrderText());
        String key = hovered.getDescriptionId();
        Language language = Language.getInstance();
        String descriptionKey = language.has(key + ".desc") ? key + ".desc"
                : language.has(key + ".description") ? key + ".description"
                : language.has("description." + key) ? "description." + key : null;
        if (descriptionKey != null) {
            lines.addAll(mc.font.split(Component.translatable(descriptionKey).withStyle(ChatFormatting.GRAY), Math.max(100, QLConfig.effectInsightsWidth)));
        }
        String id = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(hovered.getEffect().value()).toString();
        if (QLConfig.effectInsightsMod) {
            String ns = id.substring(0, id.indexOf(':'));
            Component modName = net.neoforged.fml.ModList.get().getModContainerById(ns).map(c -> (Component) Component.literal(c.getModInfo().getDisplayName()).withStyle(ChatFormatting.BLUE)).orElse(null);
            if (modName != null) lines.add(modName.getVisualOrderText());
        }
        if (QLConfig.effectInsightsId) lines.add(Component.literal(id).withStyle(ChatFormatting.DARK_GRAY).getVisualOrderText());
        if (lines.size() <= (compact ? 1 : 0)) return;
        e.getGuiGraphics().renderTooltip(mc.font, lines, mx, my);
    }

    private static MutableComponent name(Minecraft mc, MobEffectInstance instance) {
        MutableComponent name = Component.translatable(instance.getDescriptionId());
        int amplifier = instance.getAmplifier();
        if (amplifier >= 1 && amplifier <= 9) name.append(CommonComponents.SPACE).append(Component.translatable("enchantment.level." + (amplifier + 1)));
        if (!instance.isInfiniteDuration()) name.append(" (").append(MobEffectUtil.formatDuration(instance, 1.0F, mc.level.tickRateManager().tickrate())).append(")");
        return name.withStyle(instance.getEffect().value().getCategory().getTooltipFormatting());
    }

    private EffectInsights() {}
}
