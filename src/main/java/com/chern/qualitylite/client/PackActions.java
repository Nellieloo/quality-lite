package com.chern.qualitylite.client;

import com.chern.qualitylite.mixin.client.PackEntryAccessor;
import com.chern.qualitylite.mixin.client.PackModelAccessor;
import com.chern.qualitylite.rpo.PackOverrides;
import com.chern.qualitylite.rpo.PackScreenAccess;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Tools of the resource pack screen, each works while its key is held: C copies the id of the pack under the cursor, D shows the ids, R reloads the config, T turns the default packs on. */
public final class PackActions {
    private static final int HOLD_TICKS = 20;
    private static final int[] KEYS = {GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_T};
    private static final String[] NAMES = {"copy", "debug", "reload", "restore"};
    private static final int[] progress = new int[4];
    private static final int[] success = new int[4];
    private static final boolean[] fired = new boolean[4];

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof PackSelectionScreen screen)) {
            for (int i = 0; i < 4; i++) {
                progress[i] = 0;
                fired[i] = false;
            }
            return;
        }
        long window = mc.getWindow().getWindow();
        double mx = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
        double my = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
        for (int i = 0; i < 4; i++) {
            if (InputConstants.isKeyDown(window, KEYS[i])) {
                if (!fired[i] && ++progress[i] >= HOLD_TICKS) {
                    fired[i] = true;
                    progress[i] = 0;
                    success[i] = 40;
                    run(i, screen, mx, my);
                }
            } else {
                progress[i] = 0;
                fired[i] = false;
            }
            if (success[i] > 0) success[i]--;
        }
    }

    private static void run(int action, PackSelectionScreen screen, double mx, double my) {
        Minecraft mc = Minecraft.getInstance();
        PackSelectionModel model = ((PackScreenAccess) screen).ql$model();
        switch (action) {
            case 0 -> hovered(screen, mx, my).ifPresent(id -> mc.keyboardHandler.setClipboard(id));
            case 1 -> PackOverrides.debugTooltips = !PackOverrides.debugTooltips;
            case 2 -> {
                PackOverrides.load();
                model.findNewPacks();
                ((PackScreenAccess) screen).ql$populate();
            }
            case 3 -> {
                PackRepository repository = ((PackModelAccessor) model).ql$repository();
                List<String> ids = new ArrayList<>();
                for (String id : PackOverrides.getDefaultResourcePacks(false)) {
                    Pack pack = repository.getPack(id);
                    if (pack == null && !id.startsWith("file/")) pack = repository.getPack("file/" + id);
                    if (pack != null) ids.add(pack.getId());
                }
                repository.setSelected(ids);
                List<Pack> selected = ((PackModelAccessor) model).ql$selected();
                selected.clear();
                for (Pack pack : repository.getSelectedPacks()) if (!pack.isHidden()) selected.add(pack);
                Collections.reverse(selected);
                model.findNewPacks();
                ((PackScreenAccess) screen).ql$populate();
            }
            default -> {}
        }
    }

    private static Optional<String> hovered(PackSelectionScreen screen, double mx, double my) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof TransferableSelectionList list) {
                for (var entry : list.children()) {
                    if (entry.isMouseOver(mx, my)) return Optional.of(((PackEntryAccessor) entry).ql$pack().getId());
                }
            }
        }
        return Optional.empty();
    }

    public static void render(PackSelectionScreen screen, GuiGraphics g, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        if (PackOverrides.debugTooltips) {
            hovered(screen, mx, my).ifPresent(id -> g.renderTooltip(mc.font, Component.literal(id), mx, my));
        }
        int y = 4;
        g.drawString(mc.font, Component.translatable("qualitylite.rpo.hint"), 6, y, 0x909090);
        for (int i = 0; i < 4; i++) {
            if (progress[i] <= 0 && success[i] <= 0) continue;
            y += 12;
            String key = String.valueOf((char) ('A' + KEYS[i] - GLFW.GLFW_KEY_A));
            if (success[i] > 0) {
                g.drawString(mc.font, Component.translatable("qualitylite.rpo." + NAMES[i] + ".done"), 6, y, 0x55FF55);
            } else {
                g.drawString(mc.font, Component.translatable("qualitylite.rpo." + NAMES[i] + ".title").append(" - ")
                        .append(Component.translatable("qualitylite.rpo." + NAMES[i] + ".desc", key)), 6, y, 0xFFFFFF);
                g.fill(6, y + 10, 6 + 100, y + 12, 0xFF404040);
                g.fill(6, y + 10, 6 + 100 * progress[i] / HOLD_TICKS, y + 12, 0xFF55FF55);
                y += 3;
            }
        }
    }

    private PackActions() {}
}
