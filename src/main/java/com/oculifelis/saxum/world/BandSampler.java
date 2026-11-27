package com.oculifelis.saxum.world;

import java.util.List;

/**
 * Picks the rock for a block from a province's bands. Each band is a depth range that waves gently and folds along
 * the province's fold direction; the first band holding the block wins. Plain Java.
 */
public final class BandSampler {
    /** {@code rock} is an index into the caller's rock list. */
    public record Band(int rock, int minY, int maxY, double wave, double foldAmplitude, double foldWavelength) {}

    private BandSampler() {}

    /** Vertical shift of a band at this column. */
    public static double offset(Band band, long seed, int x, int z, double foldAngle) {
        double off = 0;
        if (band.wave() > 0) {
            off += band.wave() * ProvinceMap.valueNoise(seed ^ 0x6A09E667F3BCC909L, x / 96.0, z / 96.0);
        }
        if (band.foldAmplitude() > 0 && band.foldWavelength() > 0) {
            double along = x * Math.cos(foldAngle) + z * Math.sin(foldAngle);
            off += band.foldAmplitude() * Math.sin(2 * Math.PI * along / band.foldWavelength());
        }
        return off;
    }

    /** The rock index at this block, or -1 when no band covers it. */
    public static int rockAt(List<Band> bands, long seed, int x, int y, int z, double foldAngle) {
        for (Band b : bands) {
            double yy = y - offset(b, seed, x, z, foldAngle);
            if (yy >= b.minY() && yy <= b.maxY()) return b.rock();
        }
        return -1;
    }

    /** Fills {@code out[y - minY]} with the rock index for each height of a column; -1 where no band covers it. */
    public static void column(List<Band> bands, long seed, int x, int z, double foldAngle, int minY, int[] out) {
        double[] offs = new double[bands.size()];
        for (int i = 0; i < offs.length; i++) offs[i] = offset(bands.get(i), seed, x, z, foldAngle);
        for (int k = 0; k < out.length; k++) {
            int y = minY + k;
            int r = -1;
            for (int i = 0; i < offs.length; i++) {
                Band b = bands.get(i);
                double yy = y - offs[i];
                if (yy >= b.minY() && yy <= b.maxY()) {
                    r = b.rock();
                    break;
                }
            }
            out[k] = r;
        }
    }
}
