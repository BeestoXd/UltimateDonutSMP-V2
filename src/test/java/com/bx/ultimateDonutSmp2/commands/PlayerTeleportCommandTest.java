package com.bx.ultimateDonutSmp2.commands;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** On DonutSMP, /tp and /teleport are other names of /tpa. */
class PlayerTeleportCommandTest {

    @Test
    void aPlayerAsksInsteadOfTeleporting() {
        assertEquals("tpa Steve", TeleportCommand.requestCommand("tp", new String[]{"Steve"}));
        assertEquals("tpa Steve", TeleportCommand.requestCommand("teleport", new String[]{"Steve"}));
        assertEquals("tpahere Steve", TeleportCommand.requestCommand("tphere", new String[]{"Steve"}));
        assertEquals("tpa", TeleportCommand.requestCommand("tp", new String[0]));
    }

    @Test
    void whatOnlyStaffCanDoIsNoRequest() {
        assertNull(TeleportCommand.requestCommand("tpall", new String[0]));
        assertNull(TeleportCommand.requestCommand("tp", new String[]{"0", "80", "0"}));
        assertNull(TeleportCommand.requestCommand("tp", new String[]{"here", "Steve"}));
    }
}
