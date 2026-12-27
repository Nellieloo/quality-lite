package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Client-only wiring. Only referenced behind a Dist check, so it never loads on a dedicated server. */
public final class ClientInit {
    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(ClientInit::onScreenOpening);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre e) -> {
            if (!(Minecraft.getInstance().gui instanceof net.minecraftforge.client.gui.overlay.ForgeGui gui)) return;
            var n = e.getOverlay();
            if (n == net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.PLAYER_HEALTH.type()) {
                int left = OverflowBars.health(e.getGuiGraphics(), gui.leftHeight);
                if (left >= 0) { gui.leftHeight = left; e.setCanceled(true); }
            } else if (n == net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.ARMOR_LEVEL.type()) {
                int left = OverflowBars.armor(e.getGuiGraphics(), gui.leftHeight);
                if (left >= 0) { gui.leftHeight = left; e.setCanceled(true); }
            }
        });
        DarkWindowBar.init();
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) PackActions.tick();
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Render.Post e) -> {
            if (e.getScreen() instanceof net.minecraft.client.gui.screens.packs.PackSelectionScreen screen) PackActions.render(screen, e.getGuiGraphics(), e.getMouseX(), e.getMouseY());
        });
        FMLJavaModLoadingContext.get().getModEventBus().addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) ->
                e.registerBlockEntityRenderer(com.chern.qualitylite.chop.QLBlocks.ANVIL_ENTITY.get(), AnvilRenderer::new));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem e) -> {
            if (e.getLevel().isClientSide && NameTagScreen.tryOpen(e.getEntity(), e.getHand(), e.getItemStack())) {
                e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                e.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getLevel().isClientSide && NameTagScreen.tryOpen(e.getEntity(), e.getHand(), e.getItemStack())) {
                e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
                e.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.START) InvMove.onTick();
        });

        net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new HiddenKeysScreen(parent)));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Init.Post e) -> HiddenKeysScreen.onInit(e.getScreen(), e::addListener));

        MinecraftForge.EVENT_BUS.addListener(EffectInsights::onFrame);
        MinecraftForge.EVENT_BUS.addListener(EffectInsights::onEffects);
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGH, (net.minecraftforge.client.event.ScreenEvent.Render.Post e) -> EffectInsights.onRender(e));

        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.RenderTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.START) ScreenBlur.newFrame();
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,
                (net.minecraftforge.event.entity.player.ItemTooltipEvent e) -> InvMove.onTooltip(e.getItemStack()));
        ClimbClient.registerEmf();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) ClimbClient.tick();
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.MovementInputUpdateEvent e) -> ClimbClient.input(e.getEntity(), e.getInput()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered e) -> {
            if (ClimbClient.click(e.getKeyMapping())) {
                e.setSwingHand(false);
                e.setCanceled(true);
            }
        });
        ClientTweaks.init(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) ItemHighlighter.tick();
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderGuiOverlayEvent.Post e) -> {
            if (e.getOverlay() == net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.type()) ItemHighlighter.drawHotbar(e.getGuiGraphics());
        });
        MinecraftForge.EVENT_BUS.addListener(MouseTweaks::onScroll);
        MinecraftForge.EVENT_BUS.addListener(ClientChop::onLogout);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ChoppedLogModel::replaceModels);
        MinecraftForge.EVENT_BUS.addListener(ServerListFix::onRender);
        MinecraftForge.EVENT_BUS.addListener(AdvancementLinks::onChat);
        MinecraftForge.EVENT_BUS.addListener(com.chern.qualitylite.client.screenshots.ScreenshotLinks::onInit);
        MinecraftForge.EVENT_BUS.addListener(com.chern.qualitylite.client.screenshots.ScreenshotLinks::onChat);
        MinecraftForge.EVENT_BUS.addListener(com.chern.qualitylite.client.screenshots.ScreenshotLinks::onMouseClicked);
        MinecraftForge.EVENT_BUS.addListener(ClientBees::onRenderPre);
        MinecraftForge.EVENT_BUS.addListener(ClientBees::onRenderPost);
        MinecraftForge.EVENT_BUS.addListener(ClientBees::onTooltip);
        MinecraftForge.EVENT_BUS.addListener(MiningSpeedTooltip::onTooltip);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, false,
                net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent.class, QuarkMiningRow::onRegisterFactories);
        MinecraftForge.EVENT_BUS.addListener(AdvancementLinks::onMouseClicked);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Init.Post e) -> CraftingTweaks.onInit(e.getScreen(), e::addListener, e::removeListener, e.getListenersList()));
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST,
                (net.minecraftforge.client.event.ScreenEvent.Render.Pre e) -> MenuFx.screenFirst(e.getGuiGraphics(), e.getScreen()));
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,
                (net.minecraftforge.client.event.ScreenEvent.Render.Post e) -> MenuFx.screenLast(e.getGuiGraphics()));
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
}
