// Screenshot Viewer by LGatodu47 (MIT License, see LICENSE_ScreenshotViewer_MIT.txt in the root of this jar): the look of the buttons
// with an icon on them. The code is written from scratch.
package com.chern.qualitylite.client.screenshots;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/** A normal button with a picture on it (the picture may change). */
public class IconButton extends Button {
    private static final String ICONS = "textures/gui/screenshot_viewer/";
    private final Supplier<String> icon;

    public IconButton(int x, int y, String icon, Component tooltip, OnPress onPress) {
        this(x, y, () -> icon, tooltip, onPress);
    }

    public IconButton(int x, int y, Supplier<String> icon, Component tooltip, OnPress onPress) {
        super(x, y, 20, 20, tooltip, onPress, DEFAULT_NARRATION);
        this.icon = icon;
        setTooltip(Tooltip.create(tooltip));
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.setColor(1, 1, 1, this.alpha);
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        int state = !this.active ? 0 : this.isHoveredOrFocused() ? 2 : 1;
        graphics.blitSprite(ResourceLocation.withDefaultNamespace(state == 0 ? "widget/button_disabled" : state == 2 ? "widget/button_highlighted" : "widget/button"), getX(), getY(), getWidth(), getHeight());
        graphics.blit(ResourceLocation.fromNamespaceAndPath("qualitylite", ICONS + icon.get() + ".png"), getX(), getY(), 0, 0, getWidth(), getHeight(), 20, 20);
        graphics.setColor(1, 1, 1, 1);
    }
}
