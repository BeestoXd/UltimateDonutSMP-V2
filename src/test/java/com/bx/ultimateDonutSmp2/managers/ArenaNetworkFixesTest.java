package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.models.DuelMapSelection;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Arena data that got lost or leaked between servers: #357, #358, #359 and #360. */
class ArenaNetworkFixesTest {

    private static final Path MAIN = Path.of("src/main/java/com/bx/ultimateDonutSmp2");

    private static String read(String file) throws IOException {
        return Files.readString(MAIN.resolve(file)).replace("\r\n", "\n");
    }

    @Test
    void leavingWithoutAKitTakesNothing() throws IOException {
        String pvp = read("managers/PvpManager.java");
        String takeKitBack = pvp.substring(pvp.indexOf("private void takeKitBack("), pvp.indexOf("private boolean shouldStashInventory("));
        int guard = takeKitBack.indexOf("!inventoryStash.has(player.getUniqueId())");
        assertTrue(guard >= 0, "no stored inventory means no kit was handed out");
        assertTrue(guard < takeKitBack.indexOf("getInventory().clear()"), "the check has to come before the clear");
    }

    @Test
    void aRandomBiomeAsksForAWorldWhenNoneIsOnTheWay() {
        assertTrue(DuelWorldManager.shouldRequestArena(DuelMapSelection.Type.RANDOM_BIOME, false, false));
        assertFalse(DuelWorldManager.shouldRequestArena(DuelMapSelection.Type.RANDOM_BIOME, false, true));
        assertTrue(DuelWorldManager.shouldRequestArena(DuelMapSelection.Type.BIOME, false, true));
        assertFalse(DuelWorldManager.shouldRequestArena(DuelMapSelection.Type.BIOME, true, true));
        assertFalse(DuelWorldManager.shouldRequestArena(DuelMapSelection.Type.STATIC_ARENA, false, false));
    }

    @Test
    void arenasBelongToOneServer() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = new DatabaseManager(null);
            Field field = DatabaseManager.class.getDeclaredField("connection");
            field.setAccessible(true);
            field.set(database, connection);
            try (Statement st = connection.createStatement()) {
                st.execute("CREATE TABLE duel_arenas (id TEXT PRIMARY KEY)");
                st.execute("INSERT INTO duel_arenas (id) VALUES ('old')");
            }

            database.prepareServerScopedTable("duel_arenas", "duel arena(s)");
            assertEquals("", database.serverIdForNewRows(), "a single server keeps loading everything");

            assertEquals(1, database.adoptUnownedRows("duel_arenas", "alpha"));
            database.setServerScope("beta");
            assertEquals("beta", database.serverIdForNewRows());
            assertTrue(database.isNameTakenElsewhere("duel_arenas", "id", "old"));
            database.setServerScope("alpha");
            assertFalse(database.isNameTakenElsewhere("duel_arenas", "id", "old"));

            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery("SELECT server_id FROM duel_arenas")) {
                assertTrue(rs.next());
                assertEquals("alpha", rs.getString(1));
            }
        }
    }

    @Test
    void cachedStatsAreDroppedWhenAPlayerArrives() throws IOException {
        assertTrue(read("listeners/PlayerJoinQuitListener.java").contains("forgetArenaStats(player.getUniqueId())"));
        String crossServer = read("managers/CrossServerManager.java");
        String reload = crossServer.substring(crossServer.indexOf("private void reloadArrivedPlayer("));
        assertTrue(reload.substring(0, reload.indexOf("public void forgetArenaStats(")).contains("forgetArenaStats(uuid)"),
                "a forfeit is only saved once the server they left lets go of them");
    }
}
