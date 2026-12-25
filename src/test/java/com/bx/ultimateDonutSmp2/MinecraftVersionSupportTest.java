package com.bx.ultimateDonutSmp2;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinecraftVersionSupportTest {

    private static boolean supported(String version) {
        return UltimateDonutSmp2.isSupportedMinecraftVersion(
                version,
                UltimateDonutSmp2.MIN_SUPPORTED_MINECRAFT,
                UltimateDonutSmp2.MAX_SUPPORTED_MINECRAFT
        );
    }

    @Test
    void everyReleaseFromTheMinimumUpToTheNewestTestedOneIsAccepted() {
        assertTrue(supported("26.1.2"));
        assertTrue(supported("26.2"));
        assertTrue(supported("26.3"));
        assertTrue(supported("26.3.1"));
        assertTrue(supported("26.4"));
        assertTrue(supported("26.4.1"));
    }

    @Test
    void hotfixesOfTheNewestLineAreNotRefused() {
        assertTrue(supported("26.4.2"), "26.4.2 is still the 26.4 line");
    }

    @Test
    void theMinecraftVersionIsFoundInWhatEveryPlatformReports() {
        assertEquals("26.4.1", UltimateDonutSmp2.minecraftVersion("26.4.1-R0.1-SNAPSHOT"));
        assertEquals("26.4.1", UltimateDonutSmp2.minecraftVersion("26.4.1.build.90-beta"));
        assertEquals("26.3", UltimateDonutSmp2.minecraftVersion("26.3.build.31-stable"));
        assertEquals("", UltimateDonutSmp2.minecraftVersion("unknown"));
    }

    @Test
    void versionsOutsideTheRangeAreRefused() {
        assertFalse(supported("26.1.1"));
        assertFalse(supported("26.5"));
        assertFalse(supported("27.1"));
        assertFalse(supported(""));
    }
}
