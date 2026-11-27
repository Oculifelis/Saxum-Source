package com.oculifelis.saxum.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProvinceMapTest {
    private static final int[] FOUR = {1, 1, 1, 1};

    @Test
    void sameSeedSameMap() {
        ProvinceMap a = new ProvinceMap(1234L, 600, 32, 48, FOUR);
        ProvinceMap b = new ProvinceMap(1234L, 600, 32, 48, FOUR);
        for (int x = -5000; x <= 5000; x += 137) {
            for (int z = -5000; z <= 5000; z += 211) {
                assertEquals(a.sample(x, z), b.sample(x, z));
            }
        }
    }

    @Test
    void everyProvinceAppears() {
        ProvinceMap m = new ProvinceMap(42L, 600, 32, 48, FOUR);
        Set<Integer> seen = new HashSet<>();
        for (int x = -20000; x <= 20000; x += 300) {
            for (int z = -20000; z <= 20000; z += 300) {
                int p = m.sample(x, z).province();
                assertTrue(p >= 0 && p < 4);
                seen.add(p);
            }
        }
        assertEquals(4, seen.size());
    }

    @Test
    void zeroWeightNeverPicked() {
        ProvinceMap m = new ProvinceMap(7L, 600, 32, 48, new int[] {1, 0, 1});
        for (int cx = -200; cx <= 200; cx++) {
            for (int cz = -20; cz <= 20; cz++) {
                assertTrue(m.provinceForCell(cx, cz) != 1);
            }
        }
    }

    @Test
    void cellsAreLargeAreas() {
        // Away from borders, neighbours a few blocks apart share a province.
        ProvinceMap m = new ProvinceMap(99L, 600, 0, 0, FOUR);
        int same = 0, total = 0;
        for (int x = -3000; x <= 3000; x += 97) {
            for (int z = -3000; z <= 3000; z += 89) {
                total++;
                if (m.sample(x, z).province() == m.sample(x + 4, z + 4).province()) same++;
            }
        }
        assertTrue(same > total * 0.95, same + " of " + total);
    }

    @Test
    void noiseStaysInRange() {
        for (int i = 0; i < 2000; i++) {
            double v = ProvinceMap.valueNoise(5L, i * 0.37, i * -0.21);
            assertTrue(v >= -1.0 && v <= 1.0);
        }
    }

    @Test
    void noProvincesGivesMinusOne() {
        ProvinceMap m = new ProvinceMap(1L, 600, 32, 48, new int[0]);
        assertEquals(-1, m.provinceForCell(0, 0));
    }
}
