package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.models.PlayerData;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two servers on one database, played out on SQLite. The upsert differs per dialect
 * ({@code ON CONFLICT} here, {@code ON DUPLICATE KEY} on MySQL) but the order of statements and
 * the balance arithmetic are the same.
 */
class DatabaseManagerSharedBalancesTest {

    @Test
    void paymentFromAnotherServerSurvivesTheHomeServersSave() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = sharedManager(connection);
            UUID uuid = UUID.randomUUID();
            insertPlayer(database, uuid, 1000D, 10L);

            // Server A holds the online player; server B pays them while they are "offline" to B.
            PlayerData onServerA = database.loadPlayer(uuid);
            PlayerData onServerB = database.loadPlayer(uuid);

            onServerB.addMoney(100D);
            onServerB.addShards(5L);
            database.savePlayerBalances(onServerB);

            onServerA.removeMoney(30D);
            onServerA.setKills(7);
            database.savePlayer(onServerA);

            assertEquals(1070D, column(connection, uuid, "money"), 0.0001D);
            assertEquals(15D, column(connection, uuid, "shards"), 0.0001D);
            assertEquals(7D, column(connection, uuid, "kills"), 0.0001D);
            assertEquals(1070D, onServerA.getMoney(), 0.0001D, "the home server's copy picks up the payment");
            assertEquals(15L, onServerA.getShards());
        }
    }

    @Test
    void savingTwiceDoesNotApplyTheSameChangeTwice() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = sharedManager(connection);
            UUID uuid = UUID.randomUUID();
            insertPlayer(database, uuid, 500D, 0L);

            PlayerData data = database.loadPlayer(uuid);
            data.addMoney(250D);
            database.savePlayer(data);
            database.savePlayer(data);

            assertEquals(750D, column(connection, uuid, "money"), 0.0001D);
            assertEquals(750D, data.getMoney(), 0.0001D);
        }
    }

    @Test
    void aNewPlayerIsInsertedWithTheirStartingBalance() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = sharedManager(connection);
            UUID uuid = UUID.randomUUID();
            PlayerData fresh = new PlayerData(uuid, "Newcomer");
            fresh.setMoney(1000D);

            database.savePlayer(fresh);

            assertEquals(1000D, column(connection, uuid, "money"), 0.0001D);
            assertEquals(1000D, fresh.getMoney(), 0.0001D);

            fresh.addMoney(1D);
            database.savePlayer(fresh);
            assertEquals(1001D, column(connection, uuid, "money"), 0.0001D, "the insert counted as synced");
        }
    }

    @Test
    void aBalanceOnlySaveLeavesTheRestOfTheRowAlone() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = sharedManager(connection);
            UUID uuid = UUID.randomUUID();
            insertPlayer(database, uuid, 100D, 0L);

            PlayerData stale = database.loadPlayer(uuid);
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("UPDATE players SET kills = 42 WHERE uuid = '" + uuid + "'");
            }

            stale.addMoney(5D);
            database.savePlayerBalances(stale);

            assertEquals(105D, column(connection, uuid, "money"), 0.0001D);
            assertEquals(42D, column(connection, uuid, "kills"), 0.0001D, "kills written by the home server stay");
        }
    }

    @Test
    void refreshKeepsWhatThisServerHasNotSavedYet() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = sharedManager(connection);
            UUID uuid = UUID.randomUUID();
            insertPlayer(database, uuid, 200D, 0L);

            PlayerData cached = database.loadPlayer(uuid);
            cached.addMoney(20D);
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("UPDATE players SET money = money + 300 WHERE uuid = '" + uuid + "'");
            }

            assertTrue(database.refreshPlayerBalances(cached));
            assertEquals(520D, cached.getMoney(), 0.0001D);

            database.savePlayer(cached);
            assertEquals(520D, column(connection, uuid, "money"), 0.0001D);
        }
    }

    @Test
    void onlyASaveThatMovedABalanceIsAnnounced() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = sharedManager(connection);
            List<UUID> announced = new ArrayList<>();
            database.setBalanceChangeListener(announced::add);
            UUID uuid = UUID.randomUUID();
            insertPlayer(database, uuid, 10D, 0L);
            announced.clear();

            PlayerData data = database.loadPlayer(uuid);
            data.setKills(3);
            database.savePlayer(data);
            assertTrue(announced.isEmpty());

            data.addMoney(1D);
            database.savePlayer(data);
            assertEquals(List.of(uuid), announced);
        }
    }

    @Test
    void aMoneyWipeIsNotAppliedASecondTimeBySaving() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = sharedManager(connection);
            UUID uuid = UUID.randomUUID();
            insertPlayer(database, uuid, 5000D, 40L);
            PlayerData online = database.loadPlayer(uuid);

            // What StatsWipeManager does: reset the live copy, then every row.
            online.setMoney(1000D);
            online.markMoneySynced();
            database.resetAllPlayerMoney(1000D);
            database.savePlayer(online);

            assertEquals(1000D, column(connection, uuid, "money"), 0.0001D);
            assertEquals(40D, column(connection, uuid, "shards"), 0.0001D);
            assertEquals(1000D, online.getMoney(), 0.0001D);
        }
    }

    @Test
    void aPlayerWhoArrivedEarlyTakesTheRowTheOldServerSaved() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = sharedManager(connection);
            UUID uuid = UUID.randomUUID();
            insertPlayer(database, uuid, 100D, 0L);

            // The new server reads the row while the old one still holds the player.
            PlayerData onNewServer = database.loadPlayer(uuid);
            long sessionStart = onNewServer.getSessionStartMillis();
            onNewServer.addMoney(5D);

            // The old server saves its last session afterwards.
            PlayerData onOldServer = database.loadPlayer(uuid);
            onOldServer.setKills(4);
            onOldServer.setBlocksPlaced(12L);
            onOldServer.setScoreboardVisible(false);
            database.savePlayer(onOldServer);

            assertTrue(database.reloadPlayerState(onNewServer));

            assertEquals(4, onNewServer.getKills());
            assertEquals(12L, onNewServer.getBlocksPlaced());
            assertEquals(false, onNewServer.isScoreboardVisible());
            assertEquals(105D, onNewServer.getMoney(), 0.0001D, "the unsaved payment here is kept");
            assertEquals(sessionStart, onNewServer.getSessionStartMillis(), "the session clock here is kept");

            database.savePlayer(onNewServer);
            assertEquals(105D, column(connection, uuid, "money"), 0.0001D);
            assertEquals(4D, column(connection, uuid, "kills"), 0.0001D);
        }
    }

    @Test
    void turningSharedModeOnLaterDoesNotCountEarlierSavesTwice() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = sharedManager(connection);
            database.setSharedBalances(false);
            UUID uuid = UUID.randomUUID();
            insertPlayer(database, uuid, 100D, 3L);

            // Cross-server mode is off while the player plays and gets saved.
            PlayerData online = database.loadPlayer(uuid);
            online.addMoney(50D);
            online.addShards(2L);
            database.savePlayer(online);
            assertEquals(150D, column(connection, uuid, "money"), 0.0001D);

            // A reload turns it on; the next save must not add the 50 and 2 again.
            database.setSharedBalances(true);
            database.savePlayer(online);
            assertEquals(150D, column(connection, uuid, "money"), 0.0001D);
            assertEquals(5D, column(connection, uuid, "shards"), 0.0001D);

            online.addMoney(10D);
            database.savePlayer(online);
            assertEquals(160D, column(connection, uuid, "money"), 0.0001D);
        }
    }

    @Test
    void singleServerModeStillOverwritesTheWholeRow() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = sharedManager(connection);
            database.setSharedBalances(false);
            UUID uuid = UUID.randomUUID();
            insertPlayer(database, uuid, 100D, 0L);

            PlayerData data = database.loadPlayer(uuid);
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("UPDATE players SET money = 999 WHERE uuid = '" + uuid + "'");
            }
            database.savePlayer(data);

            assertEquals(100D, column(connection, uuid, "money"), 0.0001D);
        }
    }

    private static void insertPlayer(DatabaseManager database, UUID uuid, double money, long shards) {
        PlayerData data = new PlayerData(uuid, "Player" + uuid.toString().substring(0, 4));
        data.setMoney(money);
        data.setShards(shards);
        database.savePlayer(data);
    }

    private static double column(Connection connection, UUID uuid, String column) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT " + column + " FROM players WHERE uuid = '" + uuid + "'")) {
            assertTrue(result.next(), "row exists");
            return result.getDouble(1);
        }
    }

    private static DatabaseManager sharedManager(Connection connection) throws Exception {
        DatabaseManager manager = new DatabaseManager(null);
        Field connectionField = DatabaseManager.class.getDeclaredField("connection");
        connectionField.setAccessible(true);
        connectionField.set(manager, connection);
        invoke(manager, "createTables");
        invoke(manager, "ensurePlayerColumns");
        manager.setSharedBalances(true);
        return manager;
    }

    private static void invoke(DatabaseManager manager, String methodName) throws Exception {
        Method method = DatabaseManager.class.getDeclaredMethod(methodName);
        method.setAccessible(true);
        method.invoke(manager);
    }
}
