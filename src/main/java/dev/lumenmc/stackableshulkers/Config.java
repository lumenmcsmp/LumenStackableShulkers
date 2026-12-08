package dev.lumenmc.stackableshulkers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** config/lumenstackableshulkers.json (migrated once from stackableshulkers.json): {"stackSize": 16}. Allowed values are the presets 1 (vanilla), 16 and 64. */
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
        for (int p : PRESETS) if (Math.abs(p - value) <= Math.abs(best - value)) best = p;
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

    public static void load() {
        Path file = file();
        try {
            migrateLegacy(file.getParent());
        } catch (IOException e) {
            LumenStackableShulkers.LOGGER.error("Could not migrate the old stackableshulkers.json", e);
        }
        try {
            if (Files.exists(file)) {
                Config read = GSON.fromJson(Files.readString(file), Config.class);
                if (read != null) local = snap(read.stackSize);
            }
        } catch (IOException | RuntimeException e) {
            LumenStackableShulkers.LOGGER.error("Could not read {}, using {} and NOT rewriting the file", file, local, e);
            return;
        }
        FILE.stackSize = local;
        save();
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
