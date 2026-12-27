package com.chern.qualitylite.chop;

/** One bit per direction, in {@link net.minecraft.core.Direction#ordinal()} order (down, up, north, south, west, east). */
final class Sides {
    static final int D = 1, U = 2, N = 4, S = 8, W = 16, E = 32;

    private Sides() {}
}
