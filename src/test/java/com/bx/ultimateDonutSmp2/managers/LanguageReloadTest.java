package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginLogger;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A reload stops the server while it reads, so it only reads the language files that changed. */
class LanguageReloadTest {

    @TempDir
    Path folder;

    private LanguageManager manager;
    private ConfigManager configs;

    @BeforeEach
    void startWithTheShippedFiles() throws Exception {
        UltimateDonutSmp2 plugin = (UltimateDonutSmp2) ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(UltimateDonutSmp2.class, Object.class.getConstructor())
                .newInstance();
        set(JavaPlugin.class, plugin, "dataFolder", folder.toFile());
        set(JavaPlugin.class, plugin, "classLoader", getClass().getClassLoader());
        Logger logger = Logger.getAnonymousLogger();
        set(JavaPlugin.class, plugin, "server", Proxy.newProxyInstance(
                Server.class.getClassLoader(), new Class<?>[]{Server.class},
                (proxy, method, args) -> method.getName().equals("getLogger") ? logger : null));
        set(JavaPlugin.class, plugin, "description",
                new PluginDescriptionFile("UltimateDonutSmp2", "1.0", UltimateDonutSmp2.class.getName()));
        set(JavaPlugin.class, plugin, "logger", new PluginLogger(plugin));
        configs = new ConfigManager(plugin);
        set(ConfigManager.class, configs, "config", new YamlConfiguration());
        set(ConfigManager.class, configs, "menus", new YamlConfiguration());
        set(UltimateDonutSmp2.class, plugin, "configManager", configs);
        manager = new LanguageManager(plugin);
        manager.load();
        manager.load();
    }

    @Test
    void onlyAChangedFileIsReadAgain() throws Exception {
        YamlConfiguration german = language("de_DE");
        YamlConfiguration spanish = language("es_ES");
        Path file = folder.resolve("languages/es_ES.yml");
        String text = Files.readString(file);
        Files.writeString(file, text.replaceFirst("NAME: .*", "NAME: Mi idioma"));

        manager.load();

        assertSame(german, language("de_DE"));
        assertNotSame(spanish, language("es_ES"));
        assertEquals("Mi idioma", language("es_ES").getString("META.NAME"));
    }

    @Test
    void aDeletedFileComesBack() throws Exception {
        Path file = folder.resolve("languages/fr_FR.yml");
        Files.delete(file);

        manager.load();

        assertTrue(Files.exists(file));
        assertEquals("Français", language("fr_FR").getString("META.NAME"));
    }

    @Test
    void aNewTextInAConfigFileGoesIntoEveryLanguageFile() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.set("MY-MENU.TITLE", "&8My menu");
        set(ConfigManager.class, configs, "menus", menus);

        manager.load();

        assertEquals("&8My menu", language("de_DE").getString("MENUS.MY-MENU.TITLE"));
    }

    @SuppressWarnings("unchecked")
    private YamlConfiguration language(String locale) throws Exception {
        Field field = LanguageManager.class.getDeclaredField("languages");
        field.setAccessible(true);
        return ((Map<String, YamlConfiguration>) field.get(manager)).get(locale);
    }

    private static void set(Class<?> owner, Object instance, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(instance, value);
    }
}
