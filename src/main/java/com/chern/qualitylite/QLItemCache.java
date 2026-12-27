package com.chern.qualitylite;

/** Per-Item cache slot, implemented on Item by ItemMixin: (epoch << 32) | resolved stack size. */
public interface QLItemCache {
    long ql$getCache();

    void ql$setCache(long value);
}
