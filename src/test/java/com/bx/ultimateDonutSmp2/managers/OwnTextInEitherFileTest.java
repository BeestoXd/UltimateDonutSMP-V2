package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Settings that exist in a second place count when the owner changed them (#430). */
class OwnTextInEitherFileTest {

    private final ConfigManager configs = new ConfigManager(null);
    private final YamlConfiguration orders = shipped("orders.yml");
    private final YamlConfiguration spawners = shipped("spawners.yml");

    @BeforeEach
    void useTheShippedFiles() throws Exception {
        set("orders", orders);
        set("spawners", spawners);
    }

    @Test
    void aShippedValueIsNotTheOwners() {
        assertNull(configs.ownText("orders.yml", "GUI.MY_ORDERS.TITLE"));
        assertNull(configs.ownValue("spawners.yml", "GUI.MAIN_MENU.SIZE"));
        assertNull(configs.ownText("orders.yml", "GUI.MY_ORDERS"), "a section is not a value");
        assertNull(configs.ownText("orders.yml", "GUI.DOES_NOT_EXIST.TITLE"));
    }

    @Test
    void aChangedValueIs() {
        orders.set("GUI.MY_ORDERS.TITLE", "&8My wishes");
        spawners.set("GUI.MAIN_MENU.SIZE", 36);

        assertEquals("&8My wishes", configs.ownText("orders.yml", "GUI.MY_ORDERS.TITLE"));
        assertEquals(36, configs.ownValue("spawners.yml", "GUI.MAIN_MENU.SIZE"));
    }

    @Test
    void theOwnersTextBeatsTheLanguageFile() {
        LanguageManager language = new LanguageManager(null);

        assertEquals("Order 7", language.ownOrText("Order {id}", "ORDERS.TITLE", "fallback", "{id}", "7"));
        assertEquals("fallback", language.ownOrText(null, "ORDERS.TITLE", "fallback"));
    }

    private void set(String name, YamlConfiguration value) throws Exception {
        Field field = ConfigManager.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(configs, value);
    }

    private static YamlConfiguration shipped(String name) {
        return YamlConfiguration.loadConfiguration(new File("src/main/resources/" + name));
    }
}
