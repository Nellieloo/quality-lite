package com.chern.qualitylite.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The window to rename a name tag, opened with Shift + right click. */
public class NameTagScreen extends Screen {
    private final int hand;
    private final String initial;
    private EditBox box;

    public NameTagScreen(int hand, String initial) {
        super(Component.translatable("qualitylite.nametag.title"));
        this.hand = hand;
        this.initial = initial;
    }

    /** Called on the client when the player uses a name tag while sneaking. True if the use was taken. */
    public static boolean tryOpen(net.minecraft.world.entity.player.Player player, InteractionHand hand, ItemStack stack) {
        if (!com.chern.qualitylite.QLConfig.anvilNameTag || !player.isShiftKeyDown() || !stack.is(Items.NAME_TAG)) return false;
        if (!com.chern.qualitylite.QLNet.serverHas(com.chern.qualitylite.QLNet.NameTagMessage.TYPE)) return false;
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.screen instanceof NameTagScreen) return true;
        mc.setScreen(new NameTagScreen(hand == InteractionHand.OFF_HAND ? 1 : 0, stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) ? stack.getHoverName().getString() : ""));
        return true;
    }

    @Override
    protected void init() {
        box = new EditBox(font, width / 2 - 100, height / 2 - 20, 200, 20, title);
        box.setMaxLength(50);
        box.setValue(initial);
        addRenderableWidget(box);
        setInitialFocus(box);
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> done()).bounds(width / 2 - 100, height / 2 + 10, 98, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose()).bounds(width / 2 + 2, height / 2 + 10, 98, 20).build());
    }

    private void done() {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.chern.qualitylite.QLNet.NameTagMessage(hand, box.getValue()));
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 257 || key == 335) {
            done();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, title, width / 2, height / 2 - 40, 0xFFFFFF);
    }
}
