package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerWipeManagerTest {

    @Test
    void acceptsOnlyDirectSafeWorldNames() {
        assertTrue(ServerWipeManager.isSafeWorldName("resource_world"));
        assertTrue(ServerWipeManager.isSafeWorldName("resource-nether.2"));
        assertFalse(ServerWipeManager.isSafeWorldName("../world"));
        assertFalse(ServerWipeManager.isSafeWorldName("folder/world"));
        assertFalse(ServerWipeManager.isSafeWorldName("world\\nether"));
    }

    @Test
    void normalizesAndDeduplicatesWorldNames() {
        assertEquals(
                List.of("Resource", "resource_nether"),
                ServerWipeManager.normalizeWorldNames(List.of(" Resource ", "resource", "resource_nether", ""))
        );
    }

    @Test
    void expiresConfirmationTokensUsingConfiguredTtl() {
        assertFalse(ServerWipeManager.isTokenExpired(1_000L, 5_999L, 5_000L));
        assertTrue(ServerWipeManager.isTokenExpired(1_000L, 6_001L, 5_000L));
        assertTrue(ServerWipeManager.isTokenExpired(0L, 1_000L, 5_000L));
    }

    @Test
    void protectedWorldsComeOnlyFromConfig() {
        assertEquals(Set.of(), ServerWipeManager.configuredProtectedWorlds(List.of()));
        assertEquals(Set.of(), ServerWipeManager.configuredProtectedWorlds(List.of(" ", "")));
        assertEquals(
                Set.of("spawn", "lobby"),
                ServerWipeManager.configuredProtectedWorlds(List.of(" spawn ", "lobby", "SPAWN"))
        );

        Set<String> empty = ServerWipeManager.configuredProtectedWorlds(List.of());
        assertFalse(empty.contains("world"));
        assertFalse(empty.contains("world_nether"));
        assertFalse(empty.contains("world_the_end"));
    }

    @Test
    void aWorldWithItsOwnLevelFileGoesAsAWhole(@TempDir Path server) throws Exception {
        Path end = Files.createDirectories(server.resolve("world_the_end"));
        Files.createFile(end.resolve("level.dat"));

        assertEquals(List.of(end), ServerWipeManager.pathsToReset(end));
    }

    @Test
    void aWorldInsideTheMainOneLeavesTheOthersAlone(@TempDir Path server) throws Exception {
        Path level = Files.createDirectories(server.resolve("world"));
        Files.createFile(level.resolve("level.dat"));
        Path dimensions = level.resolve("dimensions").resolve("minecraft");
        Path end = Files.createDirectories(dimensions.resolve("the_end"));
        Path overworld = Files.createDirectories(dimensions.resolve("overworld"));

        assertEquals(List.of(end), ServerWipeManager.pathsToReset(end));
        assertEquals(List.of(overworld, level.resolve("level.dat"), level.resolve("level.dat_old")),
                ServerWipeManager.pathsToReset(overworld), "the seed is in the shared level file");
    }

    @Test
    void findsAWorldThatIsNotLoaded(@TempDir Path server) throws Exception {
        Path level = Files.createDirectories(server.resolve("world"));
        Path inside = Files.createDirectories(level.resolve("dimensions").resolve("minecraft").resolve("mining"));
        Path own = Files.createDirectories(server.resolve("Events"));

        assertEquals(own, ServerWipeManager.findWorldFolder(server, level, "Events"));
        assertEquals(inside, ServerWipeManager.findWorldFolder(server, level, "Mining"));
        assertNull(ServerWipeManager.findWorldFolder(server, level, "nothing"));
    }

    @Test
    void readsMarkersFromBeforeThePathsWereNoted() {
        YamlConfiguration old = new YamlConfiguration();
        old.set("WORLDS", List.of("world_the_end", "../world"));
        YamlConfiguration current = new YamlConfiguration();
        current.set("WORLDS", List.of("world_the_end"));
        current.set("PATHS", List.of("world/dimensions/minecraft/the_end"));

        assertEquals(List.of("world_the_end"), ServerWipeManager.pathsOf(old));
        assertEquals(List.of("world/dimensions/minecraft/the_end"), ServerWipeManager.pathsOf(current));
    }

    @Test
    void movesWorldFolderOnlyWhenTheOriginalIsStillInPlace() {
        assertTrue(ServerWipeManager.shouldMoveWorldFolder(true, false));
        assertFalse(ServerWipeManager.shouldMoveWorldFolder(true, true));
        assertFalse(ServerWipeManager.shouldMoveWorldFolder(false, false));
        assertFalse(ServerWipeManager.shouldMoveWorldFolder(false, true));
    }
}
