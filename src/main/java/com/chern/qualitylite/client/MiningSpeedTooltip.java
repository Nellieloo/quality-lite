package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Mining Speed Info: the tooltip of a digging tool tells how fast it mines and how hard a block it can break (its harvest level).
 * With Quark's attribute tooltips both go into Quark's row, each with an icon (see {@link QuarkMiningRow}); otherwise (or
 * while sneaking, when Quark shows the plain lines) they are two plain lines.
 */
public final class MiningSpeedTooltip {
    /** Speed the tool has by itself and what Efficiency adds. */
    record Speed(float base, float bonus) {
        float total() { return base + bonus; }
    }

    static Speed speedOf(ItemStack stack) {
        Item item = stack.getItem();
        if (!(item instanceof DiggerItem digger)) return null;
        float base = ownSpeed(stack);
        if (base <= 0) return null;
        float bonus = 0;
        int efficiency = 0;
        var level = Minecraft.getInstance().level;
        if (level != null) {
            efficiency = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).get(Enchantments.EFFICIENCY)
                    .map(holder -> net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(holder, stack)).orElse(0);
        }
        if (base > 1 && efficiency > 0) bonus = efficiency * efficiency + 1;
        return new Speed(base, bonus);
    }

    /**
     * The speed this very stack has, asked from the stack and not from its tier: mods that retune tools (Tool Stats and
     * the like) change the item, the tier keeps the old number.
     */
    private static float ownSpeed(ItemStack stack) {
        var blocks = new net.minecraft.world.level.block.Block[]{net.minecraft.world.level.block.Blocks.STONE,
                net.minecraft.world.level.block.Blocks.OAK_PLANKS, net.minecraft.world.level.block.Blocks.DIRT,
                net.minecraft.world.level.block.Blocks.HAY_BLOCK};
        float best = 0F;
        for (var block : blocks) best = Math.max(best, stack.getDestroySpeed(block.defaultBlockState()));
        if (best > 1F) return best;
        var tool = stack.get(net.minecraft.core.component.DataComponents.TOOL);
        if (tool != null) {
            for (var rule : tool.rules()) best = Math.max(best, rule.speed().orElse(0F));
        }
        if (best > 1F) return best;
        return stack.getItem() instanceof TieredItem tiered ? tiered.getTier().getSpeed() : best;
    }

    /** The tier number of the tool (0 wood, 1 stone, 2 iron, 3 diamond, 4 netherite), or -1 when it cannot be told. */
    static int levelOf(ItemStack stack) {
        if (!(stack.getItem() instanceof DiggerItem) || !(stack.getItem() instanceof TieredItem tiered)) return -1;
        // the number is gone from the tiers: it is read from which blocks the tier cannot harvest
        var incorrect = tiered.getTier().getIncorrectBlocksForDrops();
        if (incorrect == net.minecraft.tags.BlockTags.INCORRECT_FOR_NETHERITE_TOOL) return 4;
        if (incorrect == net.minecraft.tags.BlockTags.INCORRECT_FOR_DIAMOND_TOOL) return 3;
        if (incorrect == net.minecraft.tags.BlockTags.INCORRECT_FOR_IRON_TOOL) return 2;
        if (incorrect == net.minecraft.tags.BlockTags.INCORRECT_FOR_STONE_TOOL) return 1;
        return 0;
    }

    static String format(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return "0";
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    /** The tool in the main hand, or null when there is none to compare with. */
    static ItemStack held() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        ItemStack held = mc.player.getMainHandItem();
        return held.isEmpty() ? null : held;
    }

    public static void onTooltip(ItemTooltipEvent event) {
        if (!QLConfig.miningSpeedInfo) return;
        ItemStack stack = event.getItemStack();
        Speed speed = speedOf(stack);
        if (speed == null) return;
        // inside Quark's row the values are drawn by the panel; sneaking shows the plain lines, like the rest of Quark's tooltip
        if (QLConfig.miningSpeedQuark && !Screen.hasShiftDown() && QuarkMiningRow.drawsValues()) return;
        String value = format(speed.total());
        if (speed.bonus() > 0) value += " (+" + format(speed.bonus()) + ")";
        List<Component> lines = event.getToolTip();
        int at = Math.max(0, debugLinesStart(lines, stack));
        lines.add(at, Component.literal(" ").append(Component.translatable("qualitylite.miningspeed", value)).withStyle(ChatFormatting.DARK_GREEN));
        int level = QLConfig.miningSpeedLevel ? levelOf(stack) : -1;
        if (level >= 0) lines.add(at + 1, Component.literal(" ").append(Component.translatable("qualitylite.miningspeed.level", level)).withStyle(ChatFormatting.DARK_GREEN));
    }

    /** Where the advanced-tooltip lines (item id, NBT) begin, so the values stay next to the other lines and not below the debug ones. */
    private static int debugLinesStart(List<Component> lines, ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        for (int i = lines.size() - 1; i >= 0; i--) {
            if (id.equals(lines.get(i).getString())) return i;
        }
        return lines.size();
    }

    private MiningSpeedTooltip() {}
}
