// Adapted from HT's TreeChop (https://github.com/hammertater/treechop), MIT License, Copyright (c) 2020 hammertater.
// See LICENSE_TreeChop_MIT.txt in the root of this jar.
package com.chern.qualitylite.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import org.joml.Vector3d;

import java.util.Arrays;

/** Cuts the quads of a baked model down to a box, and moves them. Coordinates are in sixteenths of a block. */
final class ModelUtil {
    /** Keeps the part of the quad that lies inside the box, and fits the texture to it. */
    static BakedQuad trimQuad(BakedQuad quad, Vector3d corner1, Vector3d corner2) {
        Vector3d mins = new Vector3d(Math.min(corner1.x, corner2.x), Math.min(corner1.y, corner2.y), Math.min(corner1.z, corner2.z));
        Vector3d maxes = new Vector3d(Math.max(corner1.x, corner2.x), Math.max(corner1.y, corner2.y), Math.max(corner1.z, corner2.z));
        return new BakedQuad(trimVertices(quad.getVertices(), mins, maxes), quad.getTintIndex(), quad.getDirection(),
                quad.getSprite(), quad.isShade());
    }

    private static int[] trimVertices(int[] data, Vector3d mins, Vector3d maxes) {
        int size = data.length / 4;
        Vertex v1 = vertex(data, 0, size), v2 = vertex(data, 1, size), v3 = vertex(data, 2, size), v4 = vertex(data, 3, size);
        int[] out = Arrays.copyOf(data, data.length);
        setVertex(out, 0, size, lerp(clamp(v1.pos(), mins, maxes), v1, v2, v3));
        setVertex(out, 1, size, lerp(clamp(v2.pos(), mins, maxes), v1, v2, v3));
        setVertex(out, 2, size, lerp(clamp(v3.pos(), mins, maxes), v1, v2, v3));
        setVertex(out, 3, size, lerp(clamp(v4.pos(), mins, maxes), v1, v2, v3));
        return out;
    }

    static BakedQuad translateQuad(BakedQuad quad, Vector3d by) {
        int[] data = Arrays.copyOf(quad.getVertices(), quad.getVertices().length);
        int size = data.length / 4;
        for (int i = 0; i < 4; i++) {
            Vertex v = vertex(data, i, size);
            setVertex(data, i, size, new Vertex(v.x + by.x, v.y + by.y, v.z + by.z, v.u, v.v));
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
    }

    private static Vector3d clamp(Vector3d v, Vector3d mins, Vector3d maxes) {
        return new Vector3d(Math.max(mins.x, Math.min(maxes.x, v.x)), Math.max(mins.y, Math.min(maxes.y, v.y)),
                Math.max(mins.z, Math.min(maxes.z, v.z)));
    }

    /** A vertex at {@code pos}, with the texture coordinates the plane of the triangle (v1, v2, v3) has there. */
    private static Vertex lerp(Vector3d pos, Vertex v1, Vertex v2, Vertex v3) {
        Vector3d w = weights(pos, v1.pos(), v2.pos(), v3.pos());
        return new Vertex(pos.x, pos.y, pos.z,
                w.x * v1.u + w.y * v2.u + w.z * v3.u,
                w.x * v1.v + w.y * v2.v + w.z * v3.v);
    }

    /** Barycentric weights of pos (projected onto the plane of the triangle). */
    private static Vector3d weights(Vector3d pos, Vector3d v1, Vector3d v2, Vector3d v3) {
        Vector3d side1 = new Vector3d(v2).sub(v1);
        Vector3d side2 = new Vector3d(v3).sub(v1);
        Vector3d normal = side2.cross(side1, new Vector3d()).normalize();

        double offset = new Vector3d(pos).sub(v1).dot(normal);
        Vector3d p = new Vector3d(pos).sub(new Vector3d(normal).mul(offset));

        Vector3d f1 = new Vector3d(v1).sub(p);
        Vector3d f2 = new Vector3d(v2).sub(p);
        Vector3d f3 = new Vector3d(v3).sub(p);

        Vector3d va = side1.cross(side2, new Vector3d());
        Vector3d va1 = f2.cross(f3, new Vector3d());
        Vector3d va2 = f3.cross(f1, new Vector3d());
        Vector3d va3 = f1.cross(f2, new Vector3d());

        double a = va.length();
        return new Vector3d(va1.length() / a * Math.signum(va.dot(va1)),
                va2.length() / a * Math.signum(va.dot(va2)),
                va3.length() / a * Math.signum(va.dot(va3)));
    }

    private static Vertex vertex(int[] data, int index, int size) {
        int i = index * size;
        return new Vertex(Float.intBitsToFloat(data[i]) * 16, Float.intBitsToFloat(data[i + 1]) * 16,
                Float.intBitsToFloat(data[i + 2]) * 16, Float.intBitsToFloat(data[i + 4]), Float.intBitsToFloat(data[i + 5]));
    }

    private static void setVertex(int[] data, int index, int size, Vertex v) {
        int i = index * size;
        data[i] = Float.floatToIntBits((float) (v.x / 16));
        data[i + 1] = Float.floatToIntBits((float) (v.y / 16));
        data[i + 2] = Float.floatToIntBits((float) (v.z / 16));
        data[i + 4] = Float.floatToIntBits((float) v.u);
        data[i + 5] = Float.floatToIntBits((float) v.v);
    }

    private record Vertex(double x, double y, double z, double u, double v) {
        Vector3d pos() {
            return new Vector3d(x, y, z);
        }
    }

    private ModelUtil() {}
}
