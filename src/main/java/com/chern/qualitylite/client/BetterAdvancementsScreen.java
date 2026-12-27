package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.google.common.collect.Lists;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ServerboundSeenAdvancementsPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Advancements window that fills the screen (see better_advancements in the config).
 * It follows the vanilla screen's data flow (ClientAdvancements.Listener) and textures, but the window,
 * the tabs and the tooltips are laid out for any size.
 */
public class BetterAdvancementsScreen extends Screen implements ClientAdvancements.Listener {
    private static final ResourceLocation WINDOW = ResourceLocation.withDefaultNamespace("textures/gui/advancements/window.png");
    private static final ResourceLocation TITLE_BOX = ResourceLocation.withDefaultNamespace("advancements/title_box");

    private static final int FRAME_L = 9, FRAME_T = 18, FRAME_R = 9, FRAME_B = 9;
    /** Margins between the window and the screen edge; the tabs live in them. */
    private static final int SIDE = 30, TOP = 40, BOTTOM = 30;
    /** Horizontal distance between advancement columns (vanilla uses 28). */
    private static final int COLUMN = 32, ROW = 27;

    private static final Component TITLE = Component.translatable("gui.advancements");
    private static final Component EMPTY_LABEL = Component.translatable("advancements.empty");
    private static final Component SAD_LABEL = Component.translatable("advancements.sad_label");

    /** Set by Clickable Advancements right before the screen opens: the advancement to show. */
    @Nullable
    static AdvancementHolder pendingFocus;

    private final ClientAdvancements advancements;
    @Nullable
    private final AdvancementHolder focus;
    private boolean blinked;
    private final Map<AdvancementHolder, Tab> tabs = new LinkedHashMap<>();
    @Nullable
    private Tab selected;
    private boolean dragging;
    private int page;
    private int pageCount = 1;
    private int perPage = 1;

    // layout
    private int winX, winY, winW, winH;
    private int inX, inY, inW, inH;
    private int aboveMax, sideMax;

    public BetterAdvancementsScreen(ClientAdvancements advancements) {
        super(GameNarrator.NO_TITLE);
        this.advancements = advancements;
        this.focus = pendingFocus;
    }

    // ---- layout ----------------------------------------------------------------------------------

    private void layout() {
        int totalW = Math.max(160, this.width * QLConfig.advScale / 100);
        int totalH = Math.max(120, this.height * QLConfig.advScale / 100);
        int offX = (this.width - totalW) / 2, offY = (this.height - totalH) / 2;
        winX = SIDE + offX;
        winY = TOP + offY;
        winW = totalW - 2 * SIDE;
        winH = totalH - TOP - BOTTOM;
        inX = winX + FRAME_L;
        inY = winY + FRAME_T;
        inW = winW - FRAME_L - FRAME_R;
        inH = winH - FRAME_T - FRAME_B;
        aboveMax = winW / 32;
        sideMax = winH / 32;
        perPage = Math.max(1, aboveMax + 2 * sideMax);
    }

    /**
     * Where a tab sits: first along the top, then down the right side, then down the left side.
     * Returns x, y, width, height, texture u, texture v, icon dx, icon dy.
     */
    private int[] tabRect(Tab tab) {
        int i = tab.indexOnPage;
        boolean sel = tab == selected;
        if (i < aboveMax) {
            return new int[]{winX + 32 * i, winY - 28, 28, 32, i > 0 ? 28 : 0, sel ? 32 : 0, 6, 9};
        }
        i -= aboveMax;
        if (i < sideMax) {
            return new int[]{winX + winW - 4, winY + 28 * i, 32, 28, 96 + (i > 0 ? 32 : 0), 64 + (sel ? 28 : 0), 6, 5};
        }
        i -= sideMax;
        return new int[]{winX - 28, winY + 28 * i, 32, 28, i > 0 ? 32 : 0, 64 + (sel ? 28 : 0), 10, 5};
    }

    private boolean overTab(Tab tab, double mx, double my) {
        int[] r = tabRect(tab);
        return mx > r[0] && mx < r[0] + r[2] && my > r[1] && my < r[1] + r[3];
    }

    @Override
    protected void init() {
        layout();
        tabs.clear();
        selected = null;
        advancements.setListener(this);
        if (selected == null && !tabs.isEmpty()) {
            advancements.setSelectedTab(tabs.values().iterator().next().holder, true);
        } else {
            advancements.setSelectedTab(selected == null ? null : selected.holder, true);
        }
        pageCount = Math.max(1, (tabs.size() + perPage - 1) / perPage);
        page = Mth.clamp(page, 0, pageCount - 1);
        showFocus();
        if (pageCount > 1) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0, page - 1))
                    .pos(winX, winY + winH + 4).size(20, 20).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> page = Math.min(pageCount - 1, page + 1))
                    .pos(winX + winW - 20, winY + winH + 4).size(20, 20).build());
        }
    }

    /** Selects the tab of the advancement to show, scrolls it into the middle of the view and makes it blink once. */
    private void showFocus() {
        if (focus == null) return;
        AdvancementNode focusNode = advancements.getTree().get(focus);
        Tab tab = focusNode == null ? null : tabOf(focusNode);
        Node node = tab == null ? null : tab.nodes.get(focus);
        if (node == null) return;
        advancements.setSelectedTab(tab.holder, true);
        page = tab.page;
        tab.focusOn(node, inW, inH);
        if (!blinked) {
            blinked = true;
            node.blinkStart = Util.getMillis();
        }
    }

    @Override
    public void removed() {
        advancements.setListener(null);
        ClientPacketListener connection = minecraft.getConnection();
        if (connection != null) {
            connection.send(ServerboundSeenAdvancementsPacket.closedScreen());
        }
    }

    // ---- input -----------------------------------------------------------------------------------

    private boolean insideContent(double mx, double my) {
        return mx >= inX && mx < inX + inW && my >= inY && my < inY + inH;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (insideContent(mx, my)) dragging = true;
            if (tabs.size() > 1) {
                for (Tab tab : tabs.values()) {
                    if (tab.page != page || !overTab(tab, mx, my)) continue;
                    advancements.setSelectedTab(tab.holder, true);
                    break;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0) dragging = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button != 0) return false;
        if (dragging && selected != null) selected.scroll(dx, dy, inW, inH);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double delta) {
        if (selected != null && insideContent(mx, my)) {
            if (hasShiftDown()) selected.scroll(delta * 16, 0, inW, inH);
            else selected.scroll(0, delta * 16, inW, inH);
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (minecraft.options.keyAdvancements.matches(key, scan)) {
            minecraft.setScreen(null);
            minecraft.mouseHandler.grabMouse();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    // ---- rendering -------------------------------------------------------------------------------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);               // background and the page buttons
        g.flush();                                                  // the (batched) background must be drawn before the window, not over it
        boolean slid = MenuFx.pushContainer(g);                      // the window slides up as inventories do
        renderContent(g);
        renderWindow(g);
        if (pageCount > 1) {
            String label = (page + 1) + " / " + pageCount;
            g.drawString(font, label, winX + (winW - font.width(label)) / 2, winY + winH + 10, -1);
        }
        renderTooltips(g, mouseX, mouseY);
        if (slid) g.pose().popPose();
    }

    private void renderContent(GuiGraphics g) {
        if (selected == null) {
            g.fill(inX, inY, inX + inW, inY + inH, 0xFF000000);
            int cx = inX + inW / 2;
            g.drawCenteredString(font, EMPTY_LABEL, cx, inY + inH / 2 - 4, -1);
            g.drawCenteredString(font, SAD_LABEL, cx, inY + inH - 9, -1);
            return;
        }
        selected.drawContents(g, inX, inY, inW, inH);
    }

    /** The vanilla window texture is a 252x140 frame; its edges are uniform, so they are stretched. */
    private void drawWindow(GuiGraphics g) {
        int midW = winW - FRAME_L - FRAME_R, midH = winH - FRAME_T - FRAME_B;
        int right = 252 - FRAME_R, bottom = 140 - FRAME_B;
        g.blit(WINDOW, winX, winY, FRAME_L, FRAME_T, 0, 0, FRAME_L, FRAME_T, 256, 256);
        g.blit(WINDOW, winX + FRAME_L, winY, midW, FRAME_T, FRAME_L, 0, 1, FRAME_T, 256, 256);
        g.blit(WINDOW, winX + winW - FRAME_R, winY, FRAME_R, FRAME_T, right, 0, FRAME_R, FRAME_T, 256, 256);
        g.blit(WINDOW, winX, winY + FRAME_T, FRAME_L, midH, 0, FRAME_T, FRAME_L, 1, 256, 256);
        g.blit(WINDOW, winX + winW - FRAME_R, winY + FRAME_T, FRAME_R, midH, right, FRAME_T, FRAME_R, 1, 256, 256);
        g.blit(WINDOW, winX, winY + winH - FRAME_B, FRAME_L, FRAME_B, 0, bottom, FRAME_L, FRAME_B, 256, 256);
        g.blit(WINDOW, winX + FRAME_L, winY + winH - FRAME_B, midW, FRAME_B, FRAME_L, bottom, 1, FRAME_B, 256, 256);
        g.blit(WINDOW, winX + winW - FRAME_R, winY + winH - FRAME_B, FRAME_R, FRAME_B, right, bottom, FRAME_R, FRAME_B, 256, 256);
    }

    /** The sprite of a tab: along the top, then down the right side, then down the left side. */
    private ResourceLocation tabSprite(Tab tab) {
        int i = tab.indexOnPage;
        String suffix = tab == selected ? "_selected" : "";
        String name;
        if (i < aboveMax) name = "tab_above_" + (i > 0 ? "middle" : "left");
        else if (i - aboveMax < sideMax) name = "tab_right_" + (i - aboveMax > 0 ? "middle" : "top");
        else name = "tab_left_" + (i - aboveMax - sideMax > 0 ? "middle" : "top");
        return ResourceLocation.withDefaultNamespace("advancements/" + name + suffix);
    }

    private void renderWindow(GuiGraphics g) {
        RenderSystem.enableBlend();
        // tabs go first so that the window frame covers their lower edge (no seam where they meet)
        if (tabs.size() > 1) {
            for (Tab tab : tabs.values()) {
                if (tab.page != page) continue;
                int[] r = tabRect(tab);
                g.blitSprite(tabSprite(tab), r[0], r[1], r[2], r[3]);
            }
        }
        drawWindow(g);
        if (tabs.size() > 1) {
            for (Tab tab : tabs.values()) {
                if (tab.page != page) continue;
                int[] r = tabRect(tab);
                g.renderFakeItem(tab.icon, r[0] + r[6], r[1] + r[7]);
            }
        }
        Component title = selected == null ? TITLE : Component.empty().append(TITLE).append(" - ").append(selected.title);
        g.drawString(font, title, winX + 8, winY + 6, 0x404040, false);
    }

    private void renderTooltips(GuiGraphics g, int mouseX, int mouseY) {
        if (selected != null) {
            g.pose().pushPose();
            g.pose().translate(inX, inY, 400.0f);
            RenderSystem.enableDepthTest();
            selected.drawTooltips(g, mouseX - inX, mouseY - inY, inX, inY, inW, inH, font, this.width);
            RenderSystem.disableDepthTest();
            g.pose().popPose();
        }
        if (tabs.size() > 1) {
            for (Tab tab : tabs.values()) {
                if (tab.page == page && overTab(tab, mouseX, mouseY)) {
                    g.renderTooltip(font, tab.title, mouseX, mouseY);
                }
            }
        }
    }

    // ---- ClientAdvancements.Listener -------------------------------------------------------------

    @Override
    public void onAddAdvancementRoot(AdvancementNode root) {
        if (root.advancement().display().isEmpty()) return;
        Tab tab = new Tab(this, root, root.advancement().display().get());
        tab.page = tabs.size() / perPage;
        tab.indexOnPage = tabs.size() % perPage;
        tabs.put(root.holder(), tab);
    }

    @Override
    public void onRemoveAdvancementRoot(AdvancementNode node) {
    }

    @Override
    public void onAddAdvancementTask(AdvancementNode node) {
        Tab tab = tabOf(node);
        if (tab != null) tab.add(node);
    }

    @Override
    public void onRemoveAdvancementTask(AdvancementNode node) {
    }

    @Override
    public void onUpdateAdvancementProgress(AdvancementNode node, AdvancementProgress progress) {
        Tab tab = tabOf(node);
        Node widget = tab == null ? null : tab.nodes.get(node.holder());
        if (widget != null) widget.progress = progress;
    }

    @Override
    public void onSelectedTabChanged(@Nullable AdvancementHolder holder) {
        selected = tabs.get(holder);
    }

    @Override
    public void onAdvancementsCleared() {
        tabs.clear();
        selected = null;
    }

    @Nullable
    private Tab tabOf(AdvancementNode node) {
        return tabs.get(node.root().holder());
    }

    // ============================================================================================
    // One tab (a root advancement and everything below it)
    // ============================================================================================

    private static final class Tab {
        final BetterAdvancementsScreen screen;
        final AdvancementHolder holder;
        final DisplayInfo display;
        final ItemStack icon;
        final Component title;
        final Map<AdvancementHolder, Node> nodes = new LinkedHashMap<>();
        final Node root;
        int page, indexOnPage;
        double scrollX, scrollY;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        float fade;
        boolean centered;

        Tab(BetterAdvancementsScreen screen, AdvancementNode rootNode, DisplayInfo display) {
            this.screen = screen;
            this.holder = rootNode.holder();
            this.display = display;
            this.icon = display.getIcon();
            this.title = display.getTitle();
            this.root = new Node(this, rootNode, display);
            register(root);
        }

        void add(AdvancementNode node) {
            node.advancement().display().ifPresent(d -> register(new Node(this, node, d)));
        }

        private void register(Node node) {
            nodes.put(node.node.holder(), node);
            int x2 = node.x + 28, y2 = node.y + 27;
            minX = Math.min(minX, node.x);
            maxX = Math.max(maxX, x2);
            minY = Math.min(minY, node.y);
            maxY = Math.max(maxY, y2);
            for (Node n : nodes.values()) n.attachToParent();
        }

        /** Scrolls so that the node is in the middle of the view; a tab that fits in the view stays centred as a whole. */
        void focusOn(Node node, int viewW, int viewH) {
            if (maxX - minX > viewW) scrollX = Mth.clamp(viewW / 2.0 - (node.x + 16), -(maxX - viewW), 0.0);
            else scrollX = viewW / 2.0 - (maxX + minX) / 2.0;
            if (maxY - minY > viewH) scrollY = Mth.clamp(viewH / 2.0 - (node.y + 13), -(maxY - viewH), 0.0);
            else scrollY = viewH / 2.0 - (maxY + minY) / 2.0;
            centered = true;
        }

        void scroll(double dx, double dy, int viewW, int viewH) {
            if (maxX - minX > viewW) scrollX = Mth.clamp(scrollX + dx, -(maxX - viewW), 0.0);
            if (maxY - minY > viewH) scrollY = Mth.clamp(scrollY + dy, -(maxY - viewH), 0.0);
        }

        void drawContents(GuiGraphics g, int x, int y, int w, int h) {
            if (!centered) {
                scrollX = w / 2.0 - (maxX + minX) / 2.0;
                scrollY = h / 2.0 - (maxY + minY) / 2.0;
                scroll(0, 0, w, h);
                centered = true;
            }
            g.enableScissor(x, y, x + w, y + h);
            g.pose().pushPose();
            g.pose().translate(x, y, 0.0f);
            ResourceLocation bg = display.getBackground().orElse(TextureManager.INTENTIONAL_MISSING_TEXTURE);
            int sx = Mth.floor(scrollX), sy = Mth.floor(scrollY);
            int ox = Math.floorMod(sx, 16), oy = Math.floorMod(sy, 16);
            for (int tx = -1; tx <= w / 16 + 1; tx++) {
                for (int ty = -1; ty <= h / 16 + 1; ty++) {
                    g.blit(bg, ox + 16 * tx, oy + 16 * ty, 0.0f, 0.0f, 16, 16, 16, 16);
                }
            }
            root.drawConnectivity(g, sx, sy, true);
            root.drawConnectivity(g, sx, sy, false);
            root.draw(g, sx, sy);
            g.pose().popPose();
            g.disableScissor();
        }

        /** Coordinates are relative to the content area; the pose is already translated there (z = 400). */
        void drawTooltips(GuiGraphics g, int mx, int my, int winLeft, int winTop, int w, int h, Font font, int screenWidth) {
            g.pose().pushPose();
            g.pose().translate(0.0f, 0.0f, -200.0f);
            if (QLConfig.advFade) {
                g.fill(0, 0, w, h, Mth.floor(fade * 255.0f) << 24);
            }
            boolean hovering = false;
            int sx = Mth.floor(scrollX), sy = Mth.floor(scrollY);
            if (mx > 0 && mx < w && my > 0 && my < h) {
                for (Node node : nodes.values()) {
                    if (!node.isMouseOver(sx, sy, mx, my)) continue;
                    hovering = true;
                    node.drawHover(g, sx, sy, font, winLeft, w, h, screenWidth);
                    break;
                }
            }
            g.pose().popPose();
            fade = hovering ? Mth.clamp(fade + 0.02f, 0.0f, 0.3f) : Mth.clamp(fade - 0.04f, 0.0f, 1.0f);
        }
    }

    // ============================================================================================
    // One advancement
    // ============================================================================================

    private static final class Node {
        private static final int[] SPLIT_OFFSETS = {0, 10, -10, 25, -25};

        final Tab tab;
        final AdvancementNode node;
        final DisplayInfo display;
        final int x, y;
        @Nullable Node parent;
        final List<Node> children = Lists.newArrayList();
        @Nullable AdvancementProgress progress;
        /** When the blinking started (Util#getMillis), 0 = not blinking. */
        long blinkStart;

        // measured lazily on the first hover (needs the font)
        private FormattedCharSequence titleText;
        private List<FormattedCharSequence> description;
        private int boxWidth;

        Node(Tab tab, AdvancementNode node, DisplayInfo display) {
            this.tab = tab;
            this.node = node;
            this.display = display;
            this.x = Mth.floor(display.getX() * (float) COLUMN);
            this.y = Mth.floor(display.getY() * (float) ROW);
        }

        boolean done() {
            return progress != null && progress.getPercent() >= 1.0f;
        }

        /** While blinking, the frame is drawn the other way round (done / not done) every other 250 ms. */
        private boolean blinkingInverted() {
            if (blinkStart == 0) return false;
            long elapsed = Util.getMillis() - blinkStart;
            if (elapsed >= QLConfig.advBlinks * 500L) {
                blinkStart = 0;
                return false;
            }
            return (elapsed / 250L) % 2 == 0;
        }

        boolean visible() {
            return !display.isHidden() || (progress != null && progress.isDone());
        }

        void attachToParent() {
            if (parent != null || node.parent() == null) return;
            AdvancementNode p = node.parent();
            while (p != null && p.advancement().display().isEmpty()) p = p.parent();
            if (p == null) return;
            parent = tab.nodes.get(p.holder());
            if (parent != null) parent.children.add(this);
        }

        void drawConnectivity(GuiGraphics g, int sx, int sy, boolean shadow) {
            if (parent != null) {
                int px = sx + parent.x + 13;
                int mid = sx + parent.x + 26 + (COLUMN - 26);
                int py = sy + parent.y + 13;
                int cx = sx + x + 13;
                int cy = sy + y + 13;
                int color = shadow ? 0xFF000000 : 0xFFFFFFFF;
                if (shadow) {
                    g.hLine(mid, px, py - 1, color);
                    g.hLine(mid + 1, px, py, color);
                    g.hLine(mid, px, py + 1, color);
                    g.hLine(cx, mid - 1, cy - 1, color);
                    g.hLine(cx, mid - 1, cy, color);
                    g.hLine(cx, mid - 1, cy + 1, color);
                    g.vLine(mid - 1, cy, py, color);
                    g.vLine(mid + 1, cy, py, color);
                } else {
                    g.hLine(mid, px, py, color);
                    g.hLine(cx, mid, cy, color);
                    g.vLine(mid, cy, py, color);
                }
            }
            for (Node child : children) child.drawConnectivity(g, sx, sy, shadow);
        }

        void draw(GuiGraphics g, int sx, int sy) {
            if (visible()) {
                drawFrame(g, sx + x + 3, sy + y, done() != blinkingInverted());
                g.renderFakeItem(display.getIcon(), sx + x + 8, sy + y + 5);
            }
            for (Node child : children) child.draw(g, sx, sy);
        }

        private static ResourceLocation boxSprite(boolean obtained) {
            return ResourceLocation.withDefaultNamespace("advancements/box_" + (obtained ? "obtained" : "unobtained"));
        }

        private ResourceLocation frameSprite(boolean obtained) {
            String type = display.getType().name().toLowerCase(Locale.ROOT);
            return ResourceLocation.withDefaultNamespace("advancements/" + type + "_frame_" + (obtained ? "obtained" : "unobtained"));
        }

        private void drawFrame(GuiGraphics g, int px, int py, boolean obtained) {
            RenderSystem.enableBlend();
            int tint = obtained ? QLConfig.advIconDone : QLConfig.advIconTodo;
            g.setColor((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, 1.0f);
            g.blitSprite(frameSprite(obtained), px, py, 26, 26);
            g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        }

        boolean isMouseOver(int sx, int sy, int mx, int my) {
            if (!visible()) return false;
            int left = sx + x, top = sy + y;
            return mx >= left && mx <= left + 26 && my >= top && my <= top + 26;
        }

        private void measure(Font font, int maxWidth) {
            titleText = Language.getInstance().getVisualOrder(font.substrByWidth(display.getTitle(), 163));
            int criteria = node.advancement().requirements().size();
            int digits = String.valueOf(criteria).length();
            int progressWidth = criteria > 1 ? font.width("  ") + font.width("0") * digits * 2 + font.width("/") : 0;
            int base = 29 + font.width(titleText) + progressWidth;
            int target = Math.max(base, Math.min(maxWidth, 260));
            description = Language.getInstance().getVisualOrder(findOptimalLines(font,
                    ComponentUtils.mergeStyles(display.getDescription().copy(), Style.EMPTY.withColor(display.getType().getChatColor())), target));
            int width = base;
            for (FormattedCharSequence line : description) width = Math.max(width, font.width(line));
            boxWidth = width + 3 + 5;
        }

        private static List<FormattedText> findOptimalLines(Font font, Component text, int width) {
            StringSplitter splitter = font.getSplitter();
            List<FormattedText> best = null;
            float bestScore = Float.MAX_VALUE;
            for (int offset : SPLIT_OFFSETS) {
                List<FormattedText> lines = splitter.splitLines(text, width - offset, Style.EMPTY);
                float widest = (float) lines.stream().mapToDouble(splitter::stringWidth).max().orElse(0.0);
                float score = Math.abs(widest - width);
                if (score <= 10.0f) return lines;
                if (score < bestScore) {
                    bestScore = score;
                    best = lines;
                }
            }
            return best;
        }

        /** The criteria list, or an empty list when the config or the advancement has nothing to show. */
        private List<FormattedCharSequence> criteriaLines(Font font) {
            QLConfig.CriteriaDetail mode = QLConfig.advCriteria;
            if (mode == QLConfig.CriteriaDetail.OFF || progress == null || node.advancement().criteria().size() < 2) {
                return List.of();
            }
            List<MutableComponent> entries = Lists.newArrayList();
            if (mode != QLConfig.CriteriaDetail.SPOILER) {
                for (String id : progress.getCompletedCriteria()) {
                    entries.add(Component.literal("+ " + prettify(id)).withStyle(ChatFormatting.GREEN));
                }
            }
            if (mode == QLConfig.CriteriaDetail.SPOILER || mode == QLConfig.CriteriaDetail.ALL) {
                for (String id : progress.getRemainingCriteria()) {
                    entries.add(Component.literal("x " + prettify(id)).withStyle(ChatFormatting.DARK_RED));
                }
            }
            if (entries.isEmpty()) return List.of();
            // pack whole entries into lines, so "x Nether wastes" is never split in the middle
            int maxWidth = boxWidth - 12, gap = font.width("   ");
            List<FormattedCharSequence> lines = Lists.newArrayList();
            MutableComponent line = Component.empty();
            int used = 0;
            for (MutableComponent entry : entries) {
                int w = font.width(entry);
                if (used > 0 && used + gap + w > maxWidth) {
                    lines.add(line.getVisualOrderText());
                    line = Component.empty();
                    used = 0;
                }
                if (used > 0) {
                    line.append("   ");
                    used += gap;
                }
                line.append(entry);
                used += w;
            }
            lines.add(line.getVisualOrderText());
            return lines;
        }

        private static String prettify(String id) {
            String name = id.substring(Math.max(id.lastIndexOf(':'), id.lastIndexOf('/')) + 1).replace('_', ' ');
            return name.isEmpty() ? id : name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
        }

        /** Same layout as the vanilla tooltip; coordinates are relative to the content area. */
        void drawHover(GuiGraphics g, int sx, int sy, Font font, int winLeft, int viewW, int viewH, int screenWidth) {
            if (description == null) measure(font, viewW / 2);
            List<FormattedCharSequence> extra = criteriaLines(font);
            int lines = description.size() + (extra.isEmpty() ? 0 : extra.size() + 1);

            boolean flipLeft = winLeft + sx + x + boxWidth + 26 >= screenWidth;
            Component progressText = progress == null ? null : progress.getProgressText();
            int progressWidth = progressText == null ? 0 : font.width(progressText);
            boolean flipUp = viewH - sy - y - 26 <= 6 + lines * font.lineHeight;
            float percent = progress == null ? 0.0f : progress.getPercent();
            int filled = Mth.floor(percent * boxWidth);
            boolean leftObtained, rightObtained, iconObtained;
            if (percent >= 1.0f) {
                filled = boxWidth / 2;
                leftObtained = rightObtained = iconObtained = true;
            } else if (filled < 2) {
                filled = boxWidth / 2;
                leftObtained = rightObtained = iconObtained = false;
            } else if (filled > boxWidth - 2) {
                filled = boxWidth / 2;
                leftObtained = rightObtained = true;
                iconObtained = false;
            } else {
                leftObtained = true;
                rightObtained = false;
                iconObtained = false;
            }
            int rest = boxWidth - filled;
            RenderSystem.enableBlend();
            int boxY = sy + y;
            int boxX = flipLeft ? sx + x - boxWidth + 26 + 6 : sx + x;
            int boxH = 32 + lines * font.lineHeight;
            if (!description.isEmpty()) {
                if (flipUp) g.blitSprite(TITLE_BOX, boxX, boxY + 26 - boxH, boxWidth, boxH);
                else g.blitSprite(TITLE_BOX, boxX, boxY, boxWidth, boxH);
            }
            g.blitSprite(boxSprite(leftObtained), 200, 26, 0, 0, boxX, boxY, filled, 26);
            g.blitSprite(boxSprite(rightObtained), 200, 26, 200 - rest, 0, boxX + filled, boxY, rest, 26);
            drawFrame(g, sx + x + 3, sy + y, iconObtained);

            int titleColor = 0xFF000000 | (done() ? QLConfig.advTitleDone : QLConfig.advTitleTodo);
            if (flipLeft) {
                g.drawString(font, titleText, boxX + 5, sy + y + 9, titleColor);
                if (progressText != null) g.drawString(font, progressText, sx + x - progressWidth, sy + y + 9, -1);
            } else {
                g.drawString(font, titleText, sx + x + 32, sy + y + 9, titleColor);
                if (progressText != null) g.drawString(font, progressText, sx + x + boxWidth - progressWidth - 5, sy + y + 9, -1);
            }
            int textY = flipUp ? boxY + 26 - boxH + 7 : sy + y + 9 + 17;
            for (int i = 0; i < description.size(); i++) {
                g.drawString(font, description.get(i), boxX + 5, textY + i * font.lineHeight, -5592406, false);
            }
            for (int i = 0; i < extra.size(); i++) {
                g.drawString(font, extra.get(i), boxX + 5, textY + (description.size() + 1 + i) * font.lineHeight - 2, -1, false);
            }
            g.renderFakeItem(display.getIcon(), sx + x + 8, sy + y + 5);
        }
    }
}
