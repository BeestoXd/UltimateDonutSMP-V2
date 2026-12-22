package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.staff.StaffInventorySnapshot;
import com.bx.ultimateDonutSmp2.models.StaffModeState;
import org.bukkit.GameMode;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Staff mode kept one stored inventory per player for the whole network. Turning it on in a second
 * server replaced the first inventory, and turning it off once more restored nothing at all (#353).
 */
class StaffModePerServerTest {

    private static final UUID STAFF = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Test
    void eachServerKeepsItsOwnStateAndSnapshot() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            withServerInTheKey(connection);

            database.setServerScope("alpha");
            enable(database, "alpha");
            insertItem(connection, "alpha", "netherite");

            database.setServerScope("beta");
            assertTrue(database.loadActiveStaffModeStates().isEmpty(), "beta must not take over alpha's staff mode");
            enable(database, "beta");
            insertItem(connection, "beta", "dirt");
            assertTrue(database.deleteStaffModeState(STAFF));
            assertTrue(database.deleteStaffModeSnapshot(STAFF));

            database.setServerScope("alpha");
            assertEquals(1, database.loadActiveStaffModeStates().size());
            assertEquals("netherite", storedItem(connection, "alpha"));
            assertNull(storedItem(connection, "beta"));
        }
    }

    @Test
    void aMissingSnapshotIsNotAnEmptyInventory() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            assertNull(database.loadStaffModeSnapshot(STAFF), "restoring this would clear the player");

            enable(database, "local");
            assertNotNull(database.loadStaffModeSnapshot(STAFF), "they really had nothing on them");
        }
    }

    @Test
    void olderRowsGoToTheServerThatWroteThem() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            enable(database, "Alpha");
            insertItem(connection, "", "netherite");

            database.claimStaffModeRows("beta", "beta-status");
            assertEquals("netherite", storedItem(connection, ""));

            database.claimStaffModeRows("alpha", "crystal");
            assertEquals("netherite", storedItem(connection, "alpha"));
            database.setServerScope("alpha");
            assertEquals(1, database.loadActiveStaffModeStates().size());
        }
    }

    private static void enable(DatabaseManager database, String server) {
        assertTrue(database.saveStaffModeSnapshot(STAFF,
                new StaffInventorySnapshot(new ItemStack[36], new ItemStack[4], null)));
        database.saveStaffModeState(new StaffModeState(STAFF, "Staff", 1L, server, false, false, true,
                false, false, 0, false, GameMode.SURVIVAL));
    }

    private static void insertItem(Connection connection, String server, String data) throws Exception {
        try (Statement st = connection.createStatement()) {
            st.execute("INSERT INTO staff_mode_snapshot_items (staff_uuid, section, slot, item_data, server_id) VALUES ('"
                    + STAFF + "', 'STORAGE', 0, '" + data + "', '" + server + "')");
        }
    }

    private static String storedItem(Connection connection, String server) throws Exception {
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT item_data FROM staff_mode_snapshot_items WHERE server_id = '" + server + "'")) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    /** What the shared MySQL tables look like once the server is part of the key. */
    private static void withServerInTheKey(Connection connection) throws Exception {
        for (String[] table : new String[][] {
                {"staff_mode_states", "staff_uuid"}, {"staff_mode_snapshot_items", "staff_uuid, section, slot"}}) {
            try (Statement st = connection.createStatement()) {
                st.execute("ALTER TABLE " + table[0] + " RENAME TO old_" + table[0]);
                st.execute("CREATE TABLE " + table[0] + " AS SELECT * FROM old_" + table[0] + " WHERE 0");
                st.execute("CREATE UNIQUE INDEX key_" + table[0] + " ON " + table[0] + " (server_id, " + table[1] + ")");
            }
        }
    }

    private static DatabaseManager manager(Connection connection) throws Exception {
        DatabaseManager manager = new DatabaseManager(null);
        Field connectionField = DatabaseManager.class.getDeclaredField("connection");
        connectionField.setAccessible(true);
        connectionField.set(manager, connection);
        for (String step : List.of("createTables", "ensureStaffModeColumns")) {
            Method method = DatabaseManager.class.getDeclaredMethod(step);
            method.setAccessible(true);
            method.invoke(manager);
        }
        return manager;
    }
}
