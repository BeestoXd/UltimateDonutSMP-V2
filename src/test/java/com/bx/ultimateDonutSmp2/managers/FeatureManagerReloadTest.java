package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.FeatureManager.Feature;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A switch under FEATURES in config.yml has to count after a reload (#472). */
class FeatureManagerReloadTest {

    @Test
    void aSwitchThatWasEditedInTheFileCountsAfterTheReload() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("FEATURES.TEAMS.ENABLED", false);
        config.set("FEATURES.DUELS.ENABLED", true);
        FeatureManager features = withConfig(config);
        assertFalse(features.isEnabled(Feature.TEAMS));
        assertTrue(features.isEnabled(Feature.DUELS));

        config.set("FEATURES.TEAMS.ENABLED", true);

        assertEquals(List.of(Feature.TEAMS), features.reload());
        assertTrue(features.isEnabled(Feature.TEAMS));
        assertTrue(features.isEnabled(Feature.DUELS));
        assertEquals(List.of(), features.reload());
    }

    private static FeatureManager withConfig(YamlConfiguration config) throws Exception {
        UltimateDonutSmp2 plugin = (UltimateDonutSmp2) ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(UltimateDonutSmp2.class, Object.class.getConstructor())
                .newInstance();
        ConfigManager configManager = new ConfigManager(plugin);
        set(ConfigManager.class, configManager, "config", config);
        set(UltimateDonutSmp2.class, plugin, "configManager", configManager);
        return new FeatureManager(plugin);
    }

    private static void set(Class<?> type, Object target, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
