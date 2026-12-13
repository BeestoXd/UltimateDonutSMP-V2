package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AmethystCrateRenameTest {

    @Test
    void oldDefaultNamesAreRenamedToTheToolNames() {
        YamlConfiguration crates = new YamlConfiguration();
        crates.set("CRATES.amethyst.REWARDS.amethyst_shovel.DISPLAY.DISPLAY-NAME", "&#9B59B6&lAmethyst Shovel");
        crates.set("CRATES.amethyst.REWARDS.amethyst_drill.DISPLAY.DISPLAY-NAME", "&#9B59B6&lAmethyst Drill");

        assertTrue(ConfigManager.migrateAmethystCrateRewardNames(crates));
        assertEquals("&#9B59B6&lShard Shovel", crates.getString("CRATES.amethyst.REWARDS.amethyst_shovel.DISPLAY.DISPLAY-NAME"));
        assertEquals("&#9B59B6&lShard Pickaxe", crates.getString("CRATES.amethyst.REWARDS.amethyst_drill.DISPLAY.DISPLAY-NAME"));
    }

    @Test
    void namesAnAdminChangedAreLeftAlone() {
        YamlConfiguration crates = new YamlConfiguration();
        crates.set("CRATES.amethyst.REWARDS.amethyst_shovel.DISPLAY.DISPLAY-NAME", "&dMy Shovel");
        assertFalse(ConfigManager.migrateAmethystCrateRewardNames(crates));
        assertEquals("&dMy Shovel", crates.getString("CRATES.amethyst.REWARDS.amethyst_shovel.DISPLAY.DISPLAY-NAME"));
    }

    @Test
    void theBundledCrateAlreadyUsesTheToolNames() throws Exception {
        YamlConfiguration crates = new YamlConfiguration();
        crates.load(Path.of("src/main/resources/crates.yml").toFile());
        assertFalse(ConfigManager.migrateAmethystCrateRewardNames(crates), "nothing left to rename in the shipped file");
        assertEquals("&#9B59B6&lShard Shovel", crates.getString("CRATES.amethyst.REWARDS.amethyst_shovel.DISPLAY.DISPLAY-NAME"));
    }
}
