package dev.lumenmc.stackableshulkers.client;

/** Tracks whether a stack count was drawn while a container slot was being rendered. */
public final class CountOverlay {
    private static boolean drawn;

    private CountOverlay() {
    }

    public static void startSlot() {
        drawn = false;
    }

    public static void countDrawn() {
        drawn = true;
    }

    /** True when the slot holds a stacked empty shulker and nobody drew its number. */
    public static boolean missing(boolean shulker, int count) {
        return shulker && count > 1 && !drawn;
    }
}
