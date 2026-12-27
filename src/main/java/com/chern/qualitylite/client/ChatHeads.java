package com.chern.qualitylite.client;

import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.WeakHashMap;

/**
 * Chat Heads: a small player head in front of chat messages. The player is the one whose name comes first in the message
 * (that is "<name> text", "[Rank] name: text", "name joined the game"), among the players online.
 */
public final class ChatHeads {
    /** Room taken by the head (8) and a gap. */
    public static final int OFFSET = 10;
    private static final int LOOK_AT = 48;

    private static final Object NONE = new Object();
    /** Per first line of a message: who it is from (a PlayerInfo) or NONE. */
    private static final WeakHashMap<FormattedCharSequence, Object> CACHE = new WeakHashMap<>();

    public static PlayerInfo senderOf(String text) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return null;
        String start = text.length() > LOOK_AT ? text.substring(0, LOOK_AT) : text;
        PlayerInfo best = null;
        int bestAt = Integer.MAX_VALUE;
        for (PlayerInfo info : connection.getOnlinePlayers()) {
            String name = info.getProfile().getName();
            int at = find(start, name);
            if (at < 0) continue;
            if (at < bestAt || (at == bestAt && best != null && name.length() > best.getProfile().getName().length())) {
                best = info;
                bestAt = at;
            }
        }
        return best;
    }

    /** First place where the name stands as a word of its own (not inside another name). */
    private static int find(String text, String name) {
        for (int from = 0; from <= text.length() - name.length(); ) {
            int at = text.indexOf(name, from);
            if (at < 0) return -1;
            boolean before = at == 0 || !isNameChar(text.charAt(at - 1));
            boolean after = at + name.length() == text.length() || !isNameChar(text.charAt(at + name.length()));
            if (before && after) return at;
            from = at + 1;
        }
        return -1;
    }

    private static boolean isNameChar(char c) {
        return c == '_' || (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private static String plain(FormattedCharSequence sequence) {
        StringBuilder sb = new StringBuilder();
        sequence.accept((index, style, codePoint) -> {
            sb.appendCodePoint(codePoint);
            return true;
        });
        return sb.toString();
    }

    /** The sender of the message this line belongs to, or null. {@code first} tells whether this is its first line. */
    public static PlayerInfo senderOfLine(FormattedCharSequence content, List<GuiMessage.Line> lines, boolean[] first) {
        int at = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).content() == content) {
                at = i;
                break;
            }
        }
        if (at < 0) return null;
        // the lines of one message are next to each other, the first one has the highest index; the last one ends the entry
        int top = at;
        while (top + 1 < lines.size() && !lines.get(top + 1).endOfEntry()) top++;
        first[0] = top == at;
        FormattedCharSequence start = lines.get(top).content();
        Object cached = CACHE.get(start);
        if (cached == null) {
            PlayerInfo info = senderOf(plain(start));
            cached = info != null ? info : NONE;
            CACHE.put(start, cached);
        }
        return cached == NONE ? null : (PlayerInfo) cached;
    }

    public static void drawHead(GuiGraphics graphics, PlayerInfo info, int x, int y, int color) {
        float alpha = (color >>> 24 & 255) / 255.0F;
        graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
        PlayerFaceRenderer.draw(graphics, info.getSkin().texture(), x, y, 8);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private ChatHeads() {}
}
