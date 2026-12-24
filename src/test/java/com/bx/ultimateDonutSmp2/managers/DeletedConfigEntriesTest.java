package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.migration.RepeatedSections;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What happens to things an owner deletes from a config file (#428, #429). */
class DeletedConfigEntriesTest {

    private static final List<String> MENU = List.of(
            "TOP-MENU:",
            "  SIZE: 27",
            "  BUTTONS:",
            "    KILLS:",
            "      SLOT: 1",
            "    DEATHS:",
            "      SLOT: 2",
            "      LORE:",
            "      - 'one'");

    @TempDir
    Path folder;

    private KnownConfigEntries known;

    @BeforeEach
    void theFilesWereWrittenOnce() throws Exception {
        known = KnownConfigEntries.load(folder.resolve("data").resolve(KnownConfigEntries.FILE_NAME));
        assertTrue(known.isFirstRun());
        known.addAll("menus.yml", yaml(MENU));
        known.save();
        known = KnownConfigEntries.load(folder.resolve("data").resolve(KnownConfigEntries.FILE_NAME));
        assertFalse(known.isFirstRun());
    }

    @Test
    void aDeletedButtonStaysDeleted() throws Exception {
        List<String> lines = new ArrayList<>(MENU.subList(0, 5));

        assertEquals(0, merge("menus.yml", lines, MENU));

        assertEquals(MENU.subList(0, 5), lines);
    }

    @Test
    void aNewButtonIsStillAddedOnce() throws Exception {
        List<String> update = new ArrayList<>(MENU);
        update.addAll(List.of("    PLAYTIME:", "      SLOT: 3"));
        List<String> lines = new ArrayList<>(MENU.subList(0, 5));

        merge("menus.yml", lines, update);

        assertTrue(lines.contains("    PLAYTIME:"));
        assertFalse(lines.contains("    DEATHS:"));
    }

    @Test
    void singleSettingsAreStillCompleted() throws Exception {
        List<String> lines = new ArrayList<>(MENU);
        lines.remove("  SIZE: 27");
        lines.remove("      SLOT: 2");

        assertEquals(2, merge("menus.yml", lines, MENU));

        assertEquals(27, yaml(lines).getInt("TOP-MENU.SIZE"));
        assertEquals(2, yaml(lines).getInt("TOP-MENU.BUTTONS.DEATHS.SLOT"));
    }

    @Test
    void deletingTheWholeListOrMenuBringsTheDefaultsBack() throws Exception {
        List<String> lines = new ArrayList<>(List.of("TOP-MENU:", "  SIZE: 27"));
        merge("menus.yml", lines, MENU);
        assertEquals(MENU, lines);

        lines = new ArrayList<>(List.of("OTHER: 1"));
        merge("menus.yml", lines, MENU);
        assertEquals(yaml(MENU).getConfigurationSection("TOP-MENU").getValues(true).toString().length(),
                yaml(lines).getConfigurationSection("TOP-MENU").getValues(true).toString().length());
    }

    @Test
    void anEmptyListStaysEmptyOnceItsEntriesAreKnown() throws Exception {
        List<String> lines = new ArrayList<>(MENU.subList(0, 3));

        assertEquals(0, merge("menus.yml", lines, MENU));

        assertEquals(MENU.subList(0, 3), lines);
    }

    @Test
    void anEmptySectionIsFilledInPlaceAndOnlyOnce() throws Exception {
        List<String> bundled = List.of(
                "PAY:", "  # Played for the sender", "  SUCCESS: levelup", "MENUS:", "  CLICK: click", "  LORE:", "  - one");
        List<String> lines = new ArrayList<>(List.of("PAY:", "MENUS:", "  CLICK:", "  LORE:"));

        assertEquals(1, merge("sounds.yml", lines, bundled));
        assertEquals(List.of("PAY:", "  # Played for the sender", "  SUCCESS: levelup", "MENUS:", "  CLICK:", "  LORE:"),
                lines);

        assertEquals(0, merge("sounds.yml", lines, bundled), "the second start must not change the file");
    }

    @Test
    void aPriceWithAColonInItsNameIsAnEntryOfItsOwn() throws Exception {
        List<String> prices = List.of("PRICES:", "  BOOK:", "    ENCHANTED_BOOK: 12.5",
                "    ENCHANTED_BOOK:MENDING:1: 640.0", "    ENCHANTED_BOOK:SMITE:1: 13.0");
        List<String> lines = new ArrayList<>(prices.subList(0, 4));

        assertEquals(1, merge("worth.yml", lines, prices), "a price from an update is added");
        assertEquals(prices, lines);

        lines.remove("    ENCHANTED_BOOK:SMITE:1: 13.0");
        known.addAll("worth.yml", yaml(prices));
        assertEquals(0, merge("worth.yml", lines, prices), "a deleted price stays deleted");
    }

    @Test
    void thePagesOfTheHelpMenuAreEntriesToo() throws Exception {
        List<String> help = List.of("GUIDE-MENU:", "  PAGES:", "    '1':", "      SIZE: 27", "      BUTTONS:",
                "        SHOP:", "          SLOT: 1", "        TEAM:", "          SLOT: 2", "    '2':", "      SIZE: 27");
        List<String> own = new ArrayList<>(help.subList(0, 7));
        own.remove("      SIZE: 27");

        known = KnownConfigEntries.load(folder.resolve("a file of an older version is updated for the first time"));
        merge("menus.yml", own, help);
        assertEquals(help.subList(0, 7), own, "the size is completed, the deleted button and page stay deleted");

        known.addAll("menus.yml", yaml(help));
        merge("menus.yml", own, help);
        assertEquals(help.subList(0, 7), own);
    }

    @Test
    void aSecondOfTheDuelCountdownCanBeDeleted() {
        assertTrue(KnownConfigEntries.isEntry("duels.yml", "START-COUNTDOWN.MESSAGES.5"));
        assertFalse(KnownConfigEntries.isEntry("duels.yml", "MESSAGES.START"));
    }

    @Test
    void noShippedFileIsChangedByTheChecks() throws Exception {
        for (String name : ConfigManager.bundledConfigurationNames()) {
            List<String> shipped = Files.readAllLines(Path.of("src/main/resources", name));
            List<String> lines = new ArrayList<>(shipped);

            assertEquals(0, RepeatedSections.remove(lines, shipped, yaml(shipped)), name);
            assertEquals(0, merge(name, lines, shipped), name);
            assertEquals(shipped, lines, name);
        }
    }

    @Test
    void aRunningSpawnerGetsNoNewDrops() throws Exception {
        List<String> old = List.of(
                "TYPES:",
                "  BLAZE:",
                "    DROPS:",
                "      BLAZE_ROD:",
                "        MIN: 1");
        List<String> update = List.of(
                "TYPES:",
                "  BLAZE:",
                "    DROPS:",
                "      BLAZE_POWDER:",
                "        MIN: 9",
                "  PIG:",
                "    DROPS:",
                "      PORKCHOP:",
                "        MIN: 2");
        List<String> lines = new ArrayList<>(old);

        merge("spawners.yml", lines, update);

        assertFalse(lines.contains("      BLAZE_POWDER:"));
        assertTrue(lines.contains("      PORKCHOP:"));
    }

    @Test
    void knowsWhatAnEntryIs() {
        assertTrue(KnownConfigEntries.isEntry("menus.yml", "A-MENU.BUTTONS.KILLS"));
        assertTrue(KnownConfigEntries.isEntry("worth.yml", "PRICES.CROPS.WHEAT"));
        assertTrue(KnownConfigEntries.isEntry("spawners.yml", "TYPES.PIG"));
        assertTrue(KnownConfigEntries.isEntry("offenses.yml", "offenses.advertising"));
        assertTrue(KnownConfigEntries.isEntry("enchantments.yml", "helmet.protection1"));
        assertFalse(KnownConfigEntries.isEntry("worth.yml", "PRICES.CROPS"));
        assertFalse(KnownConfigEntries.isEntry("menus.yml", "A-MENU.BUTTONS.KILLS.LORE"));
        assertFalse(KnownConfigEntries.isEntry("menus.yml", "A-MENU.BUTTONS"));
        assertFalse(KnownConfigEntries.isEntry("languages/en_US.yml", "MENUS.A-MENU.BUTTONS.KILLS"));
    }

    @Test
    void theListCanBeReadByOwners() throws Exception {
        List<String> text = Files.readAllLines(folder.resolve("data").resolve(KnownConfigEntries.FILE_NAME));

        assertTrue(text.get(0).startsWith("#"));
        assertTrue(text.contains("menus.yml: TOP-MENU.BUTTONS.DEATHS"));
    }

    private int merge(String resourceName, List<String> lines, List<String> bundled) throws Exception {
        ConfigManager manager = new ConfigManager(null);
        Field field = ConfigManager.class.getDeclaredField("knownEntries");
        field.setAccessible(true);
        field.set(manager, known);
        Method method = ConfigManager.class.getDeclaredMethod("mergeBundledDefaults",
                String.class, List.class, List.class, YamlConfiguration.class, YamlConfiguration.class);
        method.setAccessible(true);
        return (int) method.invoke(manager, resourceName, lines, bundled, yaml(lines), yaml(bundled));
    }

    private static YamlConfiguration yaml(List<String> lines) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(String.join("\n", lines) + "\n");
        return configuration;
    }
}
