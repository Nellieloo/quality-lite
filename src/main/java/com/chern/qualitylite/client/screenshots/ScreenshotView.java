// Screenshot Viewer by LGatodu47 (MIT License, see LICENSE_ScreenshotViewer_MIT.txt in the root of this jar) is the model for this
// screen: its buttons and icons, the layout of the list and the enlarged view. The code is written from scratch.
package com.chern.qualitylite.client.screenshots;

import com.chern.qualitylite.client.screenshots.Shots.Shot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import javax.imageio.ImageIO;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

/** One screenshot, as big as fits; arrows go to the next and the previous one. */
public class ScreenshotView extends Screen {
    private final ScreenshotsScreen parent;
    private int index;

    public ScreenshotView(ScreenshotsScreen parent, int index) {
        super(Component.translatable("screen.qualitylite.screenshots"));
        this.parent = parent;
        this.index = index;
    }

    private Shot shot() {
        return parent.shots().get(index);
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("<"), b -> go(-1)).bounds(8, height / 2 - 10, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> go(1)).bounds(width - 28, height / 2 - 10, 20, 20).build());
        addRenderableWidget(new IconButton(width - 28, 8, "close", Component.translatable("screen.qualitylite.screenshots.close"), b -> onClose()));
        addRenderableWidget(new IconButton(width - 52, 8, "delete", Component.translatable("screen.qualitylite.screenshots.delete"), b -> askDelete()));
        addRenderableWidget(new IconButton(width - 76, 8, "copy", Component.translatable("screen.qualitylite.screenshots.copy"), b -> copy()));
    }

    private void go(int step) {
        int n = parent.shots().size();
        if (n == 0) return;
        index = Math.floorMod(index + step, n);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private void askDelete() {
        Shot shot = shot();
        minecraft.setScreen(new ConfirmScreen(yes -> {
            minecraft.setScreen(this);
            if (!yes) return;
            parent.delete(shot);
            if (parent.shots().isEmpty()) {
                onClose();
            } else {
                index = Math.min(index, parent.shots().size() - 1);
            }
        }, Component.translatable("screen.qualitylite.screenshots.delete_one", shot.name()),
                Component.translatable("screen.qualitylite.screenshots.delete_warning")));
    }

    private void copy() {
        boolean ok = copyImage(shot().file);
        minecraft.getToasts().addToast(SystemToast.multiline(minecraft, SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                Component.translatable(ok ? "screen.qualitylite.screenshots.copied" : "screen.qualitylite.screenshots.copy_failed"),
                Component.literal(shot().name())));
    }

    /** The picture goes to the clipboard (where the system has one for pictures). */
    private static boolean copyImage(Path file) {
        try {
            if (java.awt.GraphicsEnvironment.isHeadless()) return false;
            BufferedImage image = ImageIO.read(file.toFile());
            if (image == null) return false;
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new Transferable() {
                @Override
                public DataFlavor[] getTransferDataFlavors() {
                    return new DataFlavor[]{DataFlavor.imageFlavor};
                }

                @Override
                public boolean isDataFlavorSupported(DataFlavor flavor) {
                    return DataFlavor.imageFlavor.equals(flavor);
                }

                @Override
                public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
                    if (!isDataFlavorSupported(flavor)) throw new UnsupportedFlavorException(flavor);
                    return image;
                }
            }, null);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xE0000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);               // the background and the buttons
        if (parent.shots().isEmpty()) {
            onClose();
            return;
        }
        Shot shot = shot();
        Shots.request(shot);
        int areaW = width - 72, areaH = height - 64;
        if (shot.ready()) {
            Shots.touch(shot);
            double scale = Math.min((double) areaW / shot.width, (double) areaH / shot.height);
            int dw = (int) (shot.width * scale), dh = (int) (shot.height * scale);
            graphics.blit(shot.texture, (width - dw) / 2, 32 + (areaH - dh) / 2, dw, dh, 0, 0, shot.width, shot.height, shot.width, shot.height);
        } else {
            graphics.drawCenteredString(font, "...", width / 2, height / 2 - 4, 0x777777);
        }
        graphics.drawString(font, shot.name(), 36, 14, 0xFFFFFF);
        Component position = Component.literal((index + 1) + " / " + parent.shots().size());
        graphics.drawCenteredString(font, position, width / 2, height - 20, 0xAAAAAA);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double delta) {
        go(delta > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_LEFT) {
            go(-1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT) {
            go(1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
