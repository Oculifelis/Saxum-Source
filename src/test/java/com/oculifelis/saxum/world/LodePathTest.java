package com.oculifelis.saxum.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class LodePathTest {
    private static final LodePath.Params P = new LodePath.Params(64, 1.0F, 20, 60, 2.0F, 4.0F, -36, 64);

    @Test
    void sameInputsGiveTheSameLode() {
        for (int c = -5; c <= 5; c++) {
            LodePath a = LodePath.forCell(1234L, 3, P, c, -c);
            LodePath b = LodePath.forCell(1234L, 3, P, c, -c);
            assertTrue(a.sameAs(b));
        }
    }

    @Test
    void saltAndSeedChangeTheCourse() {
        LodePath a = LodePath.forCell(1234L, 1, P, 0, 0);
        assertFalse(a.sameAs(LodePath.forCell(1234L, 2, P, 0, 0)));
        assertFalse(a.sameAs(LodePath.forCell(99L, 1, P, 0, 0)));
    }

    @Test
    void chanceZeroGivesNoLodes() {
        LodePath.Params none = new LodePath.Params(64, 0.0F, 20, 60, 2.0F, 4.0F, 0, 40);
        for (int c = -20; c <= 20; c++) assertNull(LodePath.forCell(7L, 0, none, c, c * 3));
    }

    @Test
    void lengthAndHeightStayInRange() {
        for (int cx = -15; cx <= 15; cx++) {
            for (int cz = -15; cz <= 15; cz++) {
                LodePath l = LodePath.forCell(42L, 5, P, cx, cz);
                assertNotNull(l);
                float len = l.length();
                assertTrue(len <= P.maxLength() + LodePath.STEP + 0.01F, "too long: " + len);
                assertTrue(len >= P.minLength() - LodePath.STEP - 0.01F, "too short: " + len);
                for (int i = 0; i < l.points(); i++) {
                    assertTrue(l.y(i) >= P.minY() && l.y(i) <= P.maxY(), "y out of range: " + l.y(i));
                    assertTrue(l.radius(i) >= 0.5F && l.radius(i) <= P.maxThickness() * 0.5F + 1e-4F);
                }
            }
        }
    }

    /** Two neighbouring chunks must find the same lodes where they share one, so lodes join without seams. */
    @Test
    void neighbouringChunksAgree() {
        for (int chunk = -40; chunk <= 40; chunk++) {
            int x0 = chunk * 16, z0 = chunk * 7 * 16;
            List<LodePath> here = LodePath.near(5L, 1, P, x0, z0, x0 + 15, z0 + 15);
            List<LodePath> east = LodePath.near(5L, 1, P, x0 + 16, z0, x0 + 31, z0 + 15);
            for (LodePath a : here) {
                if (!a.overlaps(x0 + 16, Integer.MIN_VALUE, z0, x0 + 31, Integer.MAX_VALUE, z0 + 15)) continue;
                assertTrue(east.stream().anyMatch(a::sameAs), "lode crossing into the east chunk was missed");
            }
        }
    }

    /** Every lode that touches a chunk is found from that chunk, so no lode is cut off at a chunk edge. */
    @Test
    void nearFindsEveryLodeReachingTheBox() {
        int x0 = 160, z0 = -320;
        List<LodePath> found = LodePath.near(77L, 4, P, x0, z0, x0 + 15, z0 + 15);
        int reachCells = (P.reach() / P.spacing()) + 3;
        int count = 0;
        for (int cx = Math.floorDiv(x0, 64) - reachCells; cx <= Math.floorDiv(x0, 64) + reachCells; cx++) {
            for (int cz = Math.floorDiv(z0, 64) - reachCells; cz <= Math.floorDiv(z0, 64) + reachCells; cz++) {
                LodePath l = LodePath.forCell(77L, 4, P, cx, cz);
                if (l != null && l.overlaps(x0, Integer.MIN_VALUE, z0, x0 + 15, Integer.MAX_VALUE, z0 + 15)) count++;
            }
        }
        assertEquals(count, found.size());
    }

    @Test
    void insideIsNegativeAndFarIsPositive() {
        LodePath l = LodePath.forCell(9L, 0, P, 2, 2);
        // The middle of the box is not always on the lode, but a point far outside the box always misses it.
        assertTrue(l.surfaceDistance(l.maxX + 50, l.maxY + 50, l.maxZ + 50) > 10);
        boolean anyInside = false;
        for (int x = l.minX; x <= l.maxX && !anyInside; x++)
            for (int y = l.minY; y <= l.maxY && !anyInside; y++)
                for (int z = l.minZ; z <= l.maxZ && !anyInside; z++)
                    anyInside = l.surfaceDistance(x + 0.5F, y + 0.5F, z + 0.5F) < 0;
        assertTrue(anyInside);
    }
}
