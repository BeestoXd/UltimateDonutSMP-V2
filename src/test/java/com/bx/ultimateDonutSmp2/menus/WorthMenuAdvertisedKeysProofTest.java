package com.bx.ultimateDonutSmp2.menus;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorthMenuAdvertisedKeysProofTest {

    private static final Path MENUS_YAML = Path.of("src/main/resources/menus.yml");
    private static final Path WIKI = Path.of("docs/wiki/Config-menus.yml.md");
    private static final Path MENU_SOURCE = Path.of("src/main/java/com/bx/ultimateDonutSmp2/menus/WorthMenu.java");
    private static final Path MANAGER_SOURCE = Path.of("src/main/java/com/bx/ultimateDonutSmp2/managers/WorthManager.java");

    @Test
    void bundledYamlShipsTheAdvertisedKeys() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.load(MENUS_YAML.toFile());

        assertEquals("&8What Items Are Worth (Page {page})", menus.getString("PRICE-LIST-MENU.TITLE"));
        assertEquals("&7Worth: &a${price}", menus.getString("PRICE-LIST-MENU.FORMAT"));
        assertEquals("&fSort", menus.getString("PRICE-LIST-MENU.ORDER-BUTTON.TITLE"));
        assertEquals("CAULDRON", menus.getString("PRICE-LIST-MENU.ORDER-BUTTON.MATERIAL"));
    }

    @Test
    void worthMenuSectionMustHaveJavaReaders() throws Exception {
        String wiki = Files.readString(WIKI, StandardCharsets.UTF_8);
        assertTrue(
                wiki.contains("`PRICE-LIST-MENU.TITLE`")
                        && wiki.contains("`PRICE-LIST-MENU.FORMAT`")
                        && wiki.contains("Each entry under `PRICE-LIST-MENU`")
                        && wiki.contains("  ORDER-BUTTON:"),
                "Config-menus.yml.md tables PRICE-LIST-MENU keys as live layout"
        );

        String menuSource = Files.readString(MENU_SOURCE, StandardCharsets.UTF_8);
        String managerSource = Files.readString(MANAGER_SOURCE, StandardCharsets.UTF_8);
        String combinedSource = menuSource + "\n" + managerSource;

        assertTrue(
                combinedSource.contains("PRICE-LIST-MENU.TITLE"),
                "Config-menus.yml.md tables PRICE-LIST-MENU.TITLE as a live chest title"
        );
        assertTrue(
                combinedSource.contains("PRICE-LIST-MENU.FORMAT"),
                "Config-menus.yml.md tables PRICE-LIST-MENU.FORMAT as live format"
        );
        for (String button : List.of("PREVIOUS-PAGE", "ORDER", "RELOAD", "FILTER", "NEXT-PAGE")) {
            assertTrue(combinedSource.contains('"' + button + "-BUTTON\""),
                    "Config-menus.yml.md tables PRICE-LIST-MENU." + button + "-BUTTON as a live button");
        }
    }

    /** The bottom row of /worth on donutsmp.net in December 2026. */
    @Test
    void newServersHaveTheButtonsOfDonutSmp() throws Exception {
        YamlConfiguration worth = new YamlConfiguration();
        worth.load(Path.of("src/main/resources/worth.yml").toFile());

        assertEquals("PRICE_HIGH_TO_LOW", worth.getString("BROWSER.DEFAULT-SORT"));
        assertEquals(List.of(0, 3, 4, 5, 8, -1, -1),
                Stream.of("PREVIOUS", "SORT", "RELOAD", "FILTER", "NEXT", "INFO", "CLOSE")
                        .map(button -> worth.getInt("BROWSER.CONTROLS." + button)).toList());
        for (WorthMenu.Control control : WorthMenu.Control.values()) {
            assertTrue(worth.isInt("BROWSER.CONTROLS." + control.name()), control.name());
        }
        for (String sort : worth.getStringList("BROWSER.SORTS")) {
            assertEquals(sort, WorthMenu.SortMode.valueOf(sort).name());
        }
    }
}
