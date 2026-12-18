package com.oculifelis.saxum;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.oculifelis.saxum.event.SaxumEvents;
import org.junit.jupiter.api.Test;

/** Samples count only what a pickup really took. */
class SamplePickupTest {
    @Test
    void wholeStack() {
        assertEquals(8, SaxumEvents.picked(8, 0));
    }

    @Test
    void partialPickupCountsOnlyWhatWasTaken() {
        assertEquals(1, SaxumEvents.picked(8, 7));
    }

    @Test
    void nothingTaken() {
        assertEquals(0, SaxumEvents.picked(8, 8));
    }
}
