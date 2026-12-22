package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Players moved to another server for a duel go back afterwards (#378). */
class DuelReturnToOriginTest {

    private static String duels;

    @BeforeAll
    static void read() throws IOException {
        duels = Files.readString(Path.of("src/main/java/com/bx/ultimateDonutSmp2/managers/DuelManager.java"))
                .replace("\r\n", "\n");
    }

    private static String between(String from, String to) {
        int start = duels.indexOf(from);
        assertTrue(start >= 0, "missing " + from);
        return duels.substring(start, duels.indexOf(to, start));
    }

    @Test
    void onByDefault() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(Path.of("src/main/resources/duels.yml").toFile());
        assertTrue(config.getBoolean("CROSS_SERVER.RETURN_TO_ORIGIN"));
    }

    @Test
    void nobodyIsSentAwayDuringAMatch() {
        String back = between("private void returnToOrigin(", "private void rememberOrigins(");
        assertTrue(back.indexOf("getActiveMatch(") < back.indexOf("duelOrigins.remove("),
                "forgetting the origin during the match would leave them here after it");
        assertTrue(back.lastIndexOf("getActiveMatch(") > back.indexOf("runEntityLater("), "they may have started another one");
    }

    @Test
    void originsAreRememberedAfterTheMatchStarts() {
        String pending = between("private void attemptPendingCrossServerMatches()", "private void removeLocalQueueEntry(");
        assertTrue(pending.indexOf("startMatch(") < pending.indexOf("rememberOrigins("),
                "starting a match clears the last one's leftovers, which also triggers the return");
        assertTrue(between("private void restoreTransitionState(", "private boolean isProtectedByOtherFeature(")
                .contains("returnToOrigin(player)"));
    }

    @Test
    void aMatchThatNeverStartsSendsThemBackToo() {
        String pending = between("private void attemptPendingCrossServerMatches()", "private void removeLocalQueueEntry(");
        assertTrue(pending.split("cancelPendingMatch\\(match, completed\\)", -1).length - 1 == 3,
                "expired, no longer allowed to duel, no arena");
    }
}
