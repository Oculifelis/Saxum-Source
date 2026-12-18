package com.oculifelis.saxum.world;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HoodooShapeTest {
    /** Every size the feature rolls: base 3 or 4, two or three floors, height floors x 4 + 1 + 0..2. */
    private interface Size {
        void check(int base, int floors, int height);
    }

    private static void eachSize(Size s) {
        for (int base = 3; base <= 4; base++) {
            for (int floors = 2; floors <= 3; floors++) {
                for (int extra = 0; extra <= 2; extra++) s.check(base, floors, floors * HoodooShape.STOREY + 1 + extra);
            }
        }
    }

    @Test
    void wallIsAtLeastOneBlockThick() {
        eachSize((base, floors, height) -> {
            for (int f = 0; f < floors; f++) {
                for (int dy = 0; dy < 3; dy++) {
                    int y = f * HoodooShape.STOREY + dy;
                    float wall = HoodooShape.outerMin(base, y, height) - HoodooShape.inner(base, y, height);
                    assertTrue(wall >= 1.0F, "base " + base + " floors " + floors + " height " + height + " y " + y + " wall " + wall);
                }
            }
        });
    }

    @Test
    void everyRoomFitsThreeByThree() {
        eachSize((base, floors, height) -> {
            for (int f = 0; f < floors; f++) {
                for (int dy = 0; dy < 3; dy++) {
                    float inner = HoodooShape.inner(base, f * HoodooShape.STOREY + dy, height);
                    // A 3x3 room needs its corners, at the square root of two, inside the radius.
                    assertTrue(inner >= 1.415F, "base " + base + " floors " + floors + " height " + height + " inner " + inner);
                }
            }
        });
    }

    @Test
    void roofIsAtLeastTwoBlocks() {
        eachSize((base, floors, height) -> assertTrue(HoodooShape.roof(floors, height) >= 2));
    }

    @Test
    void hoodooNarrowsUpward() {
        eachSize((base, floors, height) -> {
            for (int dy = 1; dy <= height; dy++) {
                assertTrue(HoodooShape.outer(base, dy, height) < HoodooShape.outer(base, dy - 1, height));
            }
        });
    }
}
