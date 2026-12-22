package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.PaperJoinQuitMessages;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A freeze only held on the server it was issued on (#354), a removed /hide came back on the server
 * left behind (#355), and the join and leave lines named hidden players (#356).
 */
class SharedPlayerStateSyncTest {

    private static final Path MAIN = Path.of("src/main/java/com/bx/ultimateDonutSmp2");

    private static String read(String file) throws IOException {
        return Files.readString(MAIN.resolve(file)).replace("\r\n", "\n");
    }

    @Test
    void freezeAndHideChangesReachTheOtherServers() throws IOException {
        String crossServer = read("managers/CrossServerManager.java");
        assertTrue(crossServer.contains("case TYPE_FREEZE -> withPlayer("));
        assertTrue(crossServer.contains("case TYPE_HIDE -> withPlayer("));

        String freeze = read("managers/FreezeManager.java");
        // Three writes a player can notice: freeze, unfreeze, and dropping the freeze on quit.
        assertEquals(4, freeze.split("announceChange\\(", -1).length - 1, "three calls and the method itself");
        assertTrue(freeze.contains("syncFromDatabase(player.getUniqueId())"), "a join reads the freeze again");
    }

    @Test
    void joiningDropsAHideStateTheDatabaseNoLongerHas() throws IOException {
        String listener = read("listeners/PlayerJoinQuitListener.java");
        assertTrue(listener.contains("replaceState(player.getUniqueId(), snapshot.hideState())"));
        assertFalse(listener.contains("snapshot.hideState() != null"), "null means the hide was removed elsewhere");
    }

    @Test
    void hiddenPlayersJoinUnderTheirAlias() throws IOException {
        String listener = read("listeners/PlayerJoinQuitListener.java");
        assertFalse(listener.contains("broadcastJoin(player, joinMsg)"));
        assertFalse(listener.contains("broadcastQuit(player, quitMsg)"));

        BaseComponent line = PaperJoinQuitMessages.vanilla("multiplayer.player.joined", "Alias");
        TranslatableComponent translated = (TranslatableComponent) line;
        assertEquals("multiplayer.player.joined", translated.getTranslate());
        assertEquals("Alias", translated.getWith().get(0).toPlainText());
    }
}
