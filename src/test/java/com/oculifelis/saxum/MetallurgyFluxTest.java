package com.oculifelis.saxum;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.oculifelis.saxum.compat.MetallurgyFlux;
import org.junit.jupiter.api.Test;

/** The alloyer flux bonus counts only batches that really finished. */
class MetallurgyFluxTest {
    @Test
    void finishedBatchCounts() {
        assertTrue(MetallurgyFlux.batchFinished(8, 6, 3, 4));
        assertTrue(MetallurgyFlux.batchFinished(1, 0, 0, 1));
    }

    @Test
    void inputTakenOutBeforeTheEndIsNoBatch() {
        // progress reset to 0 with the input gone and the output untouched
        assertFalse(MetallurgyFlux.batchFinished(0, 0, 12, 12));
        assertFalse(MetallurgyFlux.batchFinished(8, 8, 12, 12));
    }

    @Test
    void outputGrowthAloneIsNoBatch() {
        assertFalse(MetallurgyFlux.batchFinished(8, 8, 3, 4));
    }

    @Test
    void heatOnlyWhileWorking() {
        assertTrue(MetallurgyFlux.mayHeat(10, 11));
        assertFalse(MetallurgyFlux.mayHeat(10, 10));
        assertFalse(MetallurgyFlux.mayHeat(10, 7));
        assertFalse(MetallurgyFlux.mayHeat(139, 0));
    }
}
