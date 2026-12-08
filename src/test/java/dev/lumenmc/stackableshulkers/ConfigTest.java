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

    @Test
    void parseHandlesInvalidValuesWithoutCrashingOrGoingBelowOne() {
        assertEquals(64, Config.parse("{\"stackSize\": 64}"));
        assertEquals(1, Config.parse("{\"stackSize\": 0}"));
        assertEquals(1, Config.parse("{\"stackSize\": -7}"));
        assertEquals(1, Config.parse("{\"stackSize\": -2147483648}"));
        assertEquals(64, Config.parse("{\"stackSize\": 100}"));
        assertEquals(64, Config.parse("{\"stackSize\": 2147483647}"));
        assertEquals(16, Config.parse("{}"));
        assertEquals(16, Config.parse("{\"other\": 5}"));
        // unusable text: -1 means "ignore the file, keep the default, do not rewrite it"
        assertEquals(-1, Config.parse(""));
        assertEquals(-1, Config.parse("   "));
        assertEquals(-1, Config.parse("null"));
        assertEquals(-1, Config.parse("{\"stackSize\": \"lots\"}"));
        assertEquals(-1, Config.parse("{\"stackSize\": 20.5}"));
        assertEquals(-1, Config.parse("{\"stackSize\": 99999999999}"));
        assertEquals(-1, Config.parse("{ broken"));
        assertEquals(-1, Config.parse("[1,2,3]"));
    }

    @Test
    void neverBelowOneForAnyInput() {
        for (int v : new int[] {Integer.MIN_VALUE, -1, 0, 1, 2, 63, 64, 65, 99, 100, Integer.MAX_VALUE}) {
            int s = Config.snap(v);
            assertTrue(s == 1 || s == 16 || s == 64, "snap(" + v + ") = " + s);
        }
    }

    @Test
    void oldModDetection() {
        assertTrue(Conflict.oldPresent(id -> id.equals("stackableshulkers")));
        assertTrue(!Conflict.oldPresent(id -> id.equals("lumenstackableshulkers")));
        assertTrue(!Conflict.oldPresent(id -> false));
    }
}
