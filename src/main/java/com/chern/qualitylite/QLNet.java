package com.chern.qualitylite;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/**
 * The only packet of the mod: the tree felling mode of a player. Sent to the server when the player changes it
 * and back to the player when they join. Players or servers without the mod simply never see it.
 */
public final class QLNet {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(QualityLite.MOD_ID, "main"), () -> VERSION,
            NetworkRegistry.acceptMissingOr(VERSION), NetworkRegistry.acceptMissingOr(VERSION));

    public record ModeMessage(QLConfig.ChopMode mode) {
        static void encode(ModeMessage m, FriendlyByteBuf buf) {
            buf.writeByte(m.mode.ordinal());
        }

        static ModeMessage decode(FriendlyByteBuf buf) {
            QLConfig.ChopMode[] all = QLConfig.ChopMode.values();
            return new ModeMessage(all[Math.floorMod(buf.readByte(), all.length)]);
        }

        static void handle(ModeMessage m, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER) {
                    ServerPlayer sender = ctx.getSender();
                    if (sender != null) TreeChop.setMode(sender, m.mode);
                } else {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.chern.qualitylite.client.ClientChop.received(m.mode));
                }
            });
            ctx.setPacketHandled(true);
        }
    }

    /** The player pressed the sit or the lie key (see {@link Poses}). */
    public record PoseMessage(int action) {
        static void encode(PoseMessage m, FriendlyByteBuf buf) {
            buf.writeByte(m.action);
        }

        static PoseMessage decode(FriendlyByteBuf buf) {
            return new PoseMessage(buf.readByte());
        }

        static void handle(PoseMessage m, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer sender = ctx.getSender();
                if (sender != null) Poses.handle(sender, m.action);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** After a chop: how far the tree has got. The client decides whether to show it (config, Jade). */
    public record ProgressMessage(int done, int needed) {
        static void encode(ProgressMessage m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.done);
            buf.writeVarInt(m.needed);
        }

        static ProgressMessage decode(FriendlyByteBuf buf) {
            return new ProgressMessage(buf.readVarInt(), buf.readVarInt());
        }

        static void handle(ProgressMessage m, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.chern.qualitylite.client.ClientChop.progress(m.done, m.needed)));
            ctx.setPacketHandled(true);
        }
    }

    /** The player renamed a name tag with Shift + right click (hand 0 main, 1 off hand). */
    public record NameTagMessage(int hand, String name) {
        static void encode(NameTagMessage m, FriendlyByteBuf buf) {
            buf.writeByte(m.hand);
            buf.writeUtf(m.name, 50);
        }

        static NameTagMessage decode(FriendlyByteBuf buf) {
            return new NameTagMessage(buf.readByte(), buf.readUtf(50));
        }

        static void handle(NameTagMessage m, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer sender = ctx.getSender();
                if (sender != null) NameTags.handle(sender, m.hand, m.name);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** One enchantment of an offer of the enchanting table. */
    public record HintLine(String id, int level) {}

    /** All the enchantments of the three offers of the open enchanting table (only if the server config has show_all_enchantments on). */
    public record HintMessage(int container, java.util.List<java.util.List<HintLine>> offers) {
        static void encode(HintMessage m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.container);
            buf.writeVarInt(m.offers.size());
            for (java.util.List<HintLine> list : m.offers) {
                buf.writeVarInt(list.size());
                for (HintLine line : list) {
                    buf.writeUtf(line.id, 128);
                    buf.writeVarInt(line.level);
                }
            }
        }

        static HintMessage decode(FriendlyByteBuf buf) {
            int container = buf.readVarInt();
            int n = buf.readVarInt();
            java.util.List<java.util.List<HintLine>> offers = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                int count = buf.readVarInt();
                java.util.List<HintLine> list = new java.util.ArrayList<>();
                for (int k = 0; k < count; k++) list.add(new HintLine(buf.readUtf(128), buf.readVarInt()));
                offers.add(list);
            }
            return new HintMessage(container, offers);
        }

        static void handle(HintMessage m, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.chern.qualitylite.client.ClientMagic.received(m.container, m.offers)));
            ctx.setPacketHandled(true);
        }
    }

    /** Hanging on a ledge (see {@link Climb}): the server gets the state of the player and passes it on to those who see them. */
    public record ClimbMessage(int entity, byte state, float yaw) {
        static void encode(ClimbMessage m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.entity);
            buf.writeByte(m.state);
            buf.writeFloat(m.yaw);
        }

        static ClimbMessage decode(FriendlyByteBuf buf) {
            return new ClimbMessage(buf.readVarInt(), buf.readByte(), buf.readFloat());
        }

        static void handle(ClimbMessage m, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context ctx = supplier.get();
            ctx.enqueueWork(() -> {
                if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER) {
                    ServerPlayer sender = ctx.getSender();
                    if (sender != null && Climb.handle(sender, m.state)) {
                        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> sender), new ClimbMessage(sender.getId(), m.state, m.yaw));
                    }
                } else {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> com.chern.qualitylite.client.ClimbClient.received(m.entity, m.state, m.yaw));
                }
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Client side: whether the server has the mod's channel. */
    public static boolean serverHas() {
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        return connection != null && CHANNEL.isRemotePresent(connection.getConnection());
    }

    public static void init() {
        CHANNEL.registerMessage(0, ModeMessage.class, ModeMessage::encode, ModeMessage::decode, ModeMessage::handle);
        CHANNEL.registerMessage(1, PoseMessage.class, PoseMessage::encode, PoseMessage::decode, PoseMessage::handle);
        CHANNEL.registerMessage(2, ProgressMessage.class, ProgressMessage::encode, ProgressMessage::decode, ProgressMessage::handle);
        CHANNEL.registerMessage(3, NameTagMessage.class, NameTagMessage::encode, NameTagMessage::decode, NameTagMessage::handle);
        CHANNEL.registerMessage(5, ClimbMessage.class, ClimbMessage::encode, ClimbMessage::decode, ClimbMessage::handle);
        CHANNEL.registerMessage(4, HintMessage.class, HintMessage::encode, HintMessage::decode, HintMessage::handle);
    }

    public static void sendProgress(ServerPlayer player, int done, int needed) {
        if (CHANNEL.isRemotePresent(player.connection.connection)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ProgressMessage(done, needed));
        }
    }

    public static void sendHint(ServerPlayer player, int container, java.util.List<java.util.List<HintLine>> offers) {
        if (CHANNEL.isRemotePresent(player.connection.connection)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new HintMessage(container, offers));
        }
    }

    public static void sendMode(ServerPlayer player, QLConfig.ChopMode mode) {
        if (CHANNEL.isRemotePresent(player.connection.connection)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ModeMessage(mode));
        }
    }

    private QLNet() {}
}
