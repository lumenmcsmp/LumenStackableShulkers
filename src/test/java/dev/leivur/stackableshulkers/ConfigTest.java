package dev.leivur.stackableshulkers;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
