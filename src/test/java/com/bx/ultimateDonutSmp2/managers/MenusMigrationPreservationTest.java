package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenusMigrationPreservationTest {

    @Test
    void spawnAndAfkAreasAreProtectedFromBundledDefaultOverwrites() {
        assertTrue(ConfigManager.isUserManagedBundledPath("menus.yml", "SPAWN-PICKER-MENU.AREAS.1.SLOT"));
        assertTrue(ConfigManager.isUserManagedBundledPath("menus.yml", "SPAWN-PICKER-MENU.AREAS.1.LOCATION"));
        assertTrue(ConfigManager.isUserManagedBundledPath("menus.yml", "SPAWN-PICKER-MENU.AREAS.custom_spawn.DISPLAY-NAME"));

        assertTrue(ConfigManager.isUserManagedBundledPath("menus.yml", "AFK-PICKER-MENU.AREAS.1.SLOT"));
        assertTrue(ConfigManager.isUserManagedBundledPath("menus.yml", "AFK-PICKER-MENU.AREAS.1.LOCATION"));
        assertTrue(ConfigManager.isUserManagedBundledPath("menus.yml", "AFK-PICKER-MENU.AREAS.custom_afk.CUBOID"));
    }

    @Test
    void detectsOnlyPlaceholderAreasInFreshBundledMenuConfig() throws Exception {
        YamlConfiguration bundled = new YamlConfiguration();
        bundled.load(Path.of("src/main/resources/menus.yml").toFile());

        assertTrue(ConfigManager.hasOnlyPlaceholderAreas(bundled, "SPAWN-PICKER-MENU"),
                "Bundled default SPAWN-PICKER-MENU should only have placeholders");
        assertTrue(ConfigManager.hasOnlyPlaceholderAreas(bundled, "AFK-PICKER-MENU"),
                "Bundled default AFK-PICKER-MENU should only have placeholders");
    }

    @Test
    void detectsCustomConfiguredAreasWhenValidLocationsArePresent() throws Exception {
        String yamlContent = """
                SPAWN-PICKER-MENU:
                  AREAS:
                    '1':
                      SLOT: 0
                      CUBOID: main_spawn
                      LOCATION: world,100.0,65.0,200.0,0.0,0.0
                AFK-PICKER-MENU:
                  AREAS:
                    '1':
                      SLOT: 0
                      CUBOID: afk_zone
                      LOCATION: afk_world,0.5,70.0,0.5,90.0,0.0
                """;

        YamlConfiguration config = new YamlConfiguration();
        config.load(new StringReader(yamlContent));

        assertFalse(ConfigManager.hasOnlyPlaceholderAreas(config, "SPAWN-PICKER-MENU"),
                "SPAWN-PICKER-MENU with real coordinates should not be marked as placeholder only");
        assertFalse(ConfigManager.hasOnlyPlaceholderAreas(config, "AFK-PICKER-MENU"),
                "AFK-PICKER-MENU with real coordinates should not be marked as placeholder only");
        assertTrue(ConfigManager.hasCustomAreas(config, "SPAWN-PICKER-MENU"));
        assertTrue(ConfigManager.hasCustomAreas(config, "AFK-PICKER-MENU"));
    }
}
