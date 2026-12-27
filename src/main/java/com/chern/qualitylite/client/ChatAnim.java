package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;

/** Chat animation: a new message pushes the chat up smoothly, and the input line slides in when the chat is opened. */
public final class ChatAnim {
    private static final float MESSAGE_MS = 220F, INPUT_MS = 200F;
    private static long messageAt, openedAt;
    private static float lines;
    private static Screen chat;
    private static Boolean easegui;

    private static boolean on() {
        if (!QLConfig.chatAnimation) return false;
        if (!QLConfig.menuAnimYield) return true;
        if (easegui == null) easegui = net.minecraftforge.fml.ModList.get().isLoaded("easegui");
        return !easegui;
    }

    private static float remaining(long since, float duration) {
        float p = Math.min(1F, (System.nanoTime() - since) / 1.0E6F / duration);
        float u = 1F - p;
        return u * u * u;
    }

    /** A fresh message took this many lines. */
    public static void added(int count) {
        lines = Math.min(6F, lines * remaining(messageAt, MESSAGE_MS) + count);
        messageAt = System.nanoTime();
    }

    /** How far below its place the chat history is drawn now, in gui pixels. */
    public static float messageOffset() {
        Minecraft mc = Minecraft.getInstance();
        if (!on() || lines <= 0F) return 0F;
        float left = lines * remaining(messageAt, MESSAGE_MS);
        if (left < 0.01F) return 0F;
        int lineHeight = (int) (9.0D * (mc.options.chatLineSpacing().get() + 1.0D));
        return left * lineHeight * mc.options.chatScale().get().floatValue();
    }

    /** How far below its place the input line of the chat screen is now. */
    static float inputOffset(Screen screen) {
        if (!(screen instanceof ChatScreen)) {
            chat = null;
            return 0F;
        }
        if (screen != chat) {
            chat = screen;
            openedAt = System.nanoTime();
        }
        return on() ? 16F * remaining(openedAt, INPUT_MS) : 0F;
    }

    private ChatAnim() {}
}
