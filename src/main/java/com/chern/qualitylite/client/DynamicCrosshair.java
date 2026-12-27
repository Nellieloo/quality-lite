package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;

/**
 * Dynamic Crosshair, reduced: the crosshair is only there while you hold something you aim with (a bow, a crossbow, a trident...)
 * or look at a block or a mob. A key in the controls menu switches this off until it is pressed again.
 */
public final class DynamicCrosshair {
    /** The key switches the feature off and on again, the state is remembered. */
    static boolean paused = ClientState.get("crosshair_paused", false);

    public static boolean hidden(Minecraft mc) {
        if (!QLConfig.dynamicCrosshair || paused) return false;
        Player player = mc.player;
        if (player == null || mc.gui.getDebugOverlay().showDebugScreen()) return false;
        if (QLConfig.anyItem(QLConfig.crosshairItems, player.getMainHandItem()) || QLConfig.anyItem(QLConfig.crosshairItems, player.getOffhandItem())) return false;
        HitResult hit = mc.hitResult;
        if (hit != null) {
            if (QLConfig.crosshairBlocks && hit.getType() == HitResult.Type.BLOCK) return false;
            if (QLConfig.crosshairEntities && hit.getType() == HitResult.Type.ENTITY) return false;
        }
        return true;
    }

    private DynamicCrosshair() {}
}
