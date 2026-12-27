// Adapted from HT's TreeChop (https://github.com/hammertater/treechop), MIT License, Copyright (c) 2020 hammertater.
// See LICENSE_TreeChop_MIT.txt in the root of this jar.
package com.chern.qualitylite.chop;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static com.chern.qualitylite.chop.Sides.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Which sides of a chopped log are open (the log is chopped away from them) and, for each chop radius, the box of what is
 * left. Coordinates are in sixteenths of a block.
 */
public enum ChoppedLogShape {
    PILLAR_Y(N | S | E | W),
    CORNER_NWEU(N | E | W | U),
    CORNER_NWED(N | E | W | D),
    CORNER_NSWU(N | S | W | U),
    CORNER_NSWD(N | S | W | D),
    CORNER_NWUD(N | W | U | D),
    CORNER_SWEU(S | E | W | U),
    CORNER_SWED(S | E | W | D),
    PILLAR_Z(E | W | U | D),
    CORNER_SWUD(S | W | U | D),
    CORNER_NSEU(N | S | E | U),
    CORNER_NSED(N | S | E | D),
    CORNER_NEUD(N | E | U | D),
    PILLAR_X(N | S | U | D),
    CORNER_SEUD(S | E | U | D),
    END_N(N | E | W),
    END_W(N | S | W),
    CORNER_NWU(N | W | U),
    CORNER_NWD(N | W | D),
    END_S(S | E | W),
    CORNER_WEU(E | W | U),
    CORNER_WED(E | W | D),
    CORNER_SWU(S | W | U),
    CORNER_SWD(S | W | D),
    CORNER_WUD(W | U | D),
    END_E(N | S | E),
    CORNER_NEU(N | E | U),
    CORNER_NED(N | E | D),
    END_U(N | S | U),
    END_D(N | S | D),
    CORNER_NUD(N | U | D),
    CORNER_SEU(S | E | U),
    CORNER_SED(S | E | D),
    CORNER_EUD(E | U | D),
    CORNER_SUD(S | U | D),
    CORNER_NW(N | W),
    SLAB_YZ(E | W),
    CORNER_SW(S | W),
    CORNER_WU(W | U),
    CORNER_WD(W | D),
    CORNER_NE(N | E),
    SLAB_XY(N | S),
    CORNER_NU(N | U),
    CORNER_ND(N | D),
    CORNER_SE(S | E),
    CORNER_EU(E | U),
    CORNER_ED(E | D),
    CORNER_SU(S | U),
    CORNER_SD(S | D),
    SLAB_XZ(U | D),
    SIDE_W(W),
    SIDE_N(N),
    SIDE_E(E),
    SIDE_S(S),
    SIDE_U(U),
    SIDE_D(D);

    public static final int MAX_RADIUS = 8;
    private static final int MIN_RADIUS = 1;

    private final int openSides;
    private final Map<Integer, AABB> radiusBoxes = new HashMap<>();

    private static final ChoppedLogShape[] BY_OPEN_SIDES = new ChoppedLogShape[64];

    static {
        for (ChoppedLogShape shape : values()) BY_OPEN_SIDES[shape.openSides] = shape;
        BY_OPEN_SIDES[0] = PILLAR_Y;
        BY_OPEN_SIDES[63] = PILLAR_Y;
        BY_OPEN_SIDES[N | S | E | W | U] = PILLAR_Y;
        BY_OPEN_SIDES[N | S | E | W | D] = PILLAR_Y;
        BY_OPEN_SIDES[N | E | W | U | D] = PILLAR_Z;
        BY_OPEN_SIDES[N | S | W | U | D] = PILLAR_X;
        BY_OPEN_SIDES[S | E | W | U | D] = PILLAR_Z;
        BY_OPEN_SIDES[N | S | E | U | D] = PILLAR_X;
    }

    ChoppedLogShape(int openSides) {
        this.openSides = openSides;
        for (int radius = MIN_RADIUS; radius < MAX_RADIUS; radius++) radiusBoxes.put(radius, bakeBox(radius));
    }

    public static ChoppedLogShape forOpenSides(int openSides) {
        ChoppedLogShape shape = BY_OPEN_SIDES[openSides & 63];
        return shape != null ? shape : PILLAR_Y;
    }

    public static int bit(Direction side) {
        return 1 << side.ordinal();
    }

    public boolean isSideOpen(Direction side) {
        return ((openSides >> side.ordinal()) & 1) == 1;
    }

    private AABB bakeBox(int radius) {
        boolean down = isSideOpen(Direction.DOWN), up = isSideOpen(Direction.UP);
        boolean north = isSideOpen(Direction.NORTH), south = isSideOpen(Direction.SOUTH);
        boolean west = isSideOpen(Direction.WEST), east = isSideOpen(Direction.EAST);

        int chops = MAX_RADIUS - radius;
        float xCenter = 8 + (west ? chops : 0) - (east ? chops : 0);
        float yCenter = 8 + (down ? chops : 0) - (up ? chops : 0);
        float zCenter = 8 + (north ? chops : 0) - (south ? chops : 0);
        float xRadius = (west || east) ? radius : MAX_RADIUS;
        float yRadius = (down || up) ? radius : MAX_RADIUS;
        float zRadius = (north || south) ? radius : MAX_RADIUS;
        return new AABB(xCenter - xRadius, yCenter - yRadius, zCenter - zRadius,
                xCenter + xRadius, yCenter + yRadius, zCenter + zRadius);
    }

    public AABB getBoundingBox(int radius) {
        return radiusBoxes.getOrDefault(Math.max(MIN_RADIUS, Math.min(radius, MAX_RADIUS)), new AABB(0, 0, 0, 16, 16, 16));
    }

    /** A thin slab just inside one face of the block. */
    public static VoxelShape faceSlab(Direction side) {
        double x0 = 0, y0 = 0, z0 = 0, x1 = 1, y1 = 1, z1 = 1;
        switch (side) {
            case DOWN -> y1 = 0.01;
            case UP -> y0 = 0.99;
            case NORTH -> z1 = 0.01;
            case SOUTH -> z0 = 0.99;
            case WEST -> x1 = 0.01;
            case EAST -> x0 = 0.99;
        }
        return Shapes.create(new AABB(x0, y0, z0, x1, y1, z1));
    }
}
