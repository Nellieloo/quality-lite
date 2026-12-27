package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraftforge.client.ExtendedServerListData;
import net.minecraftforge.client.event.ScreenEvent;

/**
 * My Server Is Compatible: the server list never calls a modded server "Incompatible FML modded server".
 * Forge decides that from the ping data (a proxy in front of the server, or a mismatch that does not stop anyone from
 * joining, are the usual causes); the verdict is simply overwritten with "compatible".
 */
public final class ServerListFix {
    public static void onRender(ScreenEvent.Render.Pre event) {
        if (!QLConfig.serverCompatible || !(event.getScreen() instanceof JoinMultiplayerScreen screen)) return;
        ServerList servers = screen.getServers();
        for (int i = 0; i < servers.size(); i++) fix(servers.get(i));
    }

    /** The ping comes back after the list is built and replaces the data, so this runs every frame. */
    public static void fix(ServerData server) {
        ExtendedServerListData data = server.forgeData;
        if (data != null && !data.isCompatible() && "FML".equals(data.type())) {
            server.forgeData = new ExtendedServerListData(data.type(), true, data.numberOfMods(), null, data.truncated());
        }
    }

    private ServerListFix() {}
}
