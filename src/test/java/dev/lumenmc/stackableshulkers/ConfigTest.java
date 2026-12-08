package dev.lumenmc.stackableshulkers;

import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigTest {
    @Test
    void presetsStayAsTheyAre() {
        assertEquals(1, Config.snap(1));
        assertEquals(16, Config.snap(16));
        assertEquals(64, Config.snap(64));
    }

    @Test
    void otherValuesSnapToNearestPreset() {
        assertEquals(1, Config.snap(0));
        assertEquals(1, Config.snap(-5));
        assertEquals(1, Config.snap(8));
        assertEquals(16, Config.snap(9));
        assertEquals(16, Config.snap(32));
        assertEquals(16, Config.snap(39));
        assertEquals(64, Config.snap(40));
        assertEquals(64, Config.snap(999));
    }

    @Test
    void legacyConfigIsCopiedOnceAndKept(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("stackableshulkers.json"), "{\"stackSize\": 64}");
        Config.migrateLegacy(dir);
        assertEquals("{\"stackSize\": 64}", Files.readString(dir.resolve("lumenstackableshulkers.json")));
        assertTrue(Files.exists(dir.resolve("stackableshulkers.json")));
        Files.writeString(dir.resolve("lumenstackableshulkers.json"), "{\"stackSize\": 1}");
        Config.migrateLegacy(dir);
        assertEquals("{\"stackSize\": 1}", Files.readString(dir.resolve("lumenstackableshulkers.json")));
    }
}
