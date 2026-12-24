package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.models.FollowEntry;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who follows whom, how many that are, and what a follower wants to hear about (#454). */
class FollowStorageTest {

    private static final UUID ANNA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID BEN = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID CARL = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Test
    void aFollowFromBeforeTheUpdateKeepsItsSwitches() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager manager = withOldTable(connection);
            try (Statement statement = connection.createStatement()) {
                statement.execute("INSERT INTO player_friends (follower_uuid, followed_uuid, created_at) VALUES ('"
                        + ANNA + "', '" + BEN + "', 1)");
            }
            manager.ensureColumnExists("player_friends", "payment_alerts_enabled", "INTEGER NOT NULL DEFAULT 1");

            FollowEntry old = manager.loadFollowsByFollower(ANNA).get(0);
            assertFalse(old.transactionsEnabled());
            assertTrue(old.paymentAlertsEnabled());
        }
    }

    @Test
    void aNewFollowHearsAboutSalesAndPayments() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager manager = withOldTable(connection);
            manager.ensureColumnExists("player_friends", "payment_alerts_enabled", "INTEGER NOT NULL DEFAULT 1");

            assertTrue(manager.addFollow(ANNA, BEN, "Ben", 5L));

            FollowEntry entry = manager.loadFollowsByFollower(ANNA).get(0);
            assertEquals(new FollowEntry(ANNA, BEN, "Ben", true, true, true, true, false, true, true, 5L), entry);
        }
    }

    @Test
    void everySwitchIsSavedInItsOwnColumn() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager manager = withOldTable(connection);
            manager.ensureColumnExists("player_friends", "payment_alerts_enabled", "INTEGER NOT NULL DEFAULT 1");
            manager.addFollow(ANNA, BEN, "Ben", 5L);

            for (int on = 0; on < 7; on++) {
                boolean[] value = new boolean[7];
                value[on] = true;
                assertTrue(manager.updateFollowSettings(ANNA, BEN,
                        value[0], value[1], value[2], value[3], value[4], value[5], value[6]));
                assertEquals(new FollowEntry(ANNA, BEN, "Ben",
                                value[0], value[1], value[2], value[3], value[4], value[5], value[6], 5L),
                        manager.loadFollowsByFollowed(BEN).get(0));
            }
        }
    }

    @Test
    void followersAreCounted() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager manager = withOldTable(connection);
            for (List<UUID> pair : List.of(List.of(ANNA, BEN), List.of(CARL, BEN), List.of(BEN, ANNA))) {
                manager.addFollow(pair.get(0), pair.get(1), "Somebody", 1L);
            }

            assertEquals(2, manager.countFollowers(BEN));
            assertEquals(0, manager.countFollowers(CARL));
            assertEquals(0, manager.countFollowers(null));
            assertEquals(Map.of(BEN, 2, ANNA, 1), manager.loadFollowerCounts());
        }
    }

    private static DatabaseManager withOldTable(Connection connection) throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE player_friends (
                        follower_uuid TEXT NOT NULL,
                        followed_uuid TEXT NOT NULL,
                        followed_name_snapshot TEXT,
                        transactions_enabled INTEGER NOT NULL DEFAULT 0,
                        messages_enabled INTEGER NOT NULL DEFAULT 1,
                        payments_enabled INTEGER NOT NULL DEFAULT 1,
                        activity_enabled INTEGER NOT NULL DEFAULT 1,
                        tpa_auto_accept_enabled INTEGER NOT NULL DEFAULT 0,
                        teleport_requests_enabled INTEGER NOT NULL DEFAULT 1,
                        created_at INTEGER NOT NULL,
                        PRIMARY KEY (follower_uuid, followed_uuid)
                    )
                    """);
        }
        DatabaseManager manager = new DatabaseManager(null);
        Field field = DatabaseManager.class.getDeclaredField("connection");
        field.setAccessible(true);
        field.set(manager, connection);
        return manager;
    }
}
