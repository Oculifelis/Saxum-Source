package com.oculifelis.saxum.compat;

/**
 * When a Metallurgy alloyer tick finished a batch. Metallurgy itself completes a batch by growing the output slot and
 * shrinking the first input in the same tick; nothing else changes both inside one machine tick (hoppers and players
 * act outside it, and the output slot takes no inserts). A reset of progress alone, such as an input taken out just
 * before the end, is not a batch.
 */
public final class MetallurgyFlux {
    /** Every this many finished batches, fluxing rock adds one ingot. */
    public static final int EVERY = 4;

    private MetallurgyFlux() {}

    public static boolean batchFinished(int inputBefore, int inputAfter, int outputBefore, int outputAfter) {
        return inputAfter < inputBefore && outputAfter > outputBefore;
    }

    /** Heat-holding rock may add a tick of progress only while the machine moved forward on its own this tick. */
    public static boolean mayHeat(int progressBefore, int progressAfter) {
        return progressAfter > 0 && progressAfter > progressBefore;
    }
}
