package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Animates items that move between slots (and from the cursor into a slot).
 * <p>
 * Every frame the contents of the open menu are compared with the previous frame. A slot whose stack grew is
 * paired with the slots (or the cursor) that lost the same item, and a ghost of the moved items flies from the
 * source to the destination while the destination keeps showing its old content.
 */
public final class SwapAnimator {
    private static final long BASE_MILLIS = 333;

    private static final class Anim {
        final Slot dest;
        final Slot fromSlot;         // null when the item came from the cursor
        final int fromX, fromY;      // absolute screen position of the cursor item (used when fromSlot == null)
        final ItemStack stack;       // count = amount that is in flight
        final long start;

        Anim(Slot dest, Slot fromSlot, int fromX, int fromY, ItemStack stack, long start) {
            this.dest = dest;
            this.fromSlot = fromSlot;
            this.fromX = fromX;
            this.fromY = fromY;
            this.stack = stack;
            this.start = start;
        }
    }

    private static final List<Anim> ANIMS = new ArrayList<>();
    private static AbstractContainerScreen<?> screen;
    private static AbstractContainerMenu menu;
    private static ItemStack[] previous = new ItemStack[0];     // one entry per slot, plus the cursor at the end
    private static Slot[] previousSlots = new Slot[0];          // the creative screen swaps its slot objects on a tab change

    /** The creative item list is not a real inventory: its slots change when the list scrolls, so they never animate. */
    private static boolean ignored(Slot slot, boolean creative) {
        return creative && !(slot.container instanceof Inventory);
    }

    private static boolean sameSlots(List<Slot> slots) {
        if (previousSlots.length != slots.size()) return false;
        for (int i = 0; i < previousSlots.length; i++) if (previousSlots[i] != slots.get(i)) return false;
        return true;
    }

    /** Called at the start of AbstractContainerScreen#render. */
    public static void update(AbstractContainerScreen<?> current, int leftPos, int topPos, int mouseX, int mouseY) {
        if (!QLConfig.swapEnabled) {
            reset(null);
            return;
        }
        boolean creative = current instanceof CreativeModeInventoryScreen;
        AbstractContainerMenu m = current.getMenu();
        List<Slot> slots = m.slots;
        int n = slots.size();
        if (current != screen || m != menu || previous.length != n + 1 || !sameSlots(slots)) {
            reset(current);
            snapshot(m, n);
            return;
        }

        int[] lost = null, gained = null;
        for (int i = 0; i <= n; i++) {
            if (i < n && ignored(slots.get(i), creative)) continue;
            ItemStack now = i < n ? slots.get(i).getItem() : m.getCarried();
            ItemStack before = previous[i];
            if (ItemStack.isSameItemSameComponents(before, now) && before.getCount() == now.getCount()) continue;
            if (lost == null) {
                lost = new int[n + 1];
                gained = new int[n + 1];
            }
            if (ItemStack.isSameItemSameComponents(before, now)) {
                int d = now.getCount() - before.getCount();
                if (d > 0) gained[i] = d; else lost[i] = -d;
            } else {
                if (!before.isEmpty()) lost[i] = before.getCount();
                if (!now.isEmpty()) gained[i] = now.getCount();
            }
        }

        if (lost != null) {
            long nowMs = System.nanoTime() / 1_000_000L;
            for (int dest = 0; dest < n; dest++) {
                if (gained[dest] <= 0) continue;
                ItemStack arrived = slots.get(dest).getItem();
                // the cursor is not a source: an item you put into a slot yourself does not fly there
                for (int src = 0; src < n && gained[dest] > 0; src++) {
                    if (lost[src] <= 0 || src == dest) continue;
                    ItemStack gone = previous[src];
                    if (!ItemStack.isSameItemSameComponents(gone, arrived)) continue;
                    int take = Math.min(gained[dest], lost[src]);
                    gained[dest] -= take;
                    lost[src] -= take;
                    boolean fromCursor = src == n;
                    ANIMS.add(new Anim(slots.get(dest), fromCursor ? null : slots.get(src), mouseX - 8, mouseY - 8, arrived.copyWithCount(take), nowMs));
                }
            }
            snapshot(m, n);
        }
    }

    /** What the slot should show right now: the stacks that are still in flight are not drawn yet. */
    public static ItemStack displayStack(Slot slot, ItemStack actual) {
        if (ANIMS.isEmpty() || actual.isEmpty()) return actual;
        long now = System.nanoTime() / 1_000_000L;
        long duration = duration();
        int hidden = 0;
        for (Anim a : ANIMS) {
            if (a.dest == slot && now - a.start < duration) hidden += a.stack.getCount();
        }
        if (hidden == 0) return actual;
        int left = actual.getCount() - hidden;
        return left <= 0 ? ItemStack.EMPTY : actual.copyWithCount(left);
    }

    /** Called at the end of AbstractContainerScreen#render (before subclasses draw their tooltip). */
    public static void renderGhosts(GuiGraphics g, AbstractContainerScreen<?> current, int leftPos, int topPos, Font font) {
        if (ANIMS.isEmpty() || current != screen) return;
        long now = System.nanoTime() / 1_000_000L;
        long duration = duration();
        List<Slot> slots = current.getMenu().slots;
        for (int i = ANIMS.size() - 1; i >= 0; i--) {
            Anim a = ANIMS.get(i);
            long elapsed = now - a.start;
            if (elapsed >= duration) {
                ANIMS.remove(i);
                continue;
            }
            Slot dest = a.dest;
            float fromX = a.fromX, fromY = a.fromY;
            if (a.fromSlot != null) {
                fromX = leftPos + a.fromSlot.x;
                fromY = topPos + a.fromSlot.y;
            }
            float toX = leftPos + dest.x, toY = topPos + dest.y;
            float t = (float) elapsed / duration;
            float e = ((-t + 1.5f) * t + 0.5f) * t;           // ease curve of the original mod: -t^3 + 1.5t^2 + 0.5t
            g.pose().pushPose();
            g.pose().translate(fromX + (toX - fromX) * e, fromY + (toY - fromY) * e, 232.0f);
            g.renderItem(a.stack, 0, 0);
            g.renderItemDecorations(font, a.stack, 0, 0);
            g.pose().popPose();
        }
    }

    private static long duration() {
        return Math.max(20L, BASE_MILLIS * 100L / Math.max(10, QLConfig.swapSpeedPercent));
    }

    private static void snapshot(AbstractContainerMenu m, int n) {
        if (previous.length != n + 1) previous = new ItemStack[n + 1];
        for (int i = 0; i < n; i++) previous[i] = m.slots.get(i).getItem().copy();
        previous[n] = m.getCarried().copy();
        previousSlots = m.slots.toArray(new Slot[0]);
    }

    private static void reset(AbstractContainerScreen<?> next) {
        ANIMS.clear();
        screen = next;
        menu = next == null ? null : next.getMenu();
        previous = new ItemStack[0];
        previousSlots = new Slot[0];
    }

    private SwapAnimator() {}
}
