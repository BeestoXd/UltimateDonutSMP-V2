package com.bx.ultimateDonutSmp2.menus;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Both team menus mark who is online. /team info shows that to everybody, not only to the team. */
class TeamMenusHideVanishedStaffTest {

    private static final Path MENUS = Path.of("src/main/java/com/bx/ultimateDonutSmp2/menus");

    @Test
    void theOnlineDotAsksWhatTheViewerMayKnow() throws Exception {
        for (String menu : new String[]{"TeamMenu.java", "TeamInfoMenu.java"}) {
            String source = Files.readString(MENUS.resolve(menu));
            int start = source.indexOf("private ItemStack createMemberItem(");
            String method = source.substring(start, source.indexOf("\n    }\n".replace("\n", lineEnd(source)), start));

            assertTrue(method.contains("getStaffModeManager().isOnlineFor(viewer, memberUuid)"), menu);
            assertFalse(method.contains("member.isOnline()"), menu);
        }
    }

    @Test
    void sortingByOnlineAsksTheSame() throws Exception {
        String source = Files.readString(MENUS.resolve("TeamMenu.java"));

        assertTrue(source.contains("isOnlineFor(player, memberUuid)"));
        assertFalse(source.contains("getOfflinePlayer(uuid).isOnline()"));
    }

    private static String lineEnd(String source) {
        return source.contains("\r\n") ? "\r\n" : "\n";
    }
}
