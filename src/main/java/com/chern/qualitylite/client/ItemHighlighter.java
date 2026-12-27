package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Marks the items that have just arrived in the inventory (the idea of Item Highlighter). A slot is marked when the player
 * owns more of its item than a tick before, so sorting and moving things around marks nothing. Pointing at the slot (or
 * holding the hotbar slot for a moment) takes the mark away.
 */
public final class ItemHighlighter {
    private static final ResourceLocation MARK = ResourceLocation.fromNamespaceAndPath("qualitylite", "textures/gui/new_item.png");
    private static final int SLOTS = 36;

    private static final Set<Integer> marked = new HashSet<>();
    private static final Item[] items = new Item[SLOTS];
    private static final int[] counts = new int[SLOTS];
    private static Map<Item, Integer> totals = new HashMap<>();
    private static LocalPlayer owner;
    private static int warmup, heldTicks, heldSlot;

    public static void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !QLConfig.itemHighlighter) {
            owner = null;
            marked.clear();
            return;
        }
        if (player != owner) { // joined or respawned: the inventory takes a moment to arrive, nothing in it is new
            owner = player;
            warmup = 40;
            marked.clear();
        }
        Inventory inventory = player.getInventory();
        Map<Item, Integer> now = new HashMap<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) add(now, inventory.getItem(i));
        add(now, player.containerMenu.getCarried());
        for (int i = 1; i <= 4; i++) add(now, player.inventoryMenu.getSlot(i).getItem()); // the own crafting grid
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = inventory.getItem(i);
            Item item = stack.isEmpty() ? null : stack.getItem();
            if (item != items[i]) marked.remove(i);
            if (warmup == 0 && item != null && now.get(item) > totals.getOrDefault(item, 0)
                    && (item != items[i] || stack.getCount() > counts[i])) marked.add(i);
            items[i] = item;
            counts[i] = stack.getCount();
        }
        totals = now;
        if (warmup > 0) warmup--;
        if (inventory.selected != heldSlot) {
            heldSlot = inventory.selected;
            heldTicks = 0;
        }
        if (Minecraft.getInstance().screen == null && ++heldTicks > 40) marked.remove(heldSlot);
    }

    private static void add(Map<Item, Integer> into, ItemStack stack) {
        if (!stack.isEmpty()) into.merge(stack.getItem(), stack.getCount(), Integer::sum);
    }

    /** The pointer is over this slot. */
    public static void seen(Slot slot) {
        if (slot != null && slot.container instanceof Inventory) marked.remove(slot.getContainerSlot());
    }

    public static void draw(GuiGraphics graphics, Slot slot) {
        if (slot.container instanceof Inventory && marked.contains(slot.getContainerSlot())) draw(graphics, slot.x, slot.y);
    }

    public static void drawHotbar(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (marked.isEmpty() || mc.options.hideGui || mc.player == null || mc.player.isSpectator()) return;
        for (int i = 0; i < 9; i++) {
            if (marked.contains(i)) draw(graphics, graphics.guiWidth() / 2 - 88 + i * 20, graphics.guiHeight() - 19);
        }
    }

    private static void draw(GuiGraphics graphics, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        // a slow pulse
        int lift = System.currentTimeMillis() % 1000 < 500 ? 0 : 1;
        graphics.blit(MARK, x - 1, y - 1 - lift, 0, 0, 7, 7, 7, 7);
        graphics.pose().popPose();
    }

    private ItemHighlighter() {}
}
