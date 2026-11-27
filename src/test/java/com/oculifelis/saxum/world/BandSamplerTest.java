package com.oculifelis.saxum.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class BandSamplerTest {
    @Test
    void flatBandCoversItsRange() {
        List<BandSampler.Band> bands = List.of(new BandSampler.Band(0, 10, 20, 0, 0, 0));
        assertEquals(0, BandSampler.rockAt(bands, 1L, 5, 10, 5, 0));
        assertEquals(0, BandSampler.rockAt(bands, 1L, 5, 20, 5, 0));
        assertEquals(-1, BandSampler.rockAt(bands, 1L, 5, 9, 5, 0));
        assertEquals(-1, BandSampler.rockAt(bands, 1L, 5, 21, 5, 0));
    }

    @Test
    void firstBandWins() {
        List<BandSampler.Band> bands = List.of(new BandSampler.Band(3, 0, 50, 0, 0, 0), new BandSampler.Band(7, 20, 80, 0, 0, 0));
        assertEquals(3, BandSampler.rockAt(bands, 1L, 0, 30, 0, 0));
        assertEquals(7, BandSampler.rockAt(bands, 1L, 0, 60, 0, 0));
    }

    @Test
    void columnMatchesSinglePoints() {
        List<BandSampler.Band> bands = List.of(new BandSampler.Band(0, -20, 40, 6, 18, 96),
                new BandSampler.Band(1, 30, 90, 3, 4, 140));
        int minY = -64;
        int[] col = new int[384];
        for (int x = -300; x <= 300; x += 37) {
            for (int z = -300; z <= 300; z += 41) {
                BandSampler.column(bands, 77L, x, z, 0.8, minY, col);
                for (int k = 0; k < col.length; k += 5) {
                    assertEquals(BandSampler.rockAt(bands, 77L, x, minY + k, z, 0.8), col[k]);
                }
            }
        }
    }

    @Test
    void foldsMoveTheBand() {
        BandSampler.Band b = new BandSampler.Band(0, 0, 10, 0, 16, 100);
        double a = BandSampler.offset(b, 1L, 0, 0, 0);
        double c = BandSampler.offset(b, 1L, 25, 0, 0);
        assertNotEquals(a, c);
        assertEquals(16.0, c, 1e-9);
        // Along the fold's ridge line the offset does not change.
        assertEquals(BandSampler.offset(b, 1L, 25, 0, 0), BandSampler.offset(b, 1L, 25, 500, 0), 1e-9);
    }
}
