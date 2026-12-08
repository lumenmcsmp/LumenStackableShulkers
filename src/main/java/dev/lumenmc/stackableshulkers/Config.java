package dev.lumenmc.stackableshulkers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * config/lumenstackableshulkers.json (migrated once from stackableshulkers.json): {"stackSize": 16}.
 * Allowed values are the presets 1 (vanilla), 16 and 64. Anything else is snapped to the nearest preset:
 * 0 or negative gives 1, above 64 gives 64, 2-8 gives 1, 9-39 gives 16, 40-99 gives 64. The result is never below 1.
 * A file that cannot be parsed (broken JSON, text instead of a number, empty) is ignored and left untouched, and the default 16 is used.
 */
public final class Config {
    public static final int[] PRESETS = {1, 16, 64};
    public static final int DEFAULT = 16;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Config FILE = new Config();
    /** Value sent by the server we are connected to; -1 when none (use the local file). */
    private static volatile int remote = -1;
    private static volatile int local = DEFAULT;

    public int stackSize = DEFAULT;

    private Config() {
    }

    /** Snaps any number to the nearest preset (ties go up). */
    public static int snap(int value) {
        int best = PRESETS[0];
        for (int p : PRESETS) if (Math.abs((long) p - value) <= Math.abs((long) best - value)) best = p;
        return best;
    }

    public static int stackSize() {
        int r = remote;
        return r >= 0 ? r : local;
    }

    /** Local (server) value, ignoring what a remote server told us. */
    public static int localSize() {
        return local;
    }

    public static void setRemote(int value) {
        remote = value < 0 ? -1 : snap(value);
    }

    public static void setLocal(int value) {
        local = snap(value);
        FILE.stackSize = local;
        save();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("lumenstackableshulkers.json");
    }

    /** One-time copy of the pre-rename config. Never deletes the old file; never overwrites a new one. */
    static void migrateLegacy(Path dir) throws IOException {
        Path old = dir.resolve("stackableshulkers.json");
        Path now = dir.resolve("lumenstackableshulkers.json");
        if (Files.exists(old) && !Files.exists(now)) Files.copy(old, now);
    }

    /** Parses a config file body. Returns the snapped size, or -1 when the text is not usable (caller keeps its default). */
    static int parse(String text) {
        try {
            Config read = GSON.fromJson(text, Config.class);
            if (read == null) return -1;
            int snapped = snap(read.stackSize);
            if (snapped != read.stackSize) {
                LumenStackableShulkers.LOGGER.warn("stackSize {} is not one of 1, 16, 64; using {}", read.stackSize, snapped);
            }
            return snapped;
        } catch (RuntimeException e) {
            return -1;
        }
    }

    public static void load() {
        Path file = file();
        try {
            migrateLegacy(file.getParent());
        } catch (IOException e) {
            LumenStackableShulkers.LOGGER.error("Could not migrate the old stackableshulkers.json", e);
        }
        try {
            if (Files.exists(file)) {
                int v = parse(Files.readString(file));
                if (v < 0) {
                    LumenStackableShulkers.LOGGER.error("Could not read {} (invalid JSON or stackSize), using {} and NOT rewriting the file", file, local);
                    warnIfSmall();
                    return;
                }
                local = v;
            }
        } catch (IOException e) {
            LumenStackableShulkers.LOGGER.error("Could not read {}, using {} and NOT rewriting the file", file, local, e);
            return;
        }
        FILE.stackSize = local;
        save();
        warnIfSmall();
    }

    private static void warnIfSmall() {
        if (local < PRESETS[PRESETS.length - 1]) {
            LumenStackableShulkers.LOGGER.warn("stackSize is {}. Stacks of empty shulker boxes bigger than {} that are already saved in the world are NOT trimmed by this mod, "
                    + "but they cannot be merged or refilled normally. NEVER start the server without this mod while such stacks exist: vanilla keeps 1 per slot.", local, local);
        }
    }

    private static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(FILE));
        } catch (IOException e) {
            LumenStackableShulkers.LOGGER.error("Could not write {}", file(), e);
        }
    }
}
