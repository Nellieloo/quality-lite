package com.chern.qualitylite;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * NetherPortalFix: which portal leads where. When a player goes through a portal, the portal they come out of is noted as the
 * partner of the one they went in, both ways. Going back through the same portal brings them out of the portal they came from,
 * not of whichever one is nearest. A portal is known by its lowest corner.
 */
public final class PortalLinks extends SavedData {
    private static final String NAME = "qualitylite_portal_links";

    private final Map<String, String> links = new HashMap<>();

    public static PortalLinks get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(PortalLinks::new, PortalLinks::load), NAME);
    }

    private static PortalLinks load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        PortalLinks data = new PortalLinks();
        CompoundTag map = tag.getCompound("links");
        for (String key : map.getAllKeys()) data.links.put(key, map.getString(key));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag map = new CompoundTag();
        links.forEach(map::putString);
        tag.put("links", map);
        return tag;
    }

    public static String key(ResourceKey<Level> dimension, BlockPos portal) {
        return dimension.location() + "|" + portal.asLong();
    }

    /** The lowest corner of the portal that has the portal block at {@code pos}, or null when there is none. */
    public static BlockPos corner(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.NETHER_PORTAL)) return null;
        Direction back = state.getValue(NetherPortalBlock.AXIS) == Direction.Axis.X ? Direction.WEST : Direction.NORTH;
        BlockPos p = pos;
        while (level.getBlockState(p.relative(back)).is(Blocks.NETHER_PORTAL)) p = p.relative(back);
        while (level.getBlockState(p.below()).is(Blocks.NETHER_PORTAL)) p = p.below();
        return p;
    }

    /** Where the portal {@code from} led to in {@code destination}, or null. */
    public BlockPos partner(String from, ResourceKey<Level> destination) {
        String to = links.get(from);
        if (to == null) return null;
        int bar = to.lastIndexOf('|');
        if (bar < 0 || !to.substring(0, bar).equals(destination.location().toString())) return null;
        try {
            return BlockPos.of(Long.parseLong(to.substring(bar + 1)));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public void link(String a, String b) {
        links.put(a, b);
        links.put(b, a);
        setDirty();
    }
}
