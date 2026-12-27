package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only wiring. Only referenced behind a Dist check, so it never loads on a dedicated server. */
public final class ClientInit {
    public static void init(net.neoforged.bus.api.IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(ClientInit::onScreenOpening);
        DarkWindowBar.init();
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> PackActions.tick());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ScreenEvent.Render.Post e) -> {
            if (e.getScreen() instanceof net.minecraft.client.gui.screens.packs.PackSelectionScreen screen) PackActions.render(screen, e.getGuiGraphics(), e.getMouseX(), e.getMouseY());
        });
        modBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) ->
                e.registerBlockEntityRenderer(com.chern.qualitylite.chop.QLBlocks.ANVIL_ENTITY.get(), AnvilRenderer::new));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem e) -> {
            if (e.getLevel().isClientSide && NameTagScreen.tryOpen(e.getEntity(), e.getHand(), e.getItemStack())) {
                e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getLevel().isClientSide && NameTagScreen.tryOpen(e.getEntity(), e.getHand(), e.getItemStack())) {
                e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                e.setCanceled(true);
            }
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Pre e) -> InvMove.onTick());

        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ScreenEvent.Init.Post e) -> HiddenKeysScreen.onInit(e.getScreen(), e::addListener));

        NeoForge.EVENT_BUS.addListener(EffectInsights::onFrame);
        NeoForge.EVENT_BUS.addListener(EffectInsights::onEffects);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGH, (net.neoforged.neoforge.client.event.ScreenEvent.Render.Post e) -> EffectInsights.onRender(e));

        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre e) -> {
            var n = e.getName();
            var gui = Minecraft.getInstance().gui;
            if (n.equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.PLAYER_HEALTH)) {
                int left = OverflowBars.health(e.getGuiGraphics(), gui.leftHeight);
                if (left >= 0) { gui.leftHeight = left; e.setCanceled(true); }
            } else if (n.equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.ARMOR_LEVEL)) {
                int left = OverflowBars.armor(e.getGuiGraphics(), gui.leftHeight);
                if (left >= 0) { gui.leftHeight = left; e.setCanceled(true); }
            }
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,
                (net.neoforged.neoforge.event.entity.player.ItemTooltipEvent e) -> InvMove.onTooltip(e.getItemStack()));
        ClimbClient.registerEmf();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> ClimbClient.tick());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.MovementInputUpdateEvent e) -> ClimbClient.input(e.getEntity(), e.getInput()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered e) -> {
            if (ClimbClient.click(e.getKeyMapping())) {
                e.setSwingHand(false);
                e.setCanceled(true);
            }
        });
        ClientTweaks.init(modBus);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> ItemHighlighter.tick());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Post e) -> {
            if (e.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR)) ItemHighlighter.drawHotbar(e.getGuiGraphics());
        });
        NeoForge.EVENT_BUS.addListener(MouseTweaks::onScroll);
        NeoForge.EVENT_BUS.addListener(ClientChop::onLogout);
        modBus.addListener(ChoppedLogModel::replaceModels);
        NeoForge.EVENT_BUS.addListener(AdvancementLinks::onChat);
        NeoForge.EVENT_BUS.addListener(com.chern.qualitylite.client.screenshots.ScreenshotLinks::onInit);
        NeoForge.EVENT_BUS.addListener(com.chern.qualitylite.client.screenshots.ScreenshotLinks::onChat);
        NeoForge.EVENT_BUS.addListener(com.chern.qualitylite.client.screenshots.ScreenshotLinks::onMouseClicked);
        NeoForge.EVENT_BUS.addListener(ClientBees::onTooltip);
        NeoForge.EVENT_BUS.addListener(MiningSpeedTooltip::onTooltip);
        modBus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false,
                net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent.class, QuarkMiningRow::onRegisterFactories);
        NeoForge.EVENT_BUS.addListener(AdvancementLinks::onMouseClicked);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ScreenEvent.Init.Post e) -> CraftingTweaks.onInit(e.getScreen(), e::addListener, e::removeListener, e.getListenersList()));
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST,
                (net.neoforged.neoforge.client.event.ScreenEvent.Render.Pre e) -> MenuFx.screenFirst(e.getGuiGraphics(), e.getScreen()));
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,
                (net.neoforged.neoforge.client.event.ScreenEvent.Render.Post e) -> MenuFx.screenLast(e.getGuiGraphics()));
    }

    /** Swaps the vanilla advancements screen for the full-screen one. */
    private static void onScreenOpening(ScreenEvent.Opening event) {
        if (!QLConfig.advEnabled || !(event.getNewScreen() instanceof AdvancementsScreen)) return;
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            event.setNewScreen(new BetterAdvancementsScreen(connection.getAdvancements()));
        }
    }

    private ClientInit() {}

    public static void registerConfigScreen(net.neoforged.fml.ModContainer container) {
        container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class, (c, parent) -> new HiddenKeysScreen(parent));
    }
}
