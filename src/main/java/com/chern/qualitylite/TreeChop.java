package com.chern.qualitylite;

import com.chern.qualitylite.chop.ChoppedLogBlock;
import com.chern.qualitylite.chop.ChoppedLogEntity;
import com.chern.qualitylite.chop.QLBlocks;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Tree felling, modelled on HT's TreeChop: breaking a log chops it (it becomes a chopped log, a block that remembers the
 * log and gets thinner), and when the chops of the whole tree add up to what its size demands, every log falls and the
 * leaves decay.
 */
public final class TreeChop {
    private static final String MODE_KEY = "qualitylite_chop_mode";
    /** Ticks to wait before leaves of a felled tree are made to decay: vanilla has to recompute their distance first. */
    private static final int DECAY_DELAY = 24;
    private static final int MAX_EFFECTS = 6;

    public record Tree(List<BlockPos> logs, boolean hasLeaves) {}

    private static final class Pending {
        final ResourceKey<Level> dimension;
        final List<BlockPos> leaves;
        final BlockPos origin;
        int ticks = DECAY_DELAY;

        Pending(ResourceKey<Level> dimension, List<BlockPos> leaves, BlockPos origin) {
            this.dimension = dimension;
            this.leaves = leaves;
            this.origin = origin;
        }
    }

    private static final List<Pending> PENDING = new ArrayList<>();

    // ---- player mode -------------------------------------------------------------------------------

    public static QLConfig.ChopMode modeOf(Player player) {
        CompoundTag data = player.getPersistentData();
        if (data.contains(MODE_KEY, 1)) {
            QLConfig.ChopMode[] all = QLConfig.ChopMode.values();
            return all[Math.floorMod(data.getByte(MODE_KEY), all.length)];
        }
        return QLConfig.chopDefaultMode;
    }

    public static void setMode(Player player, QLConfig.ChopMode mode) {
        player.getPersistentData().putByte(MODE_KEY, (byte) mode.ordinal());
    }

    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(MODE_KEY, 1)) event.getEntity().getPersistentData().putByte(MODE_KEY, old.getByte(MODE_KEY));
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) QLNet.sendMode(player, modeOf(player));
    }

    // ---- what counts as what -----------------------------------------------------------------------

    /** A trunk block: one of the configured logs, or a log that is already chopped. */
    public static boolean isLog(BlockState state) {
        if (state.getBlock() instanceof ChoppedLogBlock) return true;
        for (QLConfig.BlockRule rule : QLConfig.chopLogExceptions) if (rule.matches(state)) return false;
        for (QLConfig.BlockRule rule : QLConfig.chopLogs) if (rule.matches(state)) return true;
        return false;
    }

    /** Leaves, whoever placed them. */
    public static boolean isLeavesBlock(BlockState state) {
        for (QLConfig.BlockRule rule : QLConfig.chopLeaves) if (rule.matches(state)) return true;
        return false;
    }

    /** Leaves that count for the tree: the ones placed by a player (persistent) are ignored. */
    private static boolean isLeaves(BlockState state) {
        if (state.hasProperty(LeavesBlock.PERSISTENT) && state.getValue(LeavesBlock.PERSISTENT)) return false;
        return isLeavesBlock(state);
    }

    public static int chopsAt(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ChoppedLogEntity entity ? entity.getChops() : 0;
    }

    /** The log a block is, whether or not it is chopped. */
    private static BlockState originalOf(BlockGetter level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof ChoppedLogEntity entity ? entity.getOriginalState() : state;
    }

    /** Whether breaking a log with this player's settings chops instead of breaking. Works on both sides. */
    public static boolean wouldChop(Player player, QLConfig.ChopMode mode) {
        if (!QLConfig.chopEnabled) return false;
        if (mode == QLConfig.ChopMode.OFF) return false;
        if (mode == QLConfig.ChopMode.SNEAK && !player.isShiftKeyDown()) return false;
        if (player.getAbilities().instabuild && !QLConfig.chopCreative) return false;
        return !QLConfig.chopNeedAxe || player.getMainHandItem().getItem() instanceof AxeItem;
    }

    // ---- tree detection ----------------------------------------------------------------------------

    public static Tree find(LevelReader level, BlockPos start) {
        List<BlockPos> logs = new ArrayList<>();
        LongOpenHashSet seen = new LongOpenHashSet();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        start = start.immutable();
        final int minY = start.getY();          // logs below the one that was hit are not part of what falls
        queue.add(start);
        seen.add(start.asLong());
        while (!queue.isEmpty() && logs.size() < QLConfig.chopMaxLogs) {
            BlockPos p = queue.poll();
            logs.add(p);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos n = p.offset(dx, dy, dz);
                        if (n.getY() < minY || !level.hasChunkAt(n) || !seen.add(n.asLong())) continue;
                        if (isLog(level.getBlockState(n))) queue.add(n);
                    }
                }
            }
        }
        boolean leaves = !QLConfig.chopNeedLeaves;
        for (int i = 0; i < logs.size() && !leaves; i++) {
            BlockPos p = logs.get(i);
            for (int dx = -1; dx <= 1 && !leaves; dx++) {
                for (int dy = -1; dy <= 1 && !leaves; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos n = p.offset(dx, dy, dz);
                        if (level.hasChunkAt(n) && isLeaves(level.getBlockState(n))) {
                            leaves = true;
                            break;
                        }
                    }
                }
            }
        }
        return new Tree(logs, leaves);
    }

    /** Leaf blocks within reach of the logs, found by walking outwards through leaves. */
    private static List<BlockPos> findLeaves(LevelReader level, List<BlockPos> logs) {
        List<BlockPos> leaves = new ArrayList<>();
        LongOpenHashSet seen = new LongOpenHashSet();
        for (BlockPos p : logs) seen.add(p.asLong());
        List<BlockPos> frontier = logs;
        for (int depth = 0; depth < QLConfig.chopLeafDistance && !frontier.isEmpty(); depth++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos p : frontier) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            BlockPos n = p.offset(dx, dy, dz);
                            if (!level.hasChunkAt(n) || !seen.add(n.asLong())) continue;
                            if (!isLeaves(level.getBlockState(n))) continue;
                            leaves.add(n);
                            next.add(n);
                            if (leaves.size() >= QLConfig.chopMaxLeaves) return leaves;
                        }
                    }
                }
            }
            frontier = next;
        }
        return leaves;
    }

    public static int chopsNeeded(int logs) {
        double chops = QLConfig.chopAlgorithm == QLConfig.ChopAlgorithm.LINEAR
                ? QLConfig.chopLinearBase + QLConfig.chopLinearPer * logs
                : QLConfig.chopA * Math.log(1 + logs / QLConfig.chopA);
        return Math.max(1, Math.min(logs, (int) Math.round(chops)));
    }

    // ---- breaking ----------------------------------------------------------------------------------

    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!QLConfig.chopEnabled) return;
        if (!(event.getPlayer() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockState state = event.getState();
        if (!isLog(state)) return;
        BlockPos pos = event.getPos().immutable();
        boolean chopped = state.getBlock() instanceof ChoppedLogBlock;
        if (!chopped && level.getBlockEntity(pos) != null) return;      // a log that is something else as well
        if (!wouldChop(player, modeOf(player))) return;
        Tree tree = find(level, pos);
        if (!tree.hasLeaves()) return;

        int done = 1;
        for (BlockPos p : tree.logs()) done += chopsAt(level, p);
        int needed = chopsNeeded(tree.logs().size());
        if (done >= needed) {
            fell(level, player, tree, pos);
            return;                                  // the log that was hit breaks the normal way
        }
        BlockPos target = chopTarget(level, tree, pos);
        if (target == null) {
            fell(level, player, tree, pos);
            return;
        }
        applyChop(level, target);
        event.setCanceled(true);
        level.levelEvent(2001, pos, Block.getId(originalOf(level, pos, state)));
        if (!player.getAbilities().instabuild) {
            ItemStack tool = player.getMainHandItem();
            if (!tool.isEmpty()) {
                net.minecraft.world.item.Item toolItem = tool.getItem();
                tool.mineBlock(level, originalOf(level, pos, state), pos, player);
                if (tool.isEmpty()) player.onEquippedItemBroken(toolItem, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            }
            player.causeFoodExhaustion(0.005F);
        }
        QLNet.sendProgress(player, done, needed);
    }

    /** The log that takes the chop: the one that was hit, or the nearest one that still has something to give. */
    private static BlockPos chopTarget(ServerLevel level, Tree tree, BlockPos hit) {
        if (chopsAt(level, hit) < ChoppedLogBlock.MAX_CHOPS) return hit;
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos p : tree.logs()) {
            if (chopsAt(level, p) >= ChoppedLogBlock.MAX_CHOPS) continue;
            double d = hit.distSqr(p);
            if (d < bestDistance) {
                bestDistance = d;
                best = p;
            }
        }
        return best;
    }

    private static void applyChop(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChoppedLogBlock) {
            if (level.getBlockEntity(pos) instanceof ChoppedLogEntity entity) entity.addChop();
            return;
        }
        var shape = ChoppedLogBlock.placementShape(level, pos);
        BlockState chopped = QLBlocks.CHOPPED_LOG.get().defaultBlockState()
                .setValue(ChoppedLogBlock.WATERLOGGED, ChoppedLogBlock.shouldWaterlog(level, pos));
        if (level.setBlockAndUpdate(pos, chopped) && level.getBlockEntity(pos) instanceof ChoppedLogEntity entity) {
            entity.init(state, shape, 1);
        }
    }

    private static void fell(ServerLevel level, ServerPlayer player, Tree tree, BlockPos origin) {
        ItemStack tool = player.getMainHandItem();
        boolean drops = !player.getAbilities().instabuild;
        List<BlockPos> leaves = QLConfig.chopBreakLeaves ? findLeaves(level, tree.logs()) : List.of();
        int effects = 0;
        for (BlockPos p : tree.logs()) {
            if (p.equals(origin)) continue;
            BlockState state = level.getBlockState(p);
            if (!isLog(state)) continue;
            if (drops) drop(level, origin, p, state, level.getBlockEntity(p), player, tool);
            if (effects++ < MAX_EFFECTS) level.levelEvent(2001, p, Block.getId(originalOf(level, p, state)));
            level.setBlock(p, state.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
        }
        List<BlockPos> decaying = new ArrayList<>();
        for (BlockPos p : leaves) {
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof LeavesBlock) {
                decaying.add(p);                                   // vanilla decay, later: leaves held by other trees stay
            } else if (isLeaves(state)) {
                if (drops) drop(level, origin, p, state, level.getBlockEntity(p), player, tool);
                level.setBlock(p, state.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
            }
        }
        if (!decaying.isEmpty()) PENDING.add(new Pending(level.dimension(), decaying, origin));
    }

    /** Drops what the block at {@code from} drops: into the block that was chopped last, or where it stood. */
    private static void drop(ServerLevel level, BlockPos hit, BlockPos from, BlockState state, BlockEntity be, Entity player, ItemStack tool) {
        if (!QLConfig.chopDropAtHit) {
            Block.dropResources(state, level, from, be, player, tool);
            return;
        }
        for (ItemStack stack : Block.getDrops(state, level, from, be, player, tool)) dropAt(level, hit, stack);
    }

    /** An item that appears in the middle of the block and just falls, it does not fly about. */
    private static void dropAt(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, stack, 0.0, 0.0, 0.0);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending pending = it.next();
            if (--pending.ticks > 0) continue;
            it.remove();
            ServerLevel level = event.getServer().getLevel(pending.dimension);
            if (level == null) continue;
            for (BlockPos p : pending.leaves) {
                if (!level.hasChunkAt(p)) continue;
                BlockState state = level.getBlockState(p);
                if (state.getBlock() instanceof LeavesBlock && state.isRandomlyTicking()) {
                    if (QLConfig.chopDropAtHit) {
                        // the same as the vanilla decay, but what it drops lands in the block that was chopped last
                        for (ItemStack stack : Block.getDrops(state, level, p, level.getBlockEntity(p))) dropAt(level, pending.origin, stack);
                        level.removeBlock(p, false);
                    } else {
                        state.randomTick(level, p, level.random);
                    }
                }
            }
        }
    }

    private TreeChop() {}
}
