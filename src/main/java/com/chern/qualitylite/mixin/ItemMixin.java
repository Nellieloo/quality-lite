package com.chern.qualitylite.mixin;

import com.chern.qualitylite.QLItemCache;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Holds the cached resolved stack size of an item (see ItemStackMixin). */
@Mixin(Item.class)
public abstract class ItemMixin implements QLItemCache {
    /** (epoch << 32) | size, written in one go so another thread never sees a half-updated pair. */
    @Unique
    private long ql$cache;

    @Override
    public long ql$getCache() {
        return ql$cache;
    }

    @Override
    public void ql$setCache(long value) {
        ql$cache = value;
    }
}
