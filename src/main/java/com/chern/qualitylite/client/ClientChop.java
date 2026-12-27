package com.chern.qualitylite.client;

import com.chern.qualitylite.QLConfig;
import com.chern.qualitylite.QLNet;
import com.chern.qualitylite.TreeChop;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;

/** Client side of tree felling: the player's own mode, the key that changes it, and not hiding a log that is only chopped. */
public final class ClientChop {
    private static QLConfig.ChopMode mode = null;
    public static QLConfig.ChopMode mode() {
        return mode != null ? mode : QLConfig.chopDefaultMode;
    }

    /** The server told us the mode it has stored for us. */
    public static void received(QLConfig.ChopMode stored) {
        mode = stored;
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        mode = null;
    }

    /** What the tree around a log looks like to the player: its size and how far the chopping has got. */
    public record Info(int logs, int done, int needed) {}

    private static BlockPos infoPos;
    private static long infoTime = Long.MIN_VALUE;
    private static Info infoCache;

    /** For tooltip mods. Null when breaking this block would not chop a tree. Cached for a few ticks, a tree search is not free. */
    public static Info info(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.player.Player player) {
        if (!QLConfig.chopEnabled || !TreeChop.isLog(state) || !TreeChop.wouldChop(player, mode())) return null;
        long now = level.getGameTime() / 4;
        if (!pos.equals(infoPos) || now != infoTime) {
            infoPos = pos.immutable();
            infoTime = now;
            TreeChop.Tree tree = TreeChop.find(level, pos);
            if (!tree.hasLeaves()) {
                infoCache = null;
            } else {
                int done = 0;
                for (BlockPos p : tree.logs()) done += TreeChop.chopsAt(level, p);
                infoCache = new Info(tree.logs().size(), done, TreeChop.chopsNeeded(tree.logs().size()));
            }
        }
        return infoCache;
    }

    /** The chop progress message above the hotbar, unless the config (or Jade, which shows the same) says no. */
    public static void progress(int done, int needed) {
        QLConfig.ProgressMessage how = QLConfig.chopProgressMessage;
        boolean show = how == QLConfig.ProgressMessage.ALWAYS
                || (how == QLConfig.ProgressMessage.AUTO && !net.minecraftforge.fml.ModList.get().isLoaded("jade"));
        Minecraft mc = Minecraft.getInstance();
        if (show && mc.player != null) {
            mc.player.displayClientMessage(Component.translatable("qualitylite.chop.progress", done, needed), true);
        }
    }

    /** OFF -> ON -> SNEAK -> OFF. */
    static void cycle(Minecraft mc) {
        QLConfig.ChopMode next = switch (mode()) {
            case OFF -> QLConfig.ChopMode.ON;
            case ON -> QLConfig.ChopMode.SNEAK;
            case SNEAK -> QLConfig.ChopMode.OFF;
        };
        mode = next;
        if (mc.getConnection() != null && QLNet.CHANNEL.isRemotePresent(mc.getConnection().getConnection())) {
            QLNet.CHANNEL.sendToServer(new QLNet.ModeMessage(next));
        }
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.translatable("qualitylite.chop.mode." + next.name().toLowerCase()), true);
        }
    }

    /**
     * Called before the client breaks a block it has finished mining. When the server is going to chop the log instead of
     * breaking it, the client leaves the block alone, so it does not vanish and pop back a moment later.
     */
    public static boolean keepBlock(Minecraft mc, BlockPos pos) {
        if (mc.level == null || mc.player == null || mc.getConnection() == null || !QLConfig.chopEnabled) return false;
        if (!QLNet.CHANNEL.isRemotePresent(mc.getConnection().getConnection())) return false;
        BlockState state = mc.level.getBlockState(pos);
        if (!TreeChop.isLog(state) || !TreeChop.wouldChop(mc.player, mode())) return false;
        return TreeChop.find(mc.level, pos).hasLeaves();
    }

    private ClientChop() {}
}
