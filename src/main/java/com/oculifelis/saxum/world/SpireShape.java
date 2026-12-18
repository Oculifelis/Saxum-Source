package com.oculifelis.saxum.world;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape of a Sablite spire, free of the game so it can be checked on its own: the centre line and radius of
 * every layer, a lean kept inside the reach a feature may write to, the size picked by weight, and the face-joined
 * steps that keep a vein one unbroken thread.
 */
public final class SpireShape {
    /** Layers below the floor that the foot sinks into. */
    public static final int FOOT = 2;

    /** Centre offset and radius of each layer from dy = -FOOT up to height - 1; index i is dy + FOOT. */
    public record Path(int height, float[] ox, float[] oz, float[] rad) {
        public int layers() {
            return rad.length;
        }

        /** Farthest any block of the spire can lie from its foot, counting the 12% edge wobble and a block spare. */
        public float reach() {
            float max = 0.0F;
            for (int i = 0; i < rad.length; i++) {
                max = Math.max(max, (float) Math.sqrt(ox[i] * ox[i] + oz[i] * oz[i]) + rad[i] * 1.12F + 1.0F);
            }
            return max;
        }
    }

    private SpireShape() {}

    /** Wavering of the centre line, larger on thicker spires. */
    public static float waver(int radius) {
        return 0.6F + radius * 0.35F;
    }

    /** Radius of the layer dy: a swollen foot, then a taper toward the tip. */
    public static float radius(int radius, int dy, int height, float taper) {
        float t = dy <= 0 ? 0.0F : (float) dy / height;
        return (radius + 0.45F) * (1.0F - t * taper) + (dy <= 1 ? 0.6F : 0.0F) + 0.25F;
    }

    /**
     * The largest lean per layer that keeps the whole spire within maxReach of its foot, at most wanted. The lean
     * grows with height, so tall spires lean less.
     */
    public static float clampLean(int height, int radius, float taper, float wanted, float maxReach) {
        float waver = waver(radius);
        float worst = 0.0F;
        for (int dy = 1; dy < height; dy++) {
            float t = (float) dy / height;
            // The waver swings x and z on their own, so together it can reach the square root of two times it.
            float room = maxReach - 1.0F - radius(radius, dy, height, taper) * 1.12F - waver * t * 1.415F;
            if (room <= 0.0F) return 0.0F;
            float allowed = room / dy;
            worst = dy == 1 ? allowed : Math.min(worst, allowed);
        }
        return Math.max(0.0F, Math.min(wanted, height <= 1 ? wanted : worst));
    }

    /** Builds the layers of a spire from its lean direction and size, and the two wobble phases. */
    public static Path path(int height, int radius, float taper, float leanA, float lean, float p1, float p2) {
        int n = height + FOOT;
        float[] ox = new float[n], oz = new float[n], rad = new float[n];
        float waver = waver(radius);
        for (int dy = -FOOT; dy < height; dy++) {
            int i = dy + FOOT;
            float t = dy <= 0 ? 0.0F : (float) dy / height;
            int up = Math.max(0, dy);
            ox[i] = (float) (Math.cos(leanA) * lean * up + Math.sin(dy * 0.35F + p1) * waver * t);
            oz[i] = (float) (Math.sin(leanA) * lean * up + Math.cos(dy * 0.29F + p2) * waver * t);
            rad[i] = radius(radius, dy, height, taper);
        }
        return new Path(height, ox, oz, rad);
    }

    /** Index into weights picked by roll, which runs from 0 to the weight total less one. -1 with no weight. */
    public static int pick(int[] weights, int roll) {
        int total = 0;
        for (int w : weights) total += Math.max(0, w);
        if (total <= 0) return -1;
        int r = Math.floorMod(roll, total);
        for (int i = 0; i < weights.length; i++) {
            r -= Math.max(0, weights[i]);
            if (r < 0) return i;
        }
        return weights.length - 1;
    }

    /** Total of the weights, for the roll handed to {@link #pick}. */
    public static int total(int[] weights) {
        int total = 0;
        for (int w : weights) total += Math.max(0, w);
        return total;
    }

    /**
     * Cells that join (x0, z0) to (x1, z1) on one layer by faces only, without the start and with the end. Each
     * step moves one block along x or z, so a vein drawn through them never touches only at a corner.
     */
    public static List<int[]> join(int x0, int z0, int x1, int z1) {
        List<int[]> out = new ArrayList<>();
        int x = x0, z = z0;
        int dx = Math.abs(x1 - x0), dz = Math.abs(z1 - z0);
        int sx = Integer.signum(x1 - x0), sz = Integer.signum(z1 - z0);
        int err = dx - dz;
        while (x != x1 || z != z1) {
            // Step along the axis that keeps the cells closest to the straight line between the ends.
            if (z == z1 || (x != x1 && err > 0) || (x != x1 && err == 0 && dx >= dz)) {
                x += sx;
                err -= 2 * dz;
            } else {
                z += sz;
                err += 2 * dx;
            }
            out.add(new int[] {x, z});
        }
        return out;
    }

    /**
     * Angle of a vein at layer dy: a steady helix with a slow sway, so threads wind smoothly round the spire
     * instead of jittering from block to block.
     */
    public static float veinAngle(float start, float turn, float sway, float phase, int dy) {
        return start + turn * dy + sway * (float) Math.sin(dy * 0.23F + phase);
    }
}
