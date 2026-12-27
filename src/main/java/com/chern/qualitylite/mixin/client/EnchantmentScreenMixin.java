package com.chern.qualitylite.mixin.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.client.ClientMagic;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.ChatFormatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** The book of the screen is a button that rerolls the offers; with the option on the tooltip lists every enchantment of an offer. */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenMixin extends AbstractContainerScreen<EnchantmentMenu> {
    private static final int BTN_X = 17, BTN_Y = 19, BTN_W = 32, BTN_H = 22;

    private EnchantmentScreenMixin(EnchantmentMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private boolean ql$replacesBook() {
        return QLConfig.magicReroll && !QLConfig.magicKeepBook;
    }

    @Redirect(method = "renderBook",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/BookModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"))
    private void ql$noBook(BookModel model, PoseStack pose, VertexConsumer consumer, int light, int overlay, float r, float g, float b, float a) {
        if (!ql$replacesBook()) model.renderToBuffer(pose, consumer, light, overlay, r, g, b, a);
    }

    private boolean ql$over(double mx, double my) {
        return isHovering(BTN_X, BTN_Y, BTN_W, BTN_H, mx, my);
    }

    private boolean ql$canReroll() {
        var player = Minecraft.getInstance().player;
        if (player == null || menu.getSlot(0).getItem().isEmpty()) return false;
        if (menu.costs[0] <= 0 && menu.costs[1] <= 0 && menu.costs[2] <= 0) return false;
        return player.getAbilities().instabuild
                || (player.experienceLevel >= QLConfig.magicRerollLevels && (QLConfig.magicRerollLapis <= 0 || menu.getSlot(1).getItem().getCount() >= QLConfig.magicRerollLapis));
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void ql$button(GuiGraphics g, int mx, int my, float partial, CallbackInfo ci) {
        if (!QLConfig.magicReroll) return;
        boolean over = ql$over(mx, my);
        if (!ql$replacesBook()) {
            if (over) g.renderTooltip(font, Component.translatable("qualitylite.magic.reroll"), mx, my);
            return;
        }
        boolean enabled = ql$canReroll();
        int x = leftPos + BTN_X, y = topPos + BTN_Y;
        g.fill(x, y, x + BTN_W, y + BTN_H, 0xFF000000);
        int face = !enabled ? 0xFF555555 : over ? 0xFF7A7AB8 : 0xFF8B8B8B;
        g.fill(x + 1, y + 1, x + BTN_W - 1, y + BTN_H - 1, face);
        g.fill(x + 1, y + 1, x + BTN_W - 1, y + 2, enabled ? 0xFFFFFFFF : 0xFF777777);
        g.fill(x + 1, y + 1, x + 2, y + BTN_H - 1, enabled ? 0xFFFFFFFF : 0xFF777777);
        g.fill(x + 1, y + BTN_H - 2, x + BTN_W - 1, y + BTN_H - 1, 0xFF373737);
        g.fill(x + BTN_W - 2, y + 1, x + BTN_W - 1, y + BTN_H - 1, 0xFF373737);
        g.pose().pushPose();
        g.pose().translate(x + BTN_W / 2F, y + BTN_H / 2F, 0);
        g.pose().scale(1.8F, 1.8F, 1F);
        Component arrow = Component.literal("\u21BB");
        g.drawString(font, arrow, -font.width(arrow) / 2, -4, enabled ? 0xFFFFFF : 0xA0A0A0, false);
        g.pose().popPose();
        if (over) {
            List<Component> tip = new java.util.ArrayList<>();
            tip.add(Component.translatable("qualitylite.magic.reroll"));
            if (QLConfig.magicRerollLevels > 0) tip.add(Component.translatable("qualitylite.magic.cost", QLConfig.magicRerollLevels).withStyle(enabled ? ChatFormatting.GRAY : ChatFormatting.RED));
            if (QLConfig.magicRerollLapis > 0) tip.add(Component.translatable("qualitylite.magic.cost_lapis", QLConfig.magicRerollLapis).withStyle(ChatFormatting.GRAY));
            g.renderComponentTooltip(font, tip, mx, my);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void ql$click(double mx, double my, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button != 0 || !QLConfig.magicReroll || !ql$over(mx, my)) return;
        if (ql$replacesBook() && !ql$canReroll()) {
            cir.setReturnValue(true);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.handleInventoryButtonClick(menu.containerId, 3);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        cir.setReturnValue(true);
    }

    /** Every enchantment of the hovered offer (the server sends them only if its config allows). */
    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderComponentTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;II)V"), index = 1)
    private List<Component> ql$allEnchantments(List<Component> lines) {
        var mc = Minecraft.getInstance();
        double scale = mc.getWindow().getGuiScale();
        double mx = mc.mouseHandler.xpos() / scale, my = mc.mouseHandler.ypos() / scale;
        for (int slot = 0; slot < 3; slot++) {
            if (isHovering(60, 14 + 19 * slot, 108, 17, mx, my)) {
                List<Component> extra = ClientMagic.lines(menu.containerId, slot);
                if (!extra.isEmpty() && !lines.isEmpty()) {
                    int at = 1;
                    for (Component line : extra) {
                        if (!lines.get(0).getString().startsWith(line.getString())) lines.add(at++, line);
                    }
                }
                break;
            }
        }
        return lines;
    }
}
