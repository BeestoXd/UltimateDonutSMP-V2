package com.bx.ultimateDonutSmp2;

import org.junit.jupiter.api.Test;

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
    void everyReleaseFromTheMinimumUpToTwentySixFourIsAccepted() {
        assertTrue(supported("26.1.2"));
        assertTrue(supported("26.2"));
        assertTrue(supported("26.3"));
        assertTrue(supported("26.3.1"));
        assertTrue(supported("26.4"));
    }

    @Test
    void hotfixesOfTheNewestLineAreNotRefused() {
        assertTrue(supported("26.4.1"), "26.4.1 is still the 26.4 line");
        assertTrue(supported("26.4.2"));
    }

    @Test
    void versionsOutsideTheRangeAreRefused() {
        assertFalse(supported("26.1.1"));
        assertFalse(supported("26.5"));
        assertFalse(supported("27.1"));
        assertFalse(supported(""));
    }
}
