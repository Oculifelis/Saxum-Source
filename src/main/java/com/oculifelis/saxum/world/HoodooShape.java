package com.oculifelis.saxum.world;

/** The radii of a hoodoo house, free of the game so the walls and rooms can be checked on their own. */
public final class HoodooShape {
    /** Blocks from one floor to the next: three of room and one of floor. */
    public static final int STOREY = 4;
    /** How far the wall wobbles in or out, as a share of the radius. */
    public static final float WOBBLE = 0.08F;

    private HoodooShape() {}

    /** Outer radius of the hoodoo at height dy above the floor: wide at the foot, a little waisted near the top. */
    public static float outer(float base, int dy, int height) {
        float t = (float) dy / height;
        return base + 0.6F - t * 0.9F - (t > 0.75F ? (t - 0.75F) * 2.0F : 0.0F);
    }

    /** Radius of the hollow room at height dy: the outer radius less a wall of at least one block. */
    public static float inner(float base, int dy, int height) {
        return outer(base, dy, height) - 1.4F;
    }

    /** Lowest outer radius the wall wobble can give at height dy. */
    public static float outerMin(float base, int dy, int height) {
        return outer(base, dy, height) * (1.0F - WOBBLE);
    }

    /** Rows of solid rock between the top room's ceiling and the caprock. */
    public static int roof(int floors, int height) {
        return height - ((floors - 1) * STOREY + 3);
    }
}
