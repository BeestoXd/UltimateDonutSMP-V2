package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.InvalidConfigurationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UnloadedEditsTest {

    private static final String READ = """
            TITLE: '&8Rules'
            AREAS:
              one: 1
              two: 2
            LIMITS:
              a.permission.vip: 5
            """;

    @Test
    void theOwnersEditAndTheChangeOfThePluginAreBothInTheFile() throws Exception {
        String now = READ.replace("one: 1", "one: 10").replace("  two: 2\n", "") + "NEW:\n  spawn: here\n";
        String onDisk = "# my note\n" + READ.replace("&8Rules", "&8My rules").replace("vip: 5", "vip: 50")
                + "  other.permission: 7\n";

        assertEquals("""
                # my note
                TITLE: '&8My rules'
                AREAS:
                  one: 10
                LIMITS:
                  a.permission.vip: 50
                  other.permission: 7
                NEW:
                  spawn: here
                """, UnloadedEdits.merge(READ, now, onDisk));
    }

    @Test
    void whatTheOwnerDeletedIsNotBack() throws Exception {
        assertEquals("AREAS:\n  one: 1\n  two: 3\n", UnloadedEdits.merge(READ, READ.replace("two: 2", "two: 3"),
                "AREAS:\n  one: 1\n  two: 2\n"));
    }

    @Test
    void aFileWithAMistakeIsLeftAlone() {
        assertThrows(InvalidConfigurationException.class, () -> UnloadedEdits.merge(READ, READ, "TITLE: 'open\n"));
    }
}
