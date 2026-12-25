package com.bx.ultimateDonutSmp2.managers;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DuelWorldManagerTest {

    private static final String VANILLA_POOL = "MAP_SOURCES.RANDOM_BIOMES.VANILLA_POOL.";

    private static YamlConfiguration bundledDuels() {
        return YamlConfiguration.loadConfiguration(new File("src/main/resources/duels.yml"));
    }

    @Test
    void bundledConfigDefinesWaterLimitDefaults() {
        YamlConfiguration duels = bundledDuels();
        assertEquals(40, duels.getInt(VANILLA_POOL + "MAX_WATER_PERCENT"));
        assertEquals(5, duels.getInt(VANILLA_POOL + "MAX_TERRAIN_ATTEMPTS"));
    }

    @Test
    void flatDuelWorldsSayWhichLayersTheyHave() {
        JsonObject settings = JsonParser.parseString(DuelWorldManager.FLAT_WORLD_SETTINGS).getAsJsonObject();
        assertEquals(3, settings.getAsJsonArray("layers").size(), "Spigot logs an error for a flat world without layers");
        assertEquals("minecraft:plains", settings.get("biome").getAsString());
    }

    @Test
    void waterLimitIsClampedToAPercentage() {
        assertEquals(0, DuelWorldManager.normalizeMaxWaterPercent(-20));
        assertEquals(40, DuelWorldManager.normalizeMaxWaterPercent(40));
        assertEquals(100, DuelWorldManager.normalizeMaxWaterPercent(250));
    }

    @Test
    void terrainAttemptsAlwaysAllowAtLeastOneGeneration() {
        assertEquals(1, DuelWorldManager.normalizeMaxTerrainAttempts(-3));
        assertEquals(1, DuelWorldManager.normalizeMaxTerrainAttempts(0));
        assertEquals(5, DuelWorldManager.normalizeMaxTerrainAttempts(5));
        assertEquals(20, DuelWorldManager.normalizeMaxTerrainAttempts(500));
    }

    @Test
    void waterPercentRoundsToTheNearestWholePercent() {
        assertEquals(0, DuelWorldManager.waterPercent(0, 0));
        assertEquals(0, DuelWorldManager.waterPercent(0, 625));
        assertEquals(50, DuelWorldManager.waterPercent(312, 625));
        assertEquals(100, DuelWorldManager.waterPercent(625, 625));
    }

    @Test
    void oceanArenasAreRejectedWhileShallowPondsAreKept() {
        assertTrue(DuelWorldManager.isArenaTooWatery(95, 40));
        assertTrue(DuelWorldManager.isArenaTooWatery(41, 40));
        assertFalse(DuelWorldManager.isArenaTooWatery(40, 40));
        assertFalse(DuelWorldManager.isArenaTooWatery(12, 40));
    }

    @Test
    void aFullyPermissiveLimitNeverRejectsAnArena() {
        assertFalse(DuelWorldManager.isArenaTooWatery(100, 100));
    }

    @Test
    void generatedWorldsAreNotCreatedJustToKeepAnIdlePoolWarm() {
        assertFalse(DuelWorldManager.shouldPrepareGeneratedPool(false, false));
        assertTrue(DuelWorldManager.shouldPrepareGeneratedPool(true, false));
        assertTrue(DuelWorldManager.shouldPrepareGeneratedPool(false, true));
        assertTrue(DuelWorldManager.shouldPrepareGeneratedPool(true, true));
    }

    @Test
    void sampleStepGrowsWithTheArenaSoLargeArenasStayCheapToScan() {
        assertEquals(4, DuelWorldManager.arenaSampleStep(16));
        assertEquals(4, DuelWorldManager.arenaSampleStep(48));
        assertEquals(8, DuelWorldManager.arenaSampleStep(128));
        assertEquals(16, DuelWorldManager.arenaSampleStep(256));
    }

    @Test
    void duelPoolSizeKeysAreNotPresentInConfigOrDocumentation() throws Exception {
        YamlConfiguration duels = bundledDuels();
        assertFalse(duels.contains("MAP_SOURCES.RANDOM_BIOMES.FLAT_POOL.SIZE"));
        assertFalse(duels.contains("MAP_SOURCES.RANDOM_BIOMES.VANILLA_POOL.SIZE"));

        String wiki = java.nio.file.Files.readString(new File("docs/wiki/Config-duels.yml.md").toPath());
        assertFalse(wiki.contains("MAP_SOURCES.RANDOM_BIOMES.FLAT_POOL.SIZE"));
        assertFalse(wiki.contains("MAP_SOURCES.RANDOM_BIOMES.VANILLA_POOL.SIZE"));
    }
}
