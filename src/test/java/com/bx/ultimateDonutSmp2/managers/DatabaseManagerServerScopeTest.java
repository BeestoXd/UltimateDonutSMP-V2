package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.models.Home;
import com.bx.ultimateDonutSmp2.models.SpawnerInstance;
import com.bx.ultimateDonutSmp2.models.Team;
import com.bx.ultimateDonutSmp2.utils.LazyLocation;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Two servers named "alpha" and "beta" sharing one database, played out on SQLite. */
class DatabaseManagerServerScopeTest {

    private Server originalServer;

    @BeforeEach
    void installServer() throws Exception {
        originalServer = Bukkit.getServer();
        setServer((Server) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[]{Server.class},
                (instance, method, args) -> switch (method.getName()) {
                    case "getLogger" -> java.util.logging.Logger.getLogger("DatabaseManagerServerScopeTest");
                    case "hashCode" -> System.identityHashCode(instance);
                    case "equals" -> instance == args[0];
                    default -> null;
                }));
    }

    @AfterEach
    void restoreServer() throws Exception {
        setServer(originalServer);
    }

    @Test
    void eachServerLoadsOnlyItsOwnPlacedBlocks() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            database.setServerScope("alpha");
            assertTrue(database.saveCuboid("arena", "world", 0, 0, 0, 10, 10, 10));
            assertTrue(database.savePortal("gate", "Gate", "arena", "SERVER", "beta", true, "", 0, 1500L,
                    "", "world", 0D, 0D, 0D));
            assertTrue(database.saveCrateBlock("world", 1, 64, 1, "common"));
            insertSpawner(connection, "alpha", 5);

            database.setServerScope("beta");
            assertTrue(database.loadCuboids().isEmpty());
            assertTrue(database.loadPortals().isEmpty());
            assertTrue(database.loadCrateBlocks().isEmpty());
            assertTrue(database.loadAllSpawners().isEmpty());

            database.setServerScope("alpha");
            assertEquals(1, database.loadCuboids().size());
            assertEquals(1, database.loadPortals().size());
            assertEquals(1, database.loadCrateBlocks().size());
            assertEquals(1, database.loadAllSpawners().size());
        }
    }

    @Test
    void aNameOrSpotHeldByAnotherServerIsNotTakenOver() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            database.setServerScope("alpha");
            database.saveCuboid("spawn", "world", 0, 0, 0, 1, 1, 1);
            database.saveCrateBlock("world", 3, 70, 3, "rare");

            database.setServerScope("beta");
            assertFalse(database.saveCuboid("spawn", "world", 5, 5, 5, 6, 6, 6));
            assertFalse(database.saveCrateBlock("world", 3, 70, 3, "common"));
            database.deleteCuboid("spawn");
            assertFalse(database.deleteCrateBlock("world", 3, 70, 3));

            assertEquals("alpha", stringColumn(connection, "SELECT server_id FROM cuboids WHERE name = 'spawn'"));
            assertEquals("rare", stringColumn(connection, "SELECT crate_id FROM crate_blocks WHERE x = 3"));
        }
    }

    @Test
    void aSpawnerCanBePlacedWhileTheOldRecordOfThatPlaceIsStillThere() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            database.setServerScope("alpha");
            long old = database.createSpawner(spawner("PIG", 5));

            long placed = database.createSpawner(spawner("COW", 5));

            assertTrue(old > 0 && placed > old);
            assertEquals(List.of("COW"), database.loadAllSpawners().stream()
                    .map(SpawnerInstance::getMobTypeKey).toList());

            database.createSpawner(spawner("PIG", 6));
            assertEquals(2, database.loadAllSpawners().size(), "another place");
        }
    }

    private static SpawnerInstance spawner(String type, int x) {
        return new SpawnerInstance(0L, "world", x, 64, 0, UUID.randomUUID(), "Steve", type, 1L,
                SpawnerInstance.AccessMode.OWNER_ONLY, 0L, 0L, 0L);
    }

    @Test
    void homesWarpsAndTeamHomesRememberTheServerTheyWereSavedOn() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            UUID owner = UUID.randomUUID();
            database.setServerScope("alpha");
            database.saveHome(new Home(owner, "base", new LazyLocation("world", 1, 64, 1, 0F, 0F)));
            database.saveWarp("market", new LazyLocation("world", 2, 64, 2, 0F, 0F));
            Team team = new Team("Donut", owner);
            team.addMember(owner);
            team.setHome(new LazyLocation("world", 3, 64, 3, 0F, 0F));
            database.saveTeam(team);

            database.setServerScope("beta");
            List<Home> homes = database.loadHomes(owner);
            Location warp = database.loadWarps().get("market");
            Team loadedTeam = database.loadTeam("Donut");

            assertEquals("alpha", LazyLocation.serverIdOf(homes.get(0).getLocation()));
            assertEquals("alpha", LazyLocation.serverIdOf(warp));
            assertNotNull(loadedTeam);
            assertEquals("alpha", LazyLocation.serverIdOf(loadedTeam.getHome()));

            // Renaming or re-saving a home from another server must not move it to this one.
            database.saveWarp("market", warp);
            assertEquals("alpha", stringColumn(connection, "SELECT server_id FROM warps WHERE name = 'market'"));
        }
    }

    @Test
    void singleServerModeSavesNoServerAndLoadsEverything() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            insertSpawner(connection, "alpha", 1);
            database.saveCuboid("arena", "world", 0, 0, 0, 1, 1, 1);
            database.saveWarp("hub", new LazyLocation("world", 0, 64, 0, 0F, 0F));

            assertEquals(1, database.loadAllSpawners().size());
            assertEquals("", stringColumn(connection, "SELECT server_id FROM cuboids WHERE name = 'arena'"));
            assertNull(LazyLocation.serverIdOf(database.loadWarps().get("hub")));
        }
    }

    @Test
    void theLegacyOwnerClaimsRowsSavedBeforeCrossServerMode() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            DatabaseManager database = manager(connection);
            database.saveCuboid("old", "world", 0, 0, 0, 1, 1, 1);
            database.saveHome(new Home(UUID.randomUUID(), "base", new LazyLocation("world", 1, 64, 1, 0F, 0F)));
            insertSpawner(connection, "", 9);

            Map<String, Integer> adopted = database.adoptUnownedRows("alpha");

            assertEquals(1, adopted.get("cuboids"));
            assertEquals(1, adopted.get("homes"));
            assertEquals(1, adopted.get("spawners"));
            database.setServerScope("alpha");
            assertEquals(1, database.loadCuboids().size());
            assertTrue(database.adoptUnownedRows("beta").isEmpty(), "a second claim finds nothing left");
        }
    }

    private static void insertSpawner(Connection connection, String serverId, int x) throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO spawners (world, x, y, z, owner_uuid, owner_name, mob_type, "
                    + "stack_amount, access_mode, last_processed_at, created_at, updated_at, server_id) VALUES ('world', "
                    + x + ", 64, 0, '" + UUID.randomUUID() + "', 'Owner', 'ZOMBIE', 1, 'OWNER_ONLY', 0, 0, 0, '"
                    + serverId + "')");
        }
    }

    private static String stringColumn(Connection connection, String sql) throws Exception {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            assertTrue(result.next(), "row exists for " + sql);
            return result.getString(1);
        }
    }

    private static DatabaseManager manager(Connection connection) throws Exception {
        DatabaseManager manager = new DatabaseManager(null);
        Field connectionField = DatabaseManager.class.getDeclaredField("connection");
        connectionField.setAccessible(true);
        connectionField.set(manager, connection);
        for (String step : List.of("createTables", "ensureSpawnerColumns", "ensureServerColumns")) {
            Method method = DatabaseManager.class.getDeclaredMethod(step);
            method.setAccessible(true);
            method.invoke(manager);
        }
        return manager;
    }

    private static void setServer(Server server) throws Exception {
        Field field = Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        field.set(null, server);
    }
}
