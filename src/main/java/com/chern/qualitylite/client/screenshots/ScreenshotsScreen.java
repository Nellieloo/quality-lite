// Screenshot Viewer by LGatodu47 (MIT License, see LICENSE_ScreenshotViewer_MIT.txt in the root of this jar) is the model for this
// screen: its buttons and icons, the layout of the list and the enlarged view. The code is written from scratch.
package com.chern.qualitylite.client.screenshots;

import com.chern.qualitylite.client.screenshots.Shots.Shot;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The screenshots you have taken, as a grid of pictures; a click enlarges one. */
public class ScreenshotsScreen extends Screen {
    private static final int LEFT = 12, TOP = 32, GAP = 6, BUTTON = 20, SPACING = 8;

    private final Screen parent;
    private final Path open;
    private List<Shot> shots;
    private boolean newestFirst = true;
    private int perRow = 4;
    private double scroll;
    private boolean fastDelete;
    private final Set<Shot> marked = new LinkedHashSet<>();
    private boolean opened;

    public ScreenshotsScreen(Screen parent) {
        this(parent, null);
    }

    /** @param open a screenshot to enlarge right away, or null */
    public ScreenshotsScreen(Screen parent, @Nullable Path open) {
        super(Component.translatable("screen.qualitylite.screenshots"));
        this.parent = parent;
        this.open = open;
    }

    public List<Shot> shots() {
        return shots;
    }

    @Override
    protected void init() {
        if (shots == null) shots = Shots.list();
        int y = height - SPACING - BUTTON;
        addRenderableWidget(new IconButton(SPACING, y, () -> newestFirst ? "descending_order" : "ascending_order",
                Component.translatable(newestFirst ? "screen.qualitylite.screenshots.newest_first" : "screen.qualitylite.screenshots.oldest_first"),
                b -> {
                    newestFirst = !newestFirst;
                    Collections.reverse(shots);
                    b.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                            Component.translatable(newestFirst ? "screen.qualitylite.screenshots.newest_first" : "screen.qualitylite.screenshots.oldest_first")));
                }));
        addRenderableWidget(new IconButton(SPACING * 2 + BUTTON, y, "open_folder",
                Component.translatable("screen.qualitylite.screenshots.open_folder"), b -> Util.getPlatform().openFile(Shots.folder().toFile())));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> done()).bounds((width - 200) / 2, y, 200, BUTTON).build());
        addRenderableWidget(new IconButton(width - SPACING * 2 - BUTTON * 2, y, () -> fastDelete ? "fast_delete_enabled" : "delete",
                Component.translatable("screen.qualitylite.screenshots.fast_delete"), b -> {
                    fastDelete = !fastDelete;
                    if (!fastDelete) marked.clear();
                }));
        addRenderableWidget(new IconButton(width - SPACING - BUTTON, y, "refresh",
                Component.translatable("screen.qualitylite.screenshots.refresh"), b -> {
                    shots = Shots.list();
                    if (!newestFirst) Collections.reverse(shots);
                    marked.clear();
                }));
        if (open != null && !opened) {
            opened = true;
            for (int i = 0; i < shots.size(); i++) {
                if (shots.get(i).file.equals(open)) {
                    minecraft.setScreen(new ScreenshotView(this, i));
                    return;
                }
            }
        }
    }

    private void done() {
        if (fastDelete && !marked.isEmpty()) {
            List<Shot> doomed = new ArrayList<>(marked);
            minecraft.setScreen(new ConfirmScreen(yes -> {
                minecraft.setScreen(this);
                if (yes) {
                    doomed.forEach(this::delete);
                    marked.clear();
                    fastDelete = false;
                }
            }, Component.translatable("screen.qualitylite.screenshots.delete_n", doomed.size()),
                    Component.translatable("screen.qualitylite.screenshots.delete_warning")));
            return;
        }
        onClose();
    }

    /** Deletes the file and takes the screenshot out of the list. */
    public void delete(Shot shot) {
        try {
            Files.deleteIfExists(shot.file);
        } catch (IOException ignored) {
        }
        Shots.forget(shot);
        shots.remove(shot);
        marked.remove(shot);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    // ---- layout ------------------------------------------------------------------------------------

    private int areaBottom() {
        return height - SPACING * 2 - BUTTON - 4;
    }

    private int cellW() {
        return (width - LEFT * 2 - GAP * (perRow - 1)) / perRow;
    }

    private int imageH() {
        return cellW() * 9 / 16;
    }

    private int cellH() {
        return imageH() + 12;
    }

    private int rows() {
        return (shots.size() + perRow - 1) / perRow;
    }

    private double maxScroll() {
        return Math.max(0, rows() * (cellH() + GAP) - (areaBottom() - TOP));
    }

    private int cellAt(double mx, double my) {
        if (mx < LEFT || mx >= width - LEFT || my < TOP || my >= areaBottom()) return -1;
        int col = (int) ((mx - LEFT) / (cellW() + GAP));
        int row = (int) ((my - TOP + scroll) / (cellH() + GAP));
        if (col >= perRow || (mx - LEFT) - col * (cellW() + GAP) > cellW()) return -1;
        if ((my - TOP + scroll) - row * (cellH() + GAP) > cellH()) return -1;
        int index = row * perRow + col;
        return index < shots.size() ? index : -1;
    }

    // ---- drawing -----------------------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics, mouseX, mouseY, delta);
        graphics.fill(0, 0, width, height, 0x99000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // the background is darkened and the area of the pictures lies on a darker panel (as in the original), so a bright
        // background of a menu or a resource pack does not wash out the pictures and their names
        super.render(graphics, mouseX, mouseY, delta);               // the background and the buttons
        graphics.fill(LEFT - 6, TOP - 4, width - LEFT + 6, areaBottom() + 2, 0x66000000);
        graphics.drawCenteredString(font, title, width / 2, 5, 0xFFFFFF);
        Component mode = Component.translatable(fastDelete ? "screen.qualitylite.screenshots.mode_delete" : "screen.qualitylite.screenshots.mode_zoom");
        graphics.drawCenteredString(font, mode, width / 2, 17, fastDelete ? 0xEB4034 : hasControlDown() ? 0x18DE39 : 0xF0CA22);
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        if (shots.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("screen.qualitylite.screenshots.none"), width / 2, height / 2 - 4, 0xAAAAAA);
        } else {
            graphics.enableScissor(0, TOP, width, areaBottom());
            int hovered = cellAt(mouseX, mouseY);
            int firstRow = (int) (scroll / (cellH() + GAP));
            int lastRow = (int) ((scroll + areaBottom() - TOP) / (cellH() + GAP));
            for (int row = firstRow; row <= lastRow; row++) {
                for (int col = 0; col < perRow; col++) {
                    int index = row * perRow + col;
                    if (index >= shots.size()) break;
                    int x = LEFT + col * (cellW() + GAP);
                    int y = TOP + row * (cellH() + GAP) - (int) scroll;
                    drawCell(graphics, shots.get(index), x, y, index == hovered);
                }
            }
            graphics.disableScissor();
        }
    }

    private void drawCell(GuiGraphics graphics, Shot shot, int x, int y, boolean hovered) {
        int w = cellW(), h = imageH();
        Shots.request(shot);
        graphics.fill(x, y, x + w, y + h, 0xFF202020);
        if (shot.ready()) {
            Shots.touch(shot);
            double scale = Math.min((double) w / shot.width, (double) h / shot.height);
            int dw = (int) (shot.width * scale), dh = (int) (shot.height * scale);
            graphics.blit(shot.texture, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, 0, 0, shot.width, shot.height, shot.width, shot.height);
        } else if (!shot.failed) {
            graphics.drawCenteredString(font, "...", x + w / 2, y + h / 2 - 4, 0x777777);
        }
        if (marked.contains(shot)) graphics.fill(x, y, x + w, y + h, 0x80EB4034);
        if (hovered) graphics.renderOutline(x - 1, y - 1, w + 2, h + 2, 0xFFFFFFFF);
        String name = font.plainSubstrByWidth(shot.name(), w);
        graphics.drawString(font, name, x + (w - font.width(name)) / 2, y + h + 2, hovered ? 0xFFFFFF : 0xDDDDDD, true);
    }

    // ---- input -------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int index = button == 0 ? cellAt(mx, my) : -1;
        if (index < 0) return false;
        Shot shot = shots.get(index);
        if (fastDelete) {
            if (!marked.remove(shot)) marked.add(shot);
        } else {
            minecraft.setScreen(new ScreenshotView(this, index));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double delta) {
        if (hasControlDown()) {
            perRow = Math.max(2, Math.min(8, perRow - (int) Math.signum(delta)));
            return true;
        }
        scroll = Math.max(0, Math.min(scroll - delta * 30, maxScroll()));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_F5) {
            shots = Shots.list();
            if (!newestFirst) Collections.reverse(shots);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
