package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.models.Bounty;
import com.bx.ultimateDonutSmp2.models.Team;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The database writes that several servers can make to the same rows without losing any. */
class DatabaseManagerSharedNetworkDataTest {

    @Test
    void bountiesPlacedFromTwoServersAddUp() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            UUID target = UUID.randomUUID();
            UUID firstPlacer = UUID.randomUUID();
            UUID secondPlacer = UUID.randomUUID();

            assertEquals(100D, database.addToBounty(target, 100D, firstPlacer), 0.0001D);
            assertEquals(150D, database.addToBounty(target, 50D, secondPlacer), 0.0001D);

            Bounty stored = database.loadBounty(target);
            assertNotNull(stored);
            assertEquals(150D, stored.getAmount(), 0.0001D);
            assertEquals(secondPlacer, stored.getPlacerUuid());
        }
    }

    @Test
    void aBountyCanOnlyBeTakenOnce() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            UUID target = UUID.randomUUID();
            database.addToBounty(target, 250D, UUID.randomUUID());

            assertEquals(250D, database.takeBounty(target), 0.0001D);
            assertTrue(database.takeBounty(target) < 0D);
            assertNull(database.loadBounty(target));
        }
    }

    @Test
    void crateKeysGrantedTwiceBothArrive() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            UUID player = UUID.randomUUID();

            assertEquals(3, database.addCrateKeys(player, "common", 3));
            assertEquals(5, database.addCrateKeys(player, "common", 2));
            assertEquals(5, database.getCrateKeyAmount(player, "common"));
        }
    }

    @Test
    void crateKeysAreNotTakenBelowZero() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            UUID player = UUID.randomUUID();
            database.addCrateKeys(player, "rare", 2);

            assertFalse(database.removeCrateKeys(player, "rare", 3));
            assertEquals(2, database.getCrateKeyAmount(player, "rare"));
            assertTrue(database.removeCrateKeys(player, "rare", 2));
            assertEquals(0, database.getCrateKeyAmount(player, "rare"));
            assertEquals(0, rowCount(connection, "player_crate_keys"), "an emptied balance leaves no row behind");
            assertFalse(database.removeCrateKeys(player, "rare", 1));
        }
    }

    @Test
    void aTeamReloadsByNameWhateverTheCase() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            UUID leader = UUID.randomUUID();
            UUID member = UUID.randomUUID();
            Team team = new Team("Donut", leader);
            team.addMember(leader);
            team.addMember(member);
            database.saveTeam(team);

            Team loaded = database.loadTeam("donut");

            assertNotNull(loaded);
            assertEquals("Donut", loaded.getName());
            assertEquals(leader, loaded.getLeaderUuid());
            assertTrue(loaded.getMemberUuids().contains(member));

            database.deleteTeam("Donut");
            assertNull(database.loadTeam("Donut"));
        }
    }

    private static int rowCount(Connection connection, String table) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            result.next();
            return result.getInt(1);
        }
    }

    private static DatabaseManager manager(Connection connection) throws Exception {
        DatabaseManager manager = new DatabaseManager(null);
        Field connectionField = DatabaseManager.class.getDeclaredField("connection");
        connectionField.setAccessible(true);
        connectionField.set(manager, connection);
        Method createTables = DatabaseManager.class.getDeclaredMethod("createTables");
        createTables.setAccessible(true);
        createTables.invoke(manager);
        return manager;
    }
}
