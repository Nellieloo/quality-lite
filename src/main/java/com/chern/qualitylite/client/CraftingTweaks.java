package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.QualityLite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Crafting Tweaks: three small buttons next to the crafting grid of the inventory and of the crafting table: turn the items of the
 * grid one step around, spread them evenly, put them back into the inventory. Everything is done with ordinary slot clicks, so it
 * works on any server. Idea of the mod of that name; the code and the pictures are made from scratch.
 */
public final class CraftingTweaks {
    private static final ResourceLocation BUTTONS = ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, "textures/gui/ct_buttons.png");
    private static final int SIZE = 16, PITCH = 18;

    /**
     * After a screen has been set up: puts the buttons of the crafting tweaks on the screens that have a crafting grid.
     */
    public static void onInit(Screen screen, Consumer<GuiEventListener> add, Consumer<GuiEventListener> remove, List<GuiEventListener> children) {
        if (!QLConfig.craftingTweaks || !(screen instanceof AbstractContainerScreen<?> container)) return;
        if (QLConfig.craftingYield && originalInstalled()) return;
        if (!(screen instanceof InventoryScreen && QLConfig.craftingInventory) && !(screen instanceof CraftingScreen && QLConfig.craftingTable)) return;
        List<Slot> grid = grid(container);
        if (grid.isEmpty()) return;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        for (Slot slot : grid) {
            minX = Math.min(minX, slot.x);
            minY = Math.min(minY, slot.y);
        }
        int x = minX - 1 - SIZE - 2, y = minY, row = 0;
        if (QLConfig.craftingRotate) add.accept(new Tweak(container, x, y + row++ * PITCH, 1, 4, "qualitylite.ct.rotate", () -> rotate(container, false), () -> rotate(container, true)));
        if (QLConfig.craftingBalance) add.accept(new Tweak(container, x, y + row++ * PITCH, 3, 6, "qualitylite.ct.balance", () -> balance(container), () -> spread(container)));
        if (QLConfig.craftingClear) add.accept(new Tweak(container, x, y + row * PITCH, 2, 2, "qualitylite.ct.clear", () -> clear(container), null));
    }

    private static Boolean original;

    /** The mod this one is made after: with both, the two sets of buttons would be drawn one over the other. */
    private static boolean originalInstalled() {
        if (original == null) {
            original = net.neoforged.fml.ModList.get().isLoaded("craftingtweaks");
            if (original) QualityLite.LOGGER.info("Crafting Tweaks is installed: its buttons are used, the ones of Quality Lite stay off");
        }
        return original;
    }

    /** A button with a sprite of the sheet (16x16 cells) on the usual button of the game, so it follows resource packs; it follows the window when the window moves. With Shift held it does its other thing. */
    private static final class Tweak extends Button {
        private final AbstractContainerScreen<?> screen;
        private final int dx, dy;
        private final int icon, shiftIcon;
        private final Tooltip normal, shifted;
        private boolean shownShifted;

        Tweak(AbstractContainerScreen<?> screen, int dx, int dy, int icon, int shiftIcon, String tip, Runnable action, Runnable shiftAction) {
            super(screen.getGuiLeft() + dx, screen.getGuiTop() + dy, SIZE, SIZE, Component.empty(),
                    b -> (shiftAction != null && Screen.hasShiftDown() ? shiftAction : action).run(), DEFAULT_NARRATION);
            this.screen = screen;
            this.dx = dx;
            this.dy = dy;
            this.icon = icon;
            this.shiftIcon = shiftIcon;
            this.normal = Tooltip.create(Component.translatable(tip));
            this.shifted = shiftAction == null ? normal
                    : Tooltip.create(Component.translatable(tip).append("\n").append(Component.translatable(tip + ".shift").withStyle(net.minecraft.ChatFormatting.GRAY)));
            setTooltip(normal);
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            setX(screen.getGuiLeft() + dx);
            setY(screen.getGuiTop() + dy);
            boolean shift = Screen.hasShiftDown();
            if (shift != shownShifted) {
                shownShifted = shift;
                setTooltip(shift ? shifted : normal);
            }
            int x = getX(), y = getY();
            super.renderWidget(g, mouseX, mouseY, partialTick);
            g.blit(BUTTONS, x, y, (shift ? shiftIcon : icon) * SIZE, 0, SIZE, SIZE, 256, 256);
        }
    }

    // ---- the grid -----------------------------------------------------------------------------------

    private static List<Slot> grid(AbstractContainerScreen<?> screen) {
        List<Slot> out = new ArrayList<>();
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof CraftingContainer) out.add(slot);
        }
        return out;
    }

    private static int width(List<Slot> grid) {
        return ((CraftingContainer) grid.get(0).container).getWidth();
    }

    private static boolean idle(AbstractContainerScreen<?> screen) {
        Minecraft mc = Minecraft.getInstance();
        return mc.gameMode != null && mc.player != null && screen.getMenu().getCarried().isEmpty();
    }

    private static void click(AbstractContainerScreen<?> screen, Slot slot, int button, ClickType type) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, slot.index, button, type, mc.player);
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    // ---- clear --------------------------------------------------------------------------------------

    private static void clear(AbstractContainerScreen<?> screen) {
        if (!idle(screen)) return;
        for (Slot slot : grid(screen)) {
            if (slot.hasItem()) click(screen, slot, 0, ClickType.QUICK_MOVE);
        }
    }

    // ---- balance ------------------------------------------------------------------------------------

    private static void balance(AbstractContainerScreen<?> screen) {
        if (!idle(screen)) return;
        List<Slot> grid = grid(screen);
        boolean[] done = new boolean[grid.size()];
        for (int i = 0; i < grid.size(); i++) {
            if (done[i] || !grid.get(i).hasItem()) continue;
            // the slots that hold the same kind of item
            List<Slot> group = new ArrayList<>();
            for (int j = i; j < grid.size(); j++) {
                if (!done[j] && grid.get(j).hasItem() && same(grid.get(i).getItem(), grid.get(j).getItem())) {
                    group.add(grid.get(j));
                    done[j] = true;
                }
            }
            if (group.size() > 1) balance(screen, group);
        }
    }

    private static void balance(AbstractContainerScreen<?> screen, List<Slot> group) {
        int n = group.size(), total = 0;
        int[] count = new int[n], target = new int[n];
        for (int i = 0; i < n; i++) {
            count[i] = group.get(i).getItem().getCount();
            total += count[i];
        }
        for (int i = 0; i < n; i++) target[i] = total / n + (i < total % n ? 1 : 0);
        // a slot that has more than its share gives to one that has less: pick the stack up, put single items down, put the rest back
        for (int from = 0; from < n; from++) {
            for (int to = 0; to < n && count[from] > target[from]; to++) {
                int move = Math.min(count[from] - target[from], target[to] - count[to]);
                if (move <= 0) continue;
                click(screen, group.get(from), 0, ClickType.PICKUP);
                for (int k = 0; k < move; k++) click(screen, group.get(to), 1, ClickType.PICKUP);
                click(screen, group.get(from), 0, ClickType.PICKUP);
                count[from] -= move;
                count[to] += move;
            }
        }
    }

    /** Shift on the balance button: the items of the grid (all of one kind) are spread over every cell, as for a bale of hay. */
    private static void spread(AbstractContainerScreen<?> screen) {
        if (!idle(screen)) return;
        List<Slot> grid = grid(screen);
        ItemStack kind = ItemStack.EMPTY;
        for (Slot slot : grid) {
            if (!slot.hasItem()) continue;
            if (kind.isEmpty()) kind = slot.getItem();
            else if (!same(kind, slot.getItem())) return;
        }
        if (kind.isEmpty()) return;
        balance(screen, grid);
    }

    // ---- rotate -------------------------------------------------------------------------------------

    private static void rotate(AbstractContainerScreen<?> screen, boolean backwards) {
        if (!idle(screen)) return;
        List<Slot> grid = grid(screen);
        int w = width(grid), h = grid.size() / w;
        if (w < 2 || h < 2) return;
        // the border of the grid, clockwise
        List<Slot> ring = new ArrayList<>();
        for (int c = 0; c < w; c++) ring.add(grid.get(c));
        for (int r = 1; r < h; r++) ring.add(grid.get(r * w + w - 1));
        for (int c = w - 2; c >= 0; c--) ring.add(grid.get((h - 1) * w + c));
        for (int r = h - 2; r >= 1; r--) ring.add(grid.get(r * w));
        if (backwards) java.util.Collections.reverse(ring);
        int n = ring.size();
        boolean any = false;
        for (int i = 0; i < n; i++) {
            ItemStack before = ring.get((i + n - 1) % n).getItem(), here = ring.get(i).getItem();
            if (!before.isEmpty() || !here.isEmpty()) any = true;
            // two neighbours of one kind would merge when the cursor swaps with them
            if (!before.isEmpty() && !here.isEmpty() && same(before, here)) return;
        }
        if (!any) return;
        // the last item goes to the cursor, then the cursor swaps with the slots one after another: every slot gets its predecessor's item
        if (ring.get(n - 1).hasItem()) click(screen, ring.get(n - 1), 0, ClickType.PICKUP);
        for (int i = 0; i < n; i++) click(screen, ring.get(i), 0, ClickType.PICKUP);
    }

    private CraftingTweaks() {}
}
