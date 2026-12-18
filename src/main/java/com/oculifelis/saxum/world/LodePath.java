package com.oculifelis.saxum.world;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The course of one ore lode: a wandering tube through the rock, picked from a grid of cells so every chunk works out
 * the same lodes for itself. Each chunk then fills only the part of a lode inside its own columns, so a lode can be
 * longer than the feature window and still join up without seams. Plain math with no game classes, so it is unit
 * tested.
 */
public final class LodePath {
    /** Grid and size settings of one lode type. Thickness is the full width of the ore core, in blocks. */
    public record Params(int spacing, float chance, int minLength, int maxLength, float minThickness, float maxThickness,
            int minY, int maxY) {
        public Params {
            if (spacing < 8) throw new IllegalArgumentException("spacing below 8");
            if (maxLength < minLength) maxLength = minLength;
            if (maxThickness < minThickness) maxThickness = minThickness;
            if (maxY < minY) maxY = minY;
        }

        /** How far from its cell a lode can reach. */
        int reach() {
            return maxLength + (int) Math.ceil(maxThickness) + 2;
        }
    }

    static final float STEP = 3.0F;

    private final float[] xs, ys, zs, rs;
    public final int minX, minY, minZ, maxX, maxY, maxZ;

    private LodePath(float[] xs, float[] ys, float[] zs, float[] rs) {
        this.xs = xs;
        this.ys = ys;
        this.zs = zs;
        this.rs = rs;
        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, z0 = Float.MAX_VALUE;
        float x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE, z1 = -Float.MAX_VALUE;
        float rmax = 0;
        for (int i = 0; i < xs.length; i++) {
            x0 = Math.min(x0, xs[i]);
            y0 = Math.min(y0, ys[i]);
            z0 = Math.min(z0, zs[i]);
            x1 = Math.max(x1, xs[i]);
            y1 = Math.max(y1, ys[i]);
            z1 = Math.max(z1, zs[i]);
            rmax = Math.max(rmax, rs[i]);
        }
        int pad = (int) Math.ceil(rmax) + 2;
        minX = (int) Math.floor(x0) - pad;
        minY = (int) Math.floor(y0) - pad;
        minZ = (int) Math.floor(z0) - pad;
        maxX = (int) Math.ceil(x1) + pad;
        maxY = (int) Math.ceil(y1) + pad;
        maxZ = (int) Math.ceil(z1) + pad;
    }

    public int points() {
        return xs.length;
    }

    /** Length of the centre line, in blocks. */
    public float length() {
        float l = 0;
        for (int i = 1; i < xs.length; i++) {
            float dx = xs[i] - xs[i - 1], dy = ys[i] - ys[i - 1], dz = zs[i] - zs[i - 1];
            l += (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        return l;
    }

    public float y(int i) {
        return ys[i];
    }

    public float radius(int i) {
        return rs[i];
    }

    /**
     * Distance from a point to the lode's surface: negative inside the ore core, 0 on its edge, positive outside.
     * The core radius is blended along each step so the tube swells and thins smoothly.
     */
    public float surfaceDistance(float px, float py, float pz) {
        float best = Float.MAX_VALUE;
        for (int i = 1; i < xs.length; i++) {
            float ax = xs[i - 1], ay = ys[i - 1], az = zs[i - 1];
            float bx = xs[i] - ax, by = ys[i] - ay, bz = zs[i] - az;
            float len2 = bx * bx + by * by + bz * bz;
            float t = len2 <= 0 ? 0 : ((px - ax) * bx + (py - ay) * by + (pz - az) * bz) / len2;
            t = Math.max(0, Math.min(1, t));
            float dx = px - (ax + bx * t), dy = py - (ay + by * t), dz = pz - (az + bz * t);
            float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) - (rs[i - 1] + (rs[i] - rs[i - 1]) * t);
            if (d < best) best = d;
        }
        return best;
    }

    public boolean overlaps(int x0, int y0, int z0, int x1, int y1, int z1) {
        return maxX >= x0 && minX <= x1 && maxY >= y0 && minY <= y1 && maxZ >= z0 && minZ <= z1;
    }

    /** The lode of one grid cell, or null when the cell has none. The same inputs always give the same lode. */
    public static LodePath forCell(long seed, int salt, Params p, int cellX, int cellZ) {
        SplittableRandom r = new SplittableRandom(mix(seed, salt, cellX, cellZ));
        if (r.nextFloat() >= p.chance()) return null;
        float x = cellX * (float) p.spacing() + r.nextFloat() * p.spacing();
        float z = cellZ * (float) p.spacing() + r.nextFloat() * p.spacing();
        float y = p.minY() + r.nextFloat() * (p.maxY() - p.minY());
        int length = p.minLength() + (p.maxLength() > p.minLength() ? r.nextInt(p.maxLength() - p.minLength() + 1) : 0);
        int n = Math.max(2, Math.round(length / STEP) + 1);
        float yaw = r.nextFloat() * (float) (Math.PI * 2);
        float pitch = (r.nextFloat() - 0.5F) * 0.5F;
        float phase = r.nextFloat() * (float) (Math.PI * 2);
        float swell = 0.5F + r.nextFloat() * 0.5F;
        float[] xs = new float[n], ys = new float[n], zs = new float[n], rs = new float[n];
        float half0 = p.minThickness() * 0.5F, half1 = p.maxThickness() * 0.5F;
        for (int i = 0; i < n; i++) {
            xs[i] = x;
            ys[i] = y;
            zs[i] = z;
            float wave = 0.5F + 0.5F * (float) Math.sin(phase + i * swell);
            float end = Math.min(1.0F, Math.min(i + 1.0F, n - i) / 3.0F);   // pinches out at both ends
            rs[i] = Math.max(0.5F, (half0 + (half1 - half0) * wave) * (0.45F + 0.55F * end));
            // Wander: the heading drifts a little each step, the dip turns back before leaving the y range.
            yaw += (r.nextFloat() - 0.5F) * 0.6F;
            pitch += (r.nextFloat() - 0.5F) * 0.2F;
            pitch = Math.max(-0.45F, Math.min(0.45F, pitch));
            float ny = y + (float) Math.sin(pitch) * STEP;
            if (ny < p.minY() || ny > p.maxY()) {
                pitch = -pitch;
                ny = y + (float) Math.sin(pitch) * STEP;
            }
            float flat = (float) Math.cos(pitch) * STEP;
            x += (float) Math.cos(yaw) * flat;
            z += (float) Math.sin(yaw) * flat;
            y = Math.max(p.minY(), Math.min(p.maxY(), ny));
        }
        return new LodePath(xs, ys, zs, rs);
    }

    /** Every lode that could reach into the given block box (x and z inclusive). */
    public static List<LodePath> near(long seed, int salt, Params p, int x0, int z0, int x1, int z1) {
        int reach = p.reach();
        int c0x = Math.floorDiv(x0 - reach, p.spacing()), c1x = Math.floorDiv(x1 + reach, p.spacing());
        int c0z = Math.floorDiv(z0 - reach, p.spacing()), c1z = Math.floorDiv(z1 + reach, p.spacing());
        List<LodePath> out = new ArrayList<>();
        for (int cx = c0x; cx <= c1x; cx++) {
            for (int cz = c0z; cz <= c1z; cz++) {
                LodePath l = forCell(seed, salt, p, cx, cz);
                if (l != null && l.overlaps(x0, Integer.MIN_VALUE, z0, x1, Integer.MAX_VALUE, z1)) out.add(l);
            }
        }
        return out;
    }

    static long mix(long seed, int salt, int cx, int cz) {
        long h = seed ^ 0x9E3779B97F4A7C15L * (salt + 1L);
        h ^= (long) cx * 0xC2B2AE3D27D4EB4FL;
        h ^= (long) cz * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    /** Same course as another lode (for tests: two chunks must agree). */
    public boolean sameAs(LodePath o) {
        return java.util.Arrays.equals(xs, o.xs) && java.util.Arrays.equals(ys, o.ys) && java.util.Arrays.equals(zs, o.zs)
                && java.util.Arrays.equals(rs, o.rs);
    }
}
