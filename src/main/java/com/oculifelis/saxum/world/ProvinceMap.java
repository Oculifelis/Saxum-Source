package com.oculifelis.saxum.world;

/**
 * Splits the world into provinces: a jittered grid of cells, each with one province picked by weight from the world
 * seed. Positions are warped before the cell lookup so borders wander, and inside the border width the two nearest
 * cells are dithered block by block. Plain Java so it can be sampled anywhere, with or without chunks.
 */
public final class ProvinceMap {
    /** The province index for a cell and the fold direction of its rock bands, in radians. */
    public record Sample(int cellX, int cellZ, int province, double foldAngle, double borderDistance) {}

    private final long seed;
    private final int cellSize;
    private final int border;
    private final double warp;
    private final int[] weights;
    private final int totalWeight;

    public ProvinceMap(long seed, int cellSize, int border, double warp, int[] weights) {
        this.seed = seed;
        this.cellSize = Math.max(64, cellSize);
        this.border = Math.max(0, border);
        this.warp = Math.max(0, warp);
        this.weights = weights.clone();
        int t = 0;
        for (int w : this.weights) t += Math.max(0, w);
        this.totalWeight = t;
    }

    public int provinces() {
        return weights.length;
    }

    public int cellSize() {
        return cellSize;
    }

    public Sample sample(int x, int z) {
        double wx = x + warp * valueNoise(seed ^ 0x5DEECE66DL, x / 256.0, z / 256.0);
        double wz = z + warp * valueNoise(seed ^ 0x2545F4914F6CDD1DL, x / 256.0, z / 256.0);
        int cx = Math.floorDiv((int) Math.floor(wx), cellSize);
        int cz = Math.floorDiv((int) Math.floor(wz), cellSize);
        double best = Double.MAX_VALUE, second = Double.MAX_VALUE;
        int bx = cx, bz = cz, sx = cx, sz = cz;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int nx = cx + dx, nz = cz + dz;
                long h = hash(seed, nx, nz, 1);
                double px = (nx + 0.15 + 0.7 * unit(h)) * cellSize;
                double pz = (nz + 0.15 + 0.7 * unit(h >>> 21)) * cellSize;
                double d = Math.hypot(px - wx, pz - wz);
                if (d < best) {
                    second = best;
                    sx = bx;
                    sz = bz;
                    best = d;
                    bx = nx;
                    bz = nz;
                } else if (d < second) {
                    second = d;
                    sx = nx;
                    sz = nz;
                }
            }
        }
        double edge = (second - best) / 2.0;
        int px = bx, pz = bz;
        if (border > 0 && edge < border) {
            double swap = 0.5 * (1.0 - edge / border);
            if (unit(hash(seed, x, z, 7)) < swap) {
                px = sx;
                pz = sz;
            }
        }
        return new Sample(px, pz, provinceForCell(px, pz), foldAngle(px, pz), edge);
    }

    public int provinceForCell(int cx, int cz) {
        if (weights.length == 0) return -1;
        if (totalWeight <= 0) return 0;
        int roll = (int) Math.floorMod(hash(seed, cx, cz, 3), (long) totalWeight);
        for (int i = 0; i < weights.length; i++) {
            roll -= Math.max(0, weights[i]);
            if (roll < 0) return i;
        }
        return weights.length - 1;
    }

    public double foldAngle(int cx, int cz) {
        return unit(hash(seed, cx, cz, 5)) * Math.PI;
    }

    /** Smooth noise in -1..1 on a unit lattice. */
    public static double valueNoise(long seed, double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        double u = fx * fx * (3 - 2 * fx), v = fz * fz * (3 - 2 * fz);
        double a = lattice(seed, x0, z0), b = lattice(seed, x0 + 1, z0);
        double c = lattice(seed, x0, z0 + 1), d = lattice(seed, x0 + 1, z0 + 1);
        return (a + (b - a) * u) + ((c + (d - c) * u) - (a + (b - a) * u)) * v;
    }

    private static double lattice(long seed, int x, int z) {
        return unit(hash(seed, x, z, 11)) * 2.0 - 1.0;
    }

    public static long hash(long seed, int x, int z, int salt) {
        long h = seed * 0x9E3779B97F4A7C15L + x * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }

    /** 0..1 from the top bits of a hash. */
    public static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }
}
