package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The list of the keys of the game, with a switch on each key and on each category (idea of Hide Key Binding): a hidden key is not
 * in the controls list and does not react, and it keeps the key it was bound to. Opened by a button on the controls screen and from the
 * config button of the mod list.
 */
public final class HiddenKeysScreen extends Screen {
    private static final int ROW = 22;

    private final Screen parent;
    private final Set<String> keys = new HashSet<>(QLConfig.hiddenKeyNames);
    private final Set<String> categories = new HashSet<>(QLConfig.hiddenCategories);
    private final List<Row> rows = new ArrayList<>();
    private double scroll;
    private int top, bottom;

    private final class Row {
        final KeyMapping key;      // null for a category
        final String category;
        final Component label;
        Button button;

        Row(KeyMapping key, String category, Component label) {
            this.key = key;
            this.category = category;
            this.label = label;
        }

        boolean hiddenByCategory() {
            return key != null && categories.contains(category);
        }

        Component buttonText() {
            if (key == null) return Component.translatable(categories.contains(category) ? "qualitylite.hidekeys.show_all" : "qualitylite.hidekeys.hide_all");
            boolean hidden = hiddenByCategory() || keys.contains(key.getName());
            return Component.translatable(hidden ? "qualitylite.hidekeys.hidden" : "qualitylite.hidekeys.shown");
        }

        void toggle() {
            if (key == null) {
                if (!categories.remove(category)) categories.add(category);
            } else if (!keys.remove(key.getName())) {
                keys.add(key.getName());
            }
            for (Row row : rows) row.button.setMessage(row.buttonText());
        }
    }

    public HiddenKeysScreen(Screen parent) {
        super(Component.translatable("qualitylite.hidekeys.title"));
        this.parent = parent;
    }

    /** A button on the controls screen that opens this screen. */
    public static void onInit(Screen screen, Consumer<GuiEventListener> add) {
        if (!(screen instanceof KeyBindsScreen)) return;
        add.accept(Button.builder(Component.translatable("qualitylite.hidekeys.open"), b -> Minecraft.getInstance().setScreen(new HiddenKeysScreen(screen)))
                .bounds(screen.width - 106, 2, 102, 16).build());
    }

    @Override
    protected void init() {
        rows.clear();
        KeyMapping[] sorted = Arrays.copyOf(minecraft.options.keyMappings, minecraft.options.keyMappings.length);
        Arrays.sort(sorted);
        String last = null;
        for (KeyMapping key : sorted) {
            if (!key.getCategory().equals(last)) {
                last = key.getCategory();
                rows.add(new Row(null, last, Component.translatable(last)));
            }
            rows.add(new Row(key, key.getCategory(), Component.translatable(key.getName())));
        }
        for (Row row : rows) {
            row.button = Button.builder(row.buttonText(), b -> row.toggle()).bounds(width / 2 + 70, 0, 80, 20).build();
        }
        top = 32;
        bottom = height - 32;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 100, height - 27, 200, 20).build());
        scroll = Math.min(scroll, maxScroll());
    }

    private double maxScroll() {
        return Math.max(0, rows.size() * ROW - (bottom - top) + 4);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        g.fill(width / 2 - 160, top, width / 2 + 160, bottom, 0x66000000);
        g.enableScissor(width / 2 - 160, top, width / 2 + 160, bottom);
        int y = top + 2 - (int) scroll;
        for (Row row : rows) {
            if (y + ROW >= top && y <= bottom) {
                row.button.setY(y);
                int color = row.key == null ? 0xFFD94A : (row.hiddenByCategory() || keys.contains(row.key.getName()) ? 0x808080 : 0xFFFFFF);
                g.drawString(font, row.label, width / 2 - 150 + (row.key == null ? 0 : 8), y + 6, color, false);
                row.button.render(g, mouseX, mouseY, partial);
            }
            y += ROW;
        }
        g.disableScissor();
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (my >= top && my <= bottom) {
            for (Row row : rows) {
                if (row.button.getY() + 20 >= top && row.button.getY() <= bottom && row.button.mouseClicked(mx, my, button)) return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        for (Row row : rows) row.button.mouseReleased(mx, my, button);
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - delta * ROW));
        return true;
    }

    @Override
    public void onClose() {
        QLConfig.setHiddenKeys(keys, categories);
        minecraft.setScreen(parent);
    }
}
