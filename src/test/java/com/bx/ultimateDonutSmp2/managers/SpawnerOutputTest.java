package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How much spawners give and hold on a new server (#453). */
class SpawnerOutputTest {

    @Test
    void newServersGetDonutSmpAmountsPerMinute() throws Exception {
        YamlConfiguration spawners = new YamlConfiguration();
        spawners.load(Path.of("src/main/resources/spawners.yml").toFile());

        assertEquals(60, spawners.getInt("SETTINGS.GENERATION_INTERVAL_SECONDS"));
        assertEquals(1D, average(spawners, "SKELETON", "BONE"));
        assertEquals(0.5D, average(spawners, "SKELETON", "ARROW"));
        assertEquals(1D, average(spawners, "IRON_GOLEM", "IRON_INGOT"));
        assertEquals(9.5D, average(spawners, "BLAZE", "BLAZE_POWDER"));
        assertEquals(5D, average(spawners, "SPIDER", "STRING"));
        assertEquals(2D, average(spawners, "CREEPER", "GUNPOWDER"));
        assertEquals(2D, average(spawners, "PIGLIN", "GOLD_NUGGET"));
        assertEquals(5D, average(spawners, "PIGLIN", "ROTTEN_FLESH"));
        assertEquals(2D, average(spawners, "COW", "BEEF"));
        assertEquals(2D, average(spawners, "PIG", "PORKCHOP"));
        assertEquals(2D, average(spawners, "ZOMBIE", "ROTTEN_FLESH"));
    }

    @Test
    void onNewServersEverybodyCanUseASpawner() throws Exception {
        YamlConfiguration spawners = new YamlConfiguration();
        spawners.load(Path.of("src/main/resources/spawners.yml").toFile());

        assertEquals("PUBLIC", spawners.getString("SETTINGS.ACCESS_MODE"));
        assertTrue(spawners.getBoolean("SETTINGS.ALLOW_SPAWNER_STEAL"));
        assertEquals(45, spawners.getInt("SETTINGS.STORAGE_STACKS_PER_SPAWNER"));
    }

    @Test
    void aPileHoldsAsMuchAsItsSpawnersTogether() {
        assertEquals(2_880L, SpawnerManager.stackedStorageCapacity(1L, 45));
        assertEquals(319_680L, SpawnerManager.stackedStorageCapacity(111L, 45));
        assertEquals(2_880L, SpawnerManager.stackedStorageCapacity(0L, 45));
        assertEquals(Long.MAX_VALUE, SpawnerManager.stackedStorageCapacity(Long.MAX_VALUE / 2, 45));
    }

    @Test
    void theRestOfTheSpaceIsSharedBetweenTheLoot() {
        assertEquals(Map.of(Material.BONE, 20L, Material.ARROW, 10L), limited(20L, 10L, 30L));
        assertEquals(Map.of(Material.BONE, 10L, Material.ARROW, 5L), limited(20L, 10L, 15L));
        assertEquals(Map.of(Material.BONE, 1L, Material.ARROW, 0L), limited(20L, 10L, 1L));
        assertEquals(Map.of(Material.BONE, 5L, Material.ARROW, 2L), limited(20L, 10L, 7L));
        assertEquals(Map.of(Material.BONE, 0L, Material.ARROW, 0L), limited(20L, 10L, 0L));
        assertEquals(Map.of(Material.BONE, 0L, Material.ARROW, 0L), limited(20L, 10L, -500L));
    }

    private static Map<Material, Long> limited(long bones, long arrows, long space) {
        Map<Material, Long> loot = new LinkedHashMap<>();
        loot.put(Material.BONE, bones);
        loot.put(Material.ARROW, arrows);
        SpawnerManager.limitToSpace(loot, space);
        return loot;
    }

    private static double average(ConfigurationSection spawners, String type, String drop) {
        ConfigurationSection section = spawners.getConfigurationSection("TYPES." + type + ".DROPS." + drop);
        return (section.getInt("MIN") + section.getInt("MAX")) / 2D * section.getDouble("CHANCE")
                * spawners.getInt("TYPES." + type + ".BASE_ITEMS_PER_CYCLE");
    }
}
