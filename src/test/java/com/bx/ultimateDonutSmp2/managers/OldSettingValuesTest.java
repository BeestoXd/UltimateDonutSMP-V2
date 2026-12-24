package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The setting names in a file are updated for the owner, the values are not. These values name
 * another setting, so the old spelling has to keep working.
 */
class OldSettingValuesTest {

    @Test
    void sortListFromAnOlderInstallKeepsItsOrder() {
        YamlConfiguration prices = new YamlConfiguration();
        prices.createSection("BLOCKS");
        prices.createSection("GEAR");
        prices.createSection("CROPS");

        assertEquals(List.of("GEAR", "CROPS", "BLOCKS"),
                WorthManager.categoryOrder(List.of("ARMOR_AND_TOOLS", "CROPS"), prices));
        assertEquals(List.of("CROPS", "GEAR", "BLOCKS"),
                WorthManager.categoryOrder(List.of("CROPS", "GEAR"), prices));
        assertEquals(List.of("BLOCKS", "GEAR", "CROPS"), WorthManager.categoryOrder(List.of(), prices));
    }

    @Test
    void shopCategoryStillFindsTheShardPageByItsOldName() {
        assertEquals("SHARD-STORE", ShopManager.normalizeMenuSection("{shard-menu}", "SHARD"));
        assertEquals("SHARD-STORE", ShopManager.normalizeMenuSection(null, "SHARD"));
        assertEquals("END-MENU", ShopManager.normalizeMenuSection("END-MENU", "END"), "a page the owner named");
        assertEquals("FARM-MENU", ShopManager.normalizeMenuSection("", "FARM"));
    }
}
