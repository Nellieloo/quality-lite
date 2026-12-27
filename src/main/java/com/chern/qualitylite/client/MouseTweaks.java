package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.mixin.client.ContainerScreenInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.HashSet;
import java.util.Set;

/** Mouse Tweaks: dragging and wheel helpers for inventory screens. Drag handling is driven by MouseTweaksMixin. */
public final class MouseTweaks {
    private static final Set<Slot> VISITED = new HashSet<>();
    private static int dragButton = -1;
    private static boolean rmbIntercepted;
    /** Slot under the cursor at the previous step of a shift drag: only a change of slot triggers a move. */
    private static Slot lastSlot;
    private static double lastX, lastY;

    public static boolean active(Object screen) {
        return QLConfig.mouseTweaks && screen instanceof AbstractContainerScreen;
    }

    public static Slot slotAt(AbstractContainerScreen<?> screen, double x, double y) {
        int left = screen.getGuiLeft(), top = screen.getGuiTop();
        for (Slot slot : screen.getMenu().slots) {
            if (!slot.isActive()) continue;
            if (x >= left + slot.x - 1 && x < left + slot.x + 17 && y >= top + slot.y - 1 && y < top + slot.y + 17) return slot;
        }
        return null;
    }

    private static void click(AbstractContainerScreen<?> screen, Slot slot, int button, ClickType type) {
        ((ContainerScreenInvoker) screen).ql$slotClicked(slot, slot.index, button, type);
    }

    private static boolean canPlaceOne(Slot slot, ItemStack carried) {
        if (!slot.mayPlace(carried)) return false;
        ItemStack in = slot.getItem();
        return in.isEmpty() || (ItemStack.isSameItemSameComponents(in, carried) && in.getCount() < slot.getMaxStackSize(carried));
    }

    // ---- dragging ---------------------------------------------------------------------------------

    /** Mouse pressed. Returns true when the press was handled here and vanilla must not see it. */
    public static boolean onPress(AbstractContainerScreen<?> screen, double mx, double my, int button) {
        VISITED.clear();
        lastSlot = null;
        dragButton = -1;
        rmbIntercepted = false;
        lastX = mx;
        lastY = my;
        ItemStack carried = screen.getMenu().getCarried();
        Slot slot = slotAt(screen, mx, my);
        if (button == 1 && QLConfig.mtRmb && !carried.isEmpty() && slot != null && canPlaceOne(slot, carried)) {
            dragButton = 1;
            rmbIntercepted = true;
            VISITED.add(slot);
            click(screen, slot, 1, ClickType.PICKUP);
            return true;
        }
        if (button == 0) {
            boolean shiftMove = carried.isEmpty() && QLConfig.mtLmbShift && Screen.hasShiftDown();
            boolean collect = !carried.isEmpty() && QLConfig.mtLmbItem;
            if (shiftMove || collect) {
                dragButton = 0;
                if (slot != null) VISITED.add(slot);
                lastSlot = slot;
            }
        }
        return false;
    }

    /** Mouse dragged. Returns true when vanilla's own drag-to-distribute has to be cancelled. */
    public static boolean onDrag(AbstractContainerScreen<?> screen, double mx, double my, int button) {
        if (dragButton != button) return false;
        boolean abort = false;
        double dx = mx - lastX, dy = my - lastY;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / 4.0));
        for (int i = 1; i <= steps; i++) {
            Slot slot = slotAt(screen, lastX + dx * i / steps, lastY + dy * i / steps);
            if (slot == null) continue;
            if (button == 0 && screen.getMenu().getCarried().isEmpty()) {
                // shift drag: a slot may be crossed again and again, it counts every time the cursor enters it anew
                if (slot == lastSlot) continue;
                lastSlot = slot;
            } else if (!VISITED.add(slot)) {
                continue;
            }
            abort |= visit(screen, slot, button);
        }
        lastX = mx;
        lastY = my;
        return abort;
    }

    /** Mouse released. Returns true when the release belongs to a drag handled here. */
    public static boolean onRelease(int button) {
        boolean mine = rmbIntercepted && button == 1;
        if (button == dragButton || mine) {
            dragButton = -1;
            rmbIntercepted = false;
            lastSlot = null;
            VISITED.clear();
        }
        return mine;
    }

    private static boolean visit(AbstractContainerScreen<?> screen, Slot slot, int button) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack carried = screen.getMenu().getCarried();
        if (button == 1) {
            if (QLConfig.mtRmb && rmbIntercepted && !carried.isEmpty() && canPlaceOne(slot, carried)) {
                click(screen, slot, 1, ClickType.PICKUP);
            }
            return false;
        }
        if (carried.isEmpty()) {
            if (QLConfig.mtLmbShift && Screen.hasShiftDown() && slot.hasItem() && slot.mayPickup(mc.player)) {
                click(screen, slot, 0, ClickType.QUICK_MOVE);
            }
            return false;
        }
        if (QLConfig.mtLmbItem && slot.hasItem() && ItemStack.isSameItemSameComponents(slot.getItem(), carried)
                && slot.mayPickup(mc.player) && slot.mayPlace(carried)
                && slot.getItem().getCount() <= carried.getMaxStackSize() - carried.getCount()) {
            // a left click merges the cursor into the slot, a second one lifts the merged stack
            click(screen, slot, 0, ClickType.PICKUP);
            if (screen.getMenu().getCarried().isEmpty()) click(screen, slot, 0, ClickType.PICKUP);
            return true;
        }
        return false;
    }

    // ---- wheel ------------------------------------------------------------------------------------

    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!QLConfig.mouseTweaks || !QLConfig.mtWheel || !active(event.getScreen())) return;
        if (event.getScreen() instanceof CreativeModeInventoryScreen) return;     // the wheel scrolls the item list there
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) event.getScreen();
        AbstractContainerMenu menu = screen.getMenu();
        double delta = event.getScrollDeltaY();
        if (delta == 0 || !menu.getCarried().isEmpty()) return;
        Slot hovered = slotAt(screen, event.getMouseX(), event.getMouseY());
        if (hovered == null || !hovered.hasItem()) return;
        boolean push = (delta > 0) == (QLConfig.mtWheelDir == QLConfig.WheelDirection.NORMAL);
        boolean moved = push ? pushOne(screen, hovered) : pullOne(screen, hovered);
        if (moved) event.setCanceled(true);
    }

    /** Player storage (main inventory and hotbar) against everything else on the screen. */
    private static boolean isPlayerStorage(Slot slot) {
        return slot.container instanceof Inventory && slot.getContainerSlot() < 36;
    }

    private static boolean pushOne(AbstractContainerScreen<?> screen, Slot from) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack stack = from.getItem();
        if (!from.mayPickup(mc.player) || !from.mayPlace(stack)) return false;
        boolean fromPlayer = isPlayerStorage(from);
        Slot target = null;
        for (Slot s : screen.getMenu().slots) {   // stacks that can still grow first, then empty slots
            if (s == from || isPlayerStorage(s) == fromPlayer || !s.isActive() || !s.hasItem()) continue;
            if (canPlaceOne(s, stack)) { target = s; break; }
        }
        if (target == null) {
            for (Slot s : screen.getMenu().slots) {
                if (s == from || isPlayerStorage(s) == fromPlayer || !s.isActive() || s.hasItem()) continue;
                if (canPlaceOne(s, stack)) { target = s; break; }
            }
        }
        if (target == null) return false;
        transferOne(screen, from, target);
        return true;
    }

    private static boolean pullOne(AbstractContainerScreen<?> screen, Slot into) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack stack = into.getItem();
        if (!canPlaceOne(into, stack)) return false;
        boolean intoPlayer = isPlayerStorage(into);
        for (Slot s : screen.getMenu().slots) {
            if (s == into || isPlayerStorage(s) == intoPlayer || !s.isActive() || !s.hasItem()) continue;
            if (ItemStack.isSameItemSameComponents(s.getItem(), stack) && s.mayPickup(mc.player) && s.mayPlace(s.getItem())) {
                transferOne(screen, s, into);
                return true;
            }
        }
        return false;
    }

    /** Lifts the whole stack, drops one item into the target and puts the rest back. */
    private static void transferOne(AbstractContainerScreen<?> screen, Slot from, Slot to) {
        click(screen, from, 0, ClickType.PICKUP);
        click(screen, to, 1, ClickType.PICKUP);
        if (!screen.getMenu().getCarried().isEmpty()) click(screen, from, 0, ClickType.PICKUP);
    }

    private MouseTweaks() {}
}
