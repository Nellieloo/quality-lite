// The clock icon (textures/gui/time_icon.png) and the idea are from World Play Time by Khajiitos, MIT License,
// see LICENSE_WorldPlayTime_MIT.txt in the root of this jar. The rest is written from scratch.
package com.chern.qualitylite.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/** The time played in each world, read from the "play time" statistic that every world keeps for each player. */
public final class PlayTimes {
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath("qualitylite", "textures/gui/time_icon.png");
    private static final long MAX_AGE_MILLIS = 5000;
    private static final int COLOR = 0xAAAAAA;

    private record Entry(int ticks, long read) {}

    private static final Map<String, Entry> CACHE = new HashMap<>();

    /** Play time of all players of a world together, in ticks (0 when the world has no statistics). */
    private static int ticks(String levelId) {
        long now = System.currentTimeMillis();
        Entry cached = CACHE.get(levelId);
        if (cached != null && now - cached.read < MAX_AGE_MILLIS) return cached.ticks;
        int total = 0;
        Path stats = Minecraft.getInstance().getLevelSource().getBaseDir().resolve(levelId).resolve("stats");
        if (Files.isDirectory(stats)) {
            try (Stream<Path> files = Files.list(stats)) {
                for (Path file : (Iterable<Path>) files::iterator) total += read(file);
            } catch (IOException ignored) {
            }
        }
        CACHE.put(levelId, new Entry(total, now));
        return total;
    }

    private static int read(Path file) {
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonObject custom = root.getAsJsonObject("stats").getAsJsonObject("minecraft:custom");
            return custom.get("minecraft:play_time").getAsInt();
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    private static Component text(int ticks) {
        double hours = ticks / 72000.0;
        if (hours >= 24 && !com.chern.qualitylite.QLConfig.playHoursOnly) {
            int days = (int) (hours / 24);
            return Component.translatable("qualitylite.playtime.days", days, (int) (hours - days * 24));
        }
        if (hours < 0.1) return Component.translatable("qualitylite.playtime.minutes", Math.max(1, ticks / 1200));
        return Component.translatable("qualitylite.playtime.hours", String.format(Locale.US, "%.1f", hours));
    }

    /** Where the time of each world was drawn last: left, top, right. */
    private static final Map<String, int[]> AREAS = new HashMap<>();

    /** A click on the clock or the time switches between days and hours. */
    public static boolean click(String levelId, double mouseX, double mouseY) {
        int[] a = AREAS.get(levelId);
        if (a == null || mouseX < a[0] || mouseX > a[2] || mouseY < a[1] || mouseY > a[1] + 10) return false;
        com.chern.qualitylite.QLConfig.togglePlayHours();
        return true;
    }

    /** Draws the clock and the time in the top right corner of a world list entry. */
    public static void render(GuiGraphics graphics, String levelId, int left, int top, int width) {
        int ticks = ticks(levelId);
        if (ticks <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        Component text = text(ticks);
        int x = left + width - mc.font.width(text) - 15;
        AREAS.put(levelId, new int[]{x, top, x + 11 + mc.font.width(text)});
        graphics.setColor((COLOR >> 16 & 255) / 255f, (COLOR >> 8 & 255) / 255f, (COLOR & 255) / 255f, 1.0f);
        graphics.blit(ICON, x, top, 0.0f, 0.0f, 9, 9, 9, 9);
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        graphics.drawString(mc.font, text, x + 11, top + 1, 0xFF000000 | COLOR, false);
    }

    private PlayTimes() {}
}
