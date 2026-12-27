package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Method;

/**
 * Walking, running, jumping and sneaking with a screen open (idea of InvMove and InvMoveCompats): while a screen that allows it is open,
 * the movement keys are read from the keyboard every tick. Nothing moves while you type into a text field, including the search of EMI and REI.
 */
public final class InvMove {
    private static boolean active;

    /** Is the key one of those that move the player, while this feature has the screen open (the key conflict context of Forge would say "not in game"). */
    public static boolean moves(KeyMapping key) {
        if (!active) return false;
        Minecraft mc = Minecraft.getInstance();
        return key == mc.options.keyUp || key == mc.options.keyDown || key == mc.options.keyLeft || key == mc.options.keyRight
                || key == mc.options.keyJump || key == mc.options.keyShift || key == mc.options.keySprint;
    }

    private static KeyMapping[] keys(Minecraft mc) {
        return new KeyMapping[]{mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump, mc.options.keyShift, mc.options.keySprint};
    }

    public static void onTick() {
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.screen;
        boolean on = QLConfig.invMove && mc.player != null && screen != null && allowed(screen) && !typing(screen) && !ponderTooltip();
        if (on) {
            long window = mc.getWindow().getWindow();
            for (KeyMapping key : keys(mc)) {
                InputConstants.Key bound = key.getKey();
                boolean down = bound.getType() == InputConstants.Type.KEYSYM ? InputConstants.isKeyDown(window, bound.getValue())
                        : bound.getType() == InputConstants.Type.MOUSE && GLFW.glfwGetMouseButton(window, bound.getValue()) == GLFW.GLFW_PRESS;
                key.setDown(down);
            }
            active = true;
        } else if (active) {
            active = false;
            if (mc.screen != null) for (KeyMapping key : keys(mc)) key.setDown(false);
        }
    }

    // ---- Ponder of Create: the "hold W to ponder" tooltip of an item must not make the player walk
    private static java.util.List<java.lang.reflect.Field> ponderStacks;
    /** When the tooltip that offers to ponder was drawn last. */
    private static long ponderShown;

    /** Runs after Ponder has added its line. Ponder keeps its field after the cursor has left, so the time of the tooltip is kept here. */
    public static void onTooltip(net.minecraft.world.item.ItemStack stack) {
        if (ponderStacks == null) {
            ponderStacks = new java.util.ArrayList<>();
            for (String name : new String[]{"net.createmod.ponder.foundation.PonderTooltipHandler",
                    "com.simibubi.create.foundation.ponder.PonderTooltipHandler"}) {
                try {
                    java.lang.reflect.Field field = Class.forName(name).getDeclaredField("trackingStack");
                    field.setAccessible(true);
                    ponderStacks.add(field);
                } catch (Throwable ignored) {}
            }
        }
        for (java.lang.reflect.Field field : ponderStacks) {
            try {
                if (field.get(null) instanceof net.minecraft.world.item.ItemStack tracked && !tracked.isEmpty() && stack.is(tracked.getItem())) {
                    ponderShown = net.minecraft.Util.getMillis();
                }
            } catch (Throwable ignored) {}
        }
    }

    private static boolean ponderTooltip() {
        return net.minecraft.Util.getMillis() - ponderShown < 250L;
    }

    private static boolean allowed(Screen screen) {
        if (screen.isPauseScreen()) return false;
        boolean container = screen instanceof AbstractContainerScreen;
        if (!(container ? QLConfig.invMoveContainers : QLConfig.invMoveOthers)) return false;
        String name = screen.getClass().getName();
        // Ponder of Create reads W, A, S and D itself: the player must stand still
        if (name.startsWith("net.createmod.ponder.") || name.startsWith("com.simibubi.create.foundation.ponder.")) return false;
        String menu = null;
        for (String entry : QLConfig.invMoveBlocked) {
            if (entry.indexOf(':') >= 0 && entry.indexOf('.') < 0) {
                if (menu == null) menu = menuId(screen);
                if (entry.equals(menu)) return false;
            } else if (name.startsWith(entry)) {
                return false;
            }
        }
        return true;
    }

    /** The id of the menu type of a container screen (minecraft:anvil...), the inventory itself is minecraft:inventory. */
    private static String menuId(Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?> container)) return "";
        try {
            var id = net.minecraftforge.registries.ForgeRegistries.MENU_TYPES.getKey(container.getMenu().getType());
            return id == null ? "" : id.toString();
        } catch (RuntimeException e) {
            return "minecraft:inventory";
        }
    }

    /** A text field takes the keys: the fields of the screen itself, and the search of the overlays of other mods. */
    private static boolean typing(Screen screen) {
        if (screen instanceof BookEditScreen || screen instanceof AbstractSignEditScreen) return true;
        if (focusedBox(screen.getFocused())) return true;
        for (GuiEventListener child : screen.children()) if (focusedBox(child)) return true;
        return overlayTyping();
    }

    private static boolean focusedBox(GuiEventListener listener) {
        return listener instanceof EditBox box && box.visible && box.isFocused();
    }

    // ---- the search fields of EMI and REI, found by reflection (they are not children of the screen)
    private static boolean overlaysChecked;
    private static Object emiField;
    private static Method reiRuntime, reiField;

    private static boolean overlayTyping() {
        if (!overlaysChecked) {
            overlaysChecked = true;
            try {
                emiField = Class.forName("dev.emi.emi.screen.EmiScreenManager").getField("search").get(null);
            } catch (Throwable ignored) {}
            try {
                reiRuntime = Class.forName("me.shedaniel.rei.api.client.REIRuntime").getMethod("getInstance");
                reiField = Class.forName("me.shedaniel.rei.api.client.REIRuntime").getMethod("getSearchTextField");
            } catch (Throwable ignored) {}
        }
        try {
            if (emiField != null && focused(emiField)) return true;
            if (reiRuntime != null) {
                Object field = reiField.invoke(reiRuntime.invoke(null));
                if (field != null && focused(field)) return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static boolean focused(Object widget) throws ReflectiveOperationException {
        return (boolean) widget.getClass().getMethod("isFocused").invoke(widget);
    }

    private InvMove() {}
}
