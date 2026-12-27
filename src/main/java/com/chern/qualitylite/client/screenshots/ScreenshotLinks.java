package com.chern.qualitylite.client.screenshots;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.nio.file.Path;

/** How the screenshot screen is reached: a button on the title and pause screens, and the link in the chat after a screenshot. */
public final class ScreenshotLinks {
    private static final String VALUE = "qualitylite_screenshot:";

    /** The button goes to the left of the bottom row of buttons. */
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!QLConfig.screenshotViewer) return;
        Screen screen = event.getScreen();
        if (!(screen instanceof TitleScreen) && !(screen instanceof PauseScreen)) return;
        // next to the Options button: on the title screen the language button is there too, so one more step to the left
        AbstractWidget options = null;
        for (GuiEventListener listener : event.getListenersList()) {
            if (listener instanceof AbstractWidget widget && widget.getMessage().getContents() instanceof TranslatableContents tc
                    && tc.getKey().equals("menu.options")) {
                options = widget;
                break;
            }
        }
        if (options == null) return;
        int left = options.getX() - (screen instanceof TitleScreen ? 48 : 24), bottom = options.getY();
        event.addListener(new IconButton(left, bottom, "screenshot_viewer", Component.translatable("screen.qualitylite.screenshots"),
                b -> Minecraft.getInstance().setScreen(new ScreenshotsScreen(screen))));
    }

    /** The "Saved screenshot as ..." link opens the screenshot in the viewer (a click event of our own that vanilla ignores). */
    public static void onChat(ClientChatReceivedEvent event) {
        if (!QLConfig.screenshotViewer) return;
        Component message = event.getMessage();
        if (!(message.getContents() instanceof TranslatableContents contents) || !contents.getKey().equals("screenshot.success")) return;
        Object[] args = contents.getArgs();
        if (args.length < 1 || !(args[0] instanceof Component link)) return;
        ClickEvent click = link.getStyle().getClickEvent();
        if (click == null || click.getAction() != ClickEvent.Action.OPEN_FILE) return;
        Object[] changed = args.clone();
        changed[0] = link.copy().withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, VALUE + click.getValue())));
        event.setMessage(Component.translatable(contents.getKey(), changed).withStyle(message.getStyle()));
    }

    public static void onMouseClicked(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != 0 || !(event.getScreen() instanceof ChatScreen)) return;
        Minecraft mc = Minecraft.getInstance();
        Style style = mc.gui.getChat().getClickedComponentStyleAt(event.getMouseX(), event.getMouseY());
        ClickEvent click = style == null ? null : style.getClickEvent();
        if (click == null || click.getAction() != ClickEvent.Action.CHANGE_PAGE || !click.getValue().startsWith(VALUE)) return;
        event.setCanceled(true);
        mc.setScreen(new ScreenshotsScreen(null, Path.of(click.getValue().substring(VALUE.length()))));
    }

    private ScreenshotLinks() {}
}
