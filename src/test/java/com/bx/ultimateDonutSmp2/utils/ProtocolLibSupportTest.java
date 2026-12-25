package com.bx.ultimateDonutSmp2.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProtocolLibSupportTest {

    @Test
    void spigotNeedsAFileOfItsOwn() {
        assertTrue(ProtocolLibSupport.fileFor(true).startsWith("ProtocolLib.jar "));
        assertTrue(ProtocolLibSupport.fileFor(false).startsWith("ProtocolLib-Spigot.jar "));
    }

    @Test
    void aProtocolLibThatCannotConvertItemsIsNoticedInsteadOfThrownAtTheServer() {
        assertTrue(ProtocolLibSupport.works(() -> "an item"));
        assertFalse(ProtocolLibSupport.works(() -> null));
        assertFalse(ProtocolLibSupport.works(() -> {
            throw new RuntimeException("Failed to obtain CraftItemStack.asCraftMirror");
        }));
        assertFalse(ProtocolLibSupport.works(() -> {
            throw new NoSuchMethodError("asCraftMirror");
        }));
    }
}
