package com.oculifelis.saxum.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class SpireShapeTest {
    private static final float[] TAPERS = {0.6F, 0.85F, 0.88F, 0.9F, 0.95F};

    @Test
    void clampedLeanKeepsSpireInsideReach() {
        for (int radius = 1; radius <= 4; radius++) {
            for (int height = 4; height <= 48; height++) {
                for (float taper : TAPERS) {
                    float lean = SpireShape.clampLean(height, radius, taper, 0.18F, 13);
                    for (int a = 0; a < 16; a++) {
                        float leanA = a * (float) Math.PI / 8;
                        for (int p = 0; p < 8; p++) {
                            SpireShape.Path path = SpireShape.path(height, radius, taper, leanA, lean, p * 0.8F, p * 1.3F);
                            assertTrue(path.reach() <= 13.0F + 1e-3F,
                                    "radius " + radius + " height " + height + " taper " + taper + " reach " + path.reach());
                        }
                    }
                }
            }
        }
    }

    @Test
    void clampNeverRaisesTheLean() {
        assertEquals(0.05F, SpireShape.clampLean(6, 1, 0.85F, 0.05F, 13), 1e-6F);
        float clamped = SpireShape.clampLean(44, 4, 0.6F, 0.5F, 13);
        assertTrue(clamped < 0.5F);
        assertTrue(clamped >= 0.0F);
    }

    @Test
    void pathHasOneLayerPerBlockWithFoot() {
        SpireShape.Path path = SpireShape.path(20, 2, 0.85F, 1.0F, 0.1F, 0.3F, 0.7F);
        assertEquals(20 + SpireShape.FOOT, path.layers());
        assertEquals(20, path.height());
    }

    @Test
    void radiusTapersUpward() {
        for (float taper : TAPERS) {
            float last = Float.MAX_VALUE;
            for (int dy = 2; dy < 30; dy++) {
                float r = SpireShape.radius(3, dy, 30, taper);
                assertTrue(r <= last, "taper " + taper + " dy " + dy);
                assertTrue(r > 0.0F);
                last = r;
            }
        }
        assertTrue(SpireShape.radius(2, 0, 12, 0.85F) > SpireShape.radius(2, 2, 12, 0.85F), "foot is swollen");
    }

    @Test
    void joinStepsByFacesAndEndsOnTarget() {
        Random r = new Random(7);
        for (int k = 0; k < 2000; k++) {
            int x0 = r.nextInt(21) - 10, z0 = r.nextInt(21) - 10, x1 = r.nextInt(21) - 10, z1 = r.nextInt(21) - 10;
            List<int[]> cells = SpireShape.join(x0, z0, x1, z1);
            assertEquals(Math.abs(x1 - x0) + Math.abs(z1 - z0), cells.size());
            int px = x0, pz = z0;
            for (int[] c : cells) {
                assertEquals(1, Math.abs(c[0] - px) + Math.abs(c[1] - pz), "face step");
                px = c[0];
                pz = c[1];
            }
            assertEquals(x1, px);
            assertEquals(z1, pz);
        }
    }

    @Test
    void joinStaysNearTheLine() {
        for (int[] c : SpireShape.join(0, 0, 6, 3)) {
            // Distance from the cell to the line x = 2z stays under one block.
            assertTrue(Math.abs(c[0] - 2 * c[1]) / Math.sqrt(5) < 1.0, c[0] + "," + c[1]);
        }
    }

    @Test
    void pickFollowsWeights() {
        int[] w = {3, 0, 2};
        assertEquals(5, SpireShape.total(w));
        int[] want = {0, 0, 0, 2, 2};
        for (int roll = 0; roll < 5; roll++) assertEquals(want[roll], SpireShape.pick(w, roll));
        assertEquals(-1, SpireShape.pick(new int[] {0, 0}, 0));
        assertEquals(-1, SpireShape.pick(new int[0], 0));
    }

    @Test
    void veinAngleMovesSmoothly() {
        float turn = 0.2F, sway = 0.35F;
        for (int dy = 0; dy < 60; dy++) {
            float step = SpireShape.veinAngle(1.0F, turn, sway, 0.4F, dy + 1) - SpireShape.veinAngle(1.0F, turn, sway, 0.4F, dy);
            assertTrue(Math.abs(step) <= turn + sway * 0.23F + 1e-4F, "dy " + dy + " step " + step);
        }
    }
}
