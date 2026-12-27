package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.Locale;

/**
 * Clickable Advancements: the advancement in the "X has made the advancement [Name]" chat message can be clicked, it opens the
 * advancements screen on the right tab, scrolled to that advancement, which blinks a few times.
 */
public final class AdvancementLinks {
    private static final String VALUE = "qualitylite_advancement:";
    private static final String PREFIX = "chat.type.advancement.";

    public static void onChat(ClientChatReceivedEvent event) {
        if (!QLConfig.clickableAdvancements) return;
        Component message = event.getMessage();
        if (!(message.getContents() instanceof TranslatableContents contents) || !contents.getKey().startsWith(PREFIX)) return;
        Object[] args = contents.getArgs();
        if (args.length < 2 || !(args[1] instanceof Component advancement)) return;

        String frame = contents.getKey().substring(PREFIX.length());
        String title = advancement.getString();
        if (title.startsWith("[") && title.endsWith("]")) title = title.substring(1, title.length() - 1);
        AdvancementHolder found = find(title, frame);
        // when the advancement list has not caught up with the message yet, the title is looked up at click time
        String target = found != null ? "id:" + found.id() : "title:" + frame + "|" + title;

        Component hint = Component.translatable("qualitylite.advancement.click").withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC);
        MutableComponent clickable = advancement.copy().withStyle(style -> {
            HoverEvent hover = style.getHoverEvent();
            Component text = hover == null ? null : hover.getValue(HoverEvent.Action.SHOW_TEXT);
            Component extended = text == null ? hint : text.copy().append("\n").append(hint);
            return style.withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, VALUE + target))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, extended));
        });

        Object[] changed = args.clone();
        changed[1] = clickable;
        event.setMessage(Component.translatable(contents.getKey(), changed).withStyle(message.getStyle()));
    }

    /**
     * A click on the link in the chat. The link is a "change page" click event with a value of our own: vanilla ignores it in
     * the chat (a command would not do, client commands cannot be run from a click event in 1.20.1), so it is caught here.
     */
    public static void onMouseClicked(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != 0 || !(event.getScreen() instanceof ChatScreen)) return;
        Minecraft mc = Minecraft.getInstance();
        Style style = mc.gui.getChat().getClickedComponentStyleAt(event.getMouseX(), event.getMouseY());
        ClickEvent click = style == null ? null : style.getClickEvent();
        if (click == null || click.getAction() != ClickEvent.Action.CHANGE_PAGE || !click.getValue().startsWith(VALUE)) return;
        event.setCanceled(true);
        open(mc, click.getValue().substring(VALUE.length()));
    }

    private static void open(Minecraft mc, String target) {
        if (mc.getConnection() == null) return;
        ClientAdvancements advancements = mc.getConnection().getAdvancements();
        AdvancementHolder advancement = null;
        if (target.startsWith("id:")) {
            ResourceLocation id = ResourceLocation.tryParse(target.substring(3));
            if (id != null) {
                AdvancementNode node = advancements.getTree().get(id);
                if (node != null) advancement = node.holder();
            }
        } else if (target.startsWith("title:")) {
            String rest = target.substring(6);
            int bar = rest.indexOf('|');
            if (bar > 0) advancement = find(rest.substring(bar + 1), rest.substring(0, bar));
        }
        if (advancement == null) return;
        BetterAdvancementsScreen.pendingFocus = advancement;
        mc.setScreen(new AdvancementsScreen(advancements));
        if (!(mc.screen instanceof BetterAdvancementsScreen)) {
            // the vanilla screen: at least the right tab
            AdvancementNode node = advancements.getTree().get(advancement);
            if (node != null) advancements.setSelectedTab(node.root().holder(), true);
        }
        BetterAdvancementsScreen.pendingFocus = null;
    }

    /** The advancement with this title; when several have it, the one whose frame matches the message ("task", "goal", "challenge"). */
    private static AdvancementHolder find(String title, String frame) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return null;
        AdvancementHolder fallback = null;
        for (AdvancementNode node : mc.getConnection().getAdvancements().getTree().nodes()) {
            DisplayInfo display = node.advancement().display().orElse(null);
            if (display == null || !display.getTitle().getString().equals(title)) continue;
            if (fallback == null) fallback = node.holder();
            AdvancementType type = display.getType();
            if (type.getSerializedName().toLowerCase(Locale.ROOT).equals(frame)) return node.holder();
        }
        return fallback;
    }

    private AdvancementLinks() {}
}
