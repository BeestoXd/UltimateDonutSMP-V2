package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.managers.FeatureManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuickBuyCommandTest {

    @Test
    void pluginYmlDeclaresQuickBuyCommandAliasAndPermission() throws Exception {
        YamlConfiguration plugin = new YamlConfiguration();
        plugin.options().pathSeparator('/');
        plugin.load(new File("src/main/resources/plugin.yml"));

        assertNotNull(plugin.getConfigurationSection("commands/quickbuy"),
                "plugin.yml must declare /quickbuy");
        assertEquals("ultimatedonutsmp2.command.quickbuy",
                plugin.getString("commands/quickbuy/permission"));
        assertTrue(plugin.getStringList("commands/quickbuy/aliases").contains("qb"),
                "plugin.yml must declare /qb alias for /quickbuy");
        assertEquals("true", String.valueOf(plugin.get("permissions/ultimatedonutsmp2.command.quickbuy/default")));
        assertTrue(plugin.getBoolean("permissions/ultimatedonutsmp2.command.*/children/ultimatedonutsmp2.command.quickbuy"));
    }

    @Test
    void featureManagerMapsQuickBuyAndAliasToShopFeature() {
        assertArrayEquals(new FeatureManager.Feature[]{FeatureManager.Feature.SHOP},
                FeatureManager.featuresForCommand("quickbuy"));
        assertArrayEquals(new FeatureManager.Feature[]{FeatureManager.Feature.SHOP},
                FeatureManager.featuresForCommand("qb"));
    }
}
