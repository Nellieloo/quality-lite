package com.chern.qualitylite;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.minecraft.network.protocol.PacketFlow;

/**
 * The packets of the mod: the tree felling mode, the sit/lie keys and the chop progress. The channel is optional, so players
 * or servers without the mod simply never see it.
 */
public final class QLNet {
    private static final String VERSION = "1";

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(QualityLite.MOD_ID, path);
    }

    /** The tree felling mode: sent to the server when the player changes it and back to the player when they join. */
    public record ModeMessage(QLConfig.ChopMode mode) implements CustomPacketPayload {
        public static final Type<ModeMessage> TYPE = new Type<>(id("mode"));
        public static final StreamCodec<FriendlyByteBuf, ModeMessage> CODEC = StreamCodec.of(
                (buf, m) -> buf.writeByte(m.mode.ordinal()),
                buf -> {
                    QLConfig.ChopMode[] all = QLConfig.ChopMode.values();
                    return new ModeMessage(all[Math.floorMod(buf.readByte(), all.length)]);
                });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The player pressed the sit or the lie key (see {@link Poses}). */
    public record PoseMessage(int action) implements CustomPacketPayload {
        public static final Type<PoseMessage> TYPE = new Type<>(id("pose"));
        public static final StreamCodec<FriendlyByteBuf, PoseMessage> CODEC = StreamCodec.of(
                (buf, m) -> buf.writeByte(m.action), buf -> new PoseMessage(buf.readByte()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** After a chop: how far the tree has got. The client decides whether to show it (config, Jade). */
    public record ProgressMessage(int done, int needed) implements CustomPacketPayload {
        public static final Type<ProgressMessage> TYPE = new Type<>(id("progress"));
        public static final StreamCodec<FriendlyByteBuf, ProgressMessage> CODEC = StreamCodec.of(
                (buf, m) -> {
                    buf.writeVarInt(m.done);
                    buf.writeVarInt(m.needed);
                },
                buf -> new ProgressMessage(buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The player renamed a name tag with Shift + right click (hand 0 main, 1 off hand). */
    public record NameTagMessage(int hand, String name) implements CustomPacketPayload {
        public static final Type<NameTagMessage> TYPE = new Type<>(id("name_tag"));
        public static final StreamCodec<FriendlyByteBuf, NameTagMessage> CODEC = StreamCodec.of(
                (buf, m) -> {
                    buf.writeByte(m.hand);
                    buf.writeUtf(m.name, 50);
                },
                buf -> new NameTagMessage(buf.readByte(), buf.readUtf(50)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** One enchantment of an offer of the enchanting table. */
    public record HintLine(String id, int level) {}

    /** All the enchantments of the three offers of the open enchanting table (only if the server config has show_all_enchantments on). */
    public record HintMessage(int container, java.util.List<java.util.List<HintLine>> offers) implements CustomPacketPayload {
        public static final Type<HintMessage> TYPE = new Type<>(id("enchant_hint"));
        public static final StreamCodec<FriendlyByteBuf, HintMessage> CODEC = StreamCodec.of(
                (buf, m) -> {
                    buf.writeVarInt(m.container);
                    buf.writeVarInt(m.offers.size());
                    for (java.util.List<HintLine> list : m.offers) {
                        buf.writeVarInt(list.size());
                        for (HintLine line : list) {
                            buf.writeUtf(line.id, 128);
                            buf.writeVarInt(line.level);
                        }
                    }
                },
                buf -> {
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
                });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Hanging on a ledge (see {@link Climb}): the server gets the state of the player and passes it on to those who see them. */
    public record ClimbMessage(int entity, byte state, float yaw) implements CustomPacketPayload {
        public static final Type<ClimbMessage> TYPE = new Type<>(id("climb"));
        public static final StreamCodec<FriendlyByteBuf, ClimbMessage> CODEC = StreamCodec.of(
                (buf, m) -> {
                    buf.writeVarInt(m.entity);
                    buf.writeByte(m.state);
                    buf.writeFloat(m.yaw);
                },
                buf -> new ClimbMessage(buf.readVarInt(), buf.readByte(), buf.readFloat()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static void onClimb(ClimbMessage m, IPayloadContext ctx) {
        if (ctx.flow() == PacketFlow.SERVERBOUND) {
            if (ctx.player() instanceof ServerPlayer sender && Climb.handle(sender, m.state)) {
                PacketDistributor.sendToPlayersTrackingEntity(sender, new ClimbMessage(sender.getId(), m.state, m.yaw));
            }
        } else if (FMLEnvironment.dist == Dist.CLIENT) {
            com.chern.qualitylite.client.ClimbClient.received(m.entity, m.state, m.yaw);
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION).optional();
        registrar.playBidirectional(ModeMessage.TYPE, ModeMessage.CODEC, QLNet::onMode);
        registrar.playBidirectional(ClimbMessage.TYPE, ClimbMessage.CODEC, QLNet::onClimb);
        registrar.playToServer(PoseMessage.TYPE, PoseMessage.CODEC, (m, ctx) -> {
            if (ctx.player() instanceof ServerPlayer sender) Poses.handle(sender, m.action);
        });
        registrar.playToServer(NameTagMessage.TYPE, NameTagMessage.CODEC, (m, ctx) -> {
            if (ctx.player() instanceof ServerPlayer sender) NameTags.handle(sender, m.hand, m.name);
        });
        registrar.playToClient(HintMessage.TYPE, HintMessage.CODEC, (m, ctx) -> {
            if (FMLEnvironment.dist == Dist.CLIENT) com.chern.qualitylite.client.ClientMagic.received(m.container, m.offers);
        });
        registrar.playToClient(ProgressMessage.TYPE, ProgressMessage.CODEC, (m, ctx) -> {
            if (FMLEnvironment.dist == Dist.CLIENT) com.chern.qualitylite.client.ClientChop.progress(m.done, m.needed);
        });
    }

    private static void onMode(ModeMessage m, IPayloadContext ctx) {
        if (ctx.flow() == PacketFlow.SERVERBOUND) {
            if (ctx.player() instanceof ServerPlayer sender) TreeChop.setMode(sender, m.mode);
        } else if (FMLEnvironment.dist == Dist.CLIENT) {
            com.chern.qualitylite.client.ClientChop.received(m.mode);
        }
    }

    public static void sendProgress(ServerPlayer player, int done, int needed) {
        if (player.connection.hasChannel(ProgressMessage.TYPE)) PacketDistributor.sendToPlayer(player, new ProgressMessage(done, needed));
    }

    public static void sendHint(ServerPlayer player, int container, java.util.List<java.util.List<HintLine>> offers) {
        if (player.connection.hasChannel(HintMessage.TYPE)) PacketDistributor.sendToPlayer(player, new HintMessage(container, offers));
    }

    public static void sendMode(ServerPlayer player, QLConfig.ChopMode mode) {
        if (player.connection.hasChannel(ModeMessage.TYPE)) PacketDistributor.sendToPlayer(player, new ModeMessage(mode));
    }

    /** Client side: whether the server has the mod's channel (a server without the mod ignores the keys). */
    public static boolean serverHas(CustomPacketPayload.Type<?> type) {
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        return connection != null && connection.hasChannel(type);
    }

    private QLNet() {}
}
