package dev.lumenmc.stackableshulkers;

import net.fabricmc.loader.api.FabricLoader;

import java.util.function.Predicate;

/** Detects the pre-rename jar (mod id stackableshulkers). Two copies of the same override cannot coexist, so this mod switches itself off. */
public final class Conflict {
    public static final String OLD_ID = "stackableshulkers";
    public static final String MESSAGE = "Old mod 'stackableshulkers' (stackableshulkers-0.1.1) is installed next to lumenstackableshulkers. "
            + "REMOVE stackableshulkers-0.1.1 from the mods folder. LumenStackableShulkers is disabling itself (no mixin, no commands, no network) until you do; "
            + "the old jar keeps handling stacking meanwhile, so no shulkers are lost.";

    private static Boolean cached;

    private Conflict() {
    }

    static boolean oldPresent(Predicate<String> isLoaded) {
        return isLoaded.test(OLD_ID);
    }

    /** True when the old jar is loaded; cached, safe to call from the mixin plugin. */
    public static synchronized boolean oldPresent() {
        if (cached == null) cached = oldPresent(id -> FabricLoader.getInstance().isModLoaded(id));
        return cached;
    }
}
