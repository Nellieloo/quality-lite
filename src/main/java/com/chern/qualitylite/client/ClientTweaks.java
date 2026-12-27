package com.chern.qualitylite.client;

import com.chern.qualitylite.Poses;
import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.QLNet;
import com.chern.qualitylite.mixin.client.MinecraftAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** Remove Mouseover Highlight and Accurate Block Placement, plus the two key bindings that go with them. */
public final class ClientTweaks {
    private static final String CATEGORY = "key.categories.qualitylite";
    private static final KeyMapping TOGGLE_OUTLINE =
            new KeyMapping("key.qualitylite.toggle_outline", InputConstants.UNKNOWN.getValue(), CATEGORY);
    private static final KeyMapping TOGGLE_PLACEMENT =
            new KeyMapping("key.qualitylite.toggle_placement", InputConstants.UNKNOWN.getValue(), CATEGORY);
    private static final KeyMapping TOGGLE_CROSSHAIR =
            new KeyMapping("key.qualitylite.toggle_crosshair", InputConstants.UNKNOWN.getValue(), CATEGORY);
    private static final KeyMapping SCREENSHOTS =
            new KeyMapping("key.qualitylite.screenshots", InputConstants.UNKNOWN.getValue(), CATEGORY);
    private static final KeyMapping SIT =
            new KeyMapping("key.qualitylite.sit", InputConstants.Type.KEYSYM, org.lwjgl.glfw.GLFW.GLFW_KEY_Z, CATEGORY);
    private static final KeyMapping LIE =
            new KeyMapping("key.qualitylite.lie", InputConstants.Type.KEYSYM, org.lwjgl.glfw.GLFW.GLFW_KEY_X, CATEGORY);
    private static final KeyMapping CHOP_MODE =
            new KeyMapping("key.qualitylite.chop_mode", InputConstants.Type.KEYSYM, org.lwjgl.glfw.GLFW.GLFW_KEY_N, CATEGORY);

    /** The outline is hidden while the feature is on, the key flips this to bring it back. */
    private static boolean outlineShown = ClientState.get("outline_shown", false);
    private static boolean placementPaused = ClientState.get("placement_paused", true);

    private record Target(BlockPos pos, Direction face) {}

    private static Target previous;
    /** A new target came up and its block has not been placed yet (it may not fit next to the player for a moment). */
    private static boolean pending;
    /** The target is the very block that was just placed (same face again), and where the player stood when it came up. */
    private static boolean chain;
    private static net.minecraft.world.phys.Vec3 anchor;

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.register(TOGGLE_OUTLINE);
            e.register(TOGGLE_PLACEMENT);
            e.register(TOGGLE_CROSSHAIR);
            e.register(CHOP_MODE);
            e.register(SIT);
            e.register(SCREENSHOTS);
            e.register(LIE);
            e.register(ClimbClient.KEY);
        });
        NeoForge.EVENT_BUS.addListener(ClientTweaks::onTick);
        NeoForge.EVENT_BUS.addListener(ClientTweaks::onTickPre);
        NeoForge.EVENT_BUS.addListener(ClientTweaks::onHighlight);
    }

    private static void onHighlight(RenderHighlightEvent.Block event) {
        if (QLConfig.outlineHidden && !outlineShown) event.setCanceled(true);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        {
            while (TOGGLE_OUTLINE.consumeClick()) {
                outlineShown = !outlineShown;
                ClientState.set("outline_shown", outlineShown);
                message(mc, outlineShown ? "qualitylite.outline.shown" : "qualitylite.outline.hidden");
            }
            while (CHOP_MODE.consumeClick()) ClientChop.cycle(mc);
            while (SCREENSHOTS.consumeClick()) {
                if (QLConfig.screenshotViewer && mc.screen == null) mc.setScreen(new com.chern.qualitylite.client.screenshots.ScreenshotsScreen(null));
            }
            while (SIT.consumeClick()) sendPose(mc, QLConfig.sittingEnabled, Poses.SIT);
            while (LIE.consumeClick()) sendPose(mc, QLConfig.lyingEnabled, Poses.LIE);
            while (TOGGLE_CROSSHAIR.consumeClick()) {
                DynamicCrosshair.paused = !DynamicCrosshair.paused;
                ClientState.set("crosshair_paused", DynamicCrosshair.paused);
                message(mc, DynamicCrosshair.paused ? "qualitylite.crosshair.off" : "qualitylite.crosshair.on");
            }
            while (TOGGLE_PLACEMENT.consumeClick()) {
                placementPaused = !placementPaused;
                ClientState.set("placement_paused", placementPaused);
                message(mc, placementPaused ? "qualitylite.placement.off" : "qualitylite.placement.on");
            }
        }
    }

    private static void onTickPre(ClientTickEvent.Pre event) {
        accuratePlacement(Minecraft.getInstance());
    }

    private static void sendPose(Minecraft mc, boolean enabled, int action) {
        if (enabled && QLNet.serverHas(QLNet.PoseMessage.TYPE)) {
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new QLNet.PoseMessage(action));
        }
    }

    /** Keys of features that are switched off in the config do not show up in the controls list. */
    public static boolean isHidden(KeyMapping key) {
        if (HiddenKeys.is(key)) return true;
        if (key == SIT) return !QLConfig.sittingEnabled;
        if (key == SCREENSHOTS) return !QLConfig.screenshotViewer;
        if (key == LIE) return !QLConfig.lyingEnabled;
        if (key == ClimbClient.KEY) return !QLConfig.climbEnabled;
        if (key == CHOP_MODE) return !QLConfig.chopEnabled;
        if (key == TOGGLE_OUTLINE) return !QLConfig.outlineHidden;
        if (key == TOGGLE_PLACEMENT) return !QLConfig.accuratePlacement;
        if (key == TOGGLE_CROSSHAIR) return !QLConfig.dynamicCrosshair;
        return false;
    }

    private static void message(Minecraft mc, String key) {
        if (mc.player != null) mc.player.displayClientMessage(Component.translatable(key), true);
    }

    /**
     * While the use key is held, the 4 tick pause between two uses is skipped whenever the crosshair has moved to
     * another block (or face) since the last tick. The target is looked up again at the start of every tick, so a block
     * placed in the previous tick is already the new target (a pole being extended keeps up with a fast flight).
     * If the new block would still overlap the player (flying away from a pole), the placement waits for the first tick
     * in which it fits instead of failing and then sitting out the 4 tick pause.
     */
    private static void accuratePlacement(Minecraft mc) {
        if (!QLConfig.accuratePlacement || placementPaused || mc.player == null || mc.level == null || mc.screen != null
                || !mc.options.keyUse.isDown() || mc.player.isUsingItem()
                || !(mc.player.getMainHandItem().getItem() instanceof BlockItem
                || mc.player.getOffhandItem().getItem() instanceof BlockItem)) {
            previous = null;
            pending = false;
            return;
        }
        mc.gameRenderer.pick(1.0F);
        Target current = null;
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            current = new Target(hit.getBlockPos().immutable(), hit.getDirection());
        }
        if (current == null) {
            pending = false;
        } else {
            if (!current.equals(previous)) {
                pending = true;
                chain = previous != null && current.face() == previous.face() && current.pos().equals(previous.pos().relative(previous.face()));
                anchor = mc.player.position();
            }
            // Standing still, a placed block becomes the next target at once and a row would shoot out towards the player
            // (the closer, the faster). Such a row only speeds up once the player has moved away along it; otherwise
            // the pace of the game stays.
            if (pending && (!chain || mc.player.position().subtract(anchor).dot(
                    net.minecraft.world.phys.Vec3.atLowerCornerOf(current.face().getNormal())) >= 0.5)) {
                BlockPos spot = current.pos().relative(current.face());
                Item held = mc.player.getMainHandItem().getItem() instanceof BlockItem
                        ? mc.player.getMainHandItem().getItem() : mc.player.getOffhandItem().getItem();
                if (!mc.level.getBlockState(spot).canBeReplaced()) {
                    pending = false;
                } else if (mc.level.isUnobstructed(((BlockItem) held).getBlock().defaultBlockState(), spot,
                        CollisionContext.of(mc.player))) {
                    ((MinecraftAccessor) mc).ql$setRightClickDelay(0);
                    pending = false;
                }
            }
        }
        previous = current;
    }

    private ClientTweaks() {}
}
