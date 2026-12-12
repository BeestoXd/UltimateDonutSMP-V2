package com.bx.ultimateDonutSmp2.commands;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TeleportCommandConsoleTest {

    @Test
    void consoleTeleportsAreHandedToVanilla() {
        assertEquals("minecraft:tp Steve 0 100 0",
                TeleportCommand.vanillaTeleportCommand("tp", new String[]{"Steve", "0", "100", "0"}));
        assertEquals("minecraft:tp Steve Alex",
                TeleportCommand.vanillaTeleportCommand("teleport", new String[]{"Steve", "Alex"}));
        assertEquals("minecraft:tp", TeleportCommand.vanillaTeleportCommand("tp", new String[0]));
    }

    @Test
    void pluginOnlyShortcutsHaveNoVanillaEquivalent() {
        assertNull(TeleportCommand.vanillaTeleportCommand("tphere", new String[]{"Steve"}));
        assertNull(TeleportCommand.vanillaTeleportCommand("tpall", new String[0]));
    }
}
