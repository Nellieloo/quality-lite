package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.client.ChatHeads;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Chat Heads: the head goes in front of the first line of a message, and the whole message moves over to make room. */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    @Shadow @org.spongepowered.asm.mixin.Final private List<GuiMessage.Line> trimmedMessages;

    /** The message that is being wrapped just now (the width given to the wrapping does not say which one it is). */
    private Component ql$wrapping;

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",
            at = @At("HEAD"))
    private void ql$remember(Component message, MessageSignature signature, int addedTime, GuiMessageTag tag, boolean refresh, CallbackInfo ci) {
        ql$wrapping = message;
    }

    /** A message with a head is a bit narrower. */
    @ModifyArg(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ComponentRenderUtils;wrapComponents(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/client/gui/Font;)Ljava/util/List;"),
            index = 1)
    private int ql$narrow(int width) {
        if (QLConfig.chatHeads && ql$wrapping != null && ChatHeads.senderOf(ql$wrapping.getString()) != null) {
            return width - ChatHeads.OFFSET;
        }
        return width;
    }

    @Redirect(method = "render(Lnet/minecraft/client/gui/GuiGraphics;III)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"))
    private int ql$drawWithHead(GuiGraphics graphics, Font font, FormattedCharSequence line, int x, int y, int color) {
        if (QLConfig.chatHeads) {
            boolean[] first = new boolean[1];
            PlayerInfo sender = ChatHeads.senderOfLine(line, trimmedMessages, first);
            if (sender != null) {
                if (first[0]) ChatHeads.drawHead(graphics, sender, x, y, color);
                return graphics.drawString(font, line, x + ChatHeads.OFFSET, y, color);
            }
        }
        return graphics.drawString(font, line, x, y, color);
    }

    private boolean ql$slid;

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;III)V", at = @At("HEAD"))
    private void ql$slideIn(GuiGraphics graphics, int ticks, int mouseX, int mouseY, CallbackInfo ci) {
        float dy = com.chern.qualitylite.client.ChatAnim.messageOffset();
        ql$slid = dy > 0F;
        if (ql$slid) {
            graphics.pose().pushPose();
            graphics.pose().translate(0F, dy, 0F);
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;III)V", at = @At("RETURN"))
    private void ql$slideDone(GuiGraphics graphics, int ticks, int mouseX, int mouseY, CallbackInfo ci) {
        if (ql$slid) {
            ql$slid = false;
            graphics.pose().popPose();
        }
    }

    /** The lines of the newest message are at the start of the list: the last one of it has the index 0. */
    private void ql$animate() {
        int count = 1;
        while (count < trimmedMessages.size() && !trimmedMessages.get(count).endOfEntry()) count++;
        com.chern.qualitylite.client.ChatAnim.added(count);
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",
            at = @At("RETURN"))
    private void ql$arrived(Component message, MessageSignature signature, int addedTime, GuiMessageTag tag, boolean refresh, CallbackInfo ci) {
        if (!refresh) ql$animate();
    }
}
