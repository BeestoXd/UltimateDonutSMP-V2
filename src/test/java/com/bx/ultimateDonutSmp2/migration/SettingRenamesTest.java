package com.bx.ultimateDonutSmp2.migration;

import com.bx.ultimateDonutSmp2.managers.ConfigManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingRenamesTest {

    private static final Path RESOURCES = Path.of("src/main/resources");

    @TempDir
    Path folder;

    @Test
    void bundledFilesOnlyUseCurrentNames() throws IOException {
        List<String> files = new ArrayList<>(ConfigManager.bundledConfigurationNames());
        try (Stream<Path> languages = Files.list(RESOURCES.resolve("languages"))) {
            languages.forEach(path -> files.add("languages/" + path.getFileName()));
        }
        for (String file : files) {
            List<String> lines = new ArrayList<>(Files.readAllLines(RESOURCES.resolve(file)));
            assertEquals(0, SettingRenames.bundled().apply(file, lines), file + " still uses an old name");
        }
    }

    /** A name that is replaced by another old name would change again on every start. */
    @Test
    void noCurrentNameIsAlsoAnOldName() {
        Map<String, String> names = SettingRenames.bundled().names();
        for (Map.Entry<String, String> entry : names.entrySet()) {
            assertFalse(names.containsKey(entry.getValue()), entry.toString());
        }
    }

    @Test
    void valuesCommentsAndOrderStayAsTheOwnerLeftThem() {
        List<String> lines = lines("""
                # my server
                SETTINGS:
                  # ten shards feels right
                  SHARDS-PER-KILL: 10   # was 1
                  MY-OWN-NOTE: keep
                  "MONEY-PER-DEFAULT": 250.5
                CLEAR-LAG:
                  EVERY: 7
                  EXCLUDED-WORLDS:
                  - EXCLUDED-WORLDS
                  - lobby
                """);

        assertEquals(5, SettingRenames.bundled().apply("config.yml", lines));
        assertEquals(lines("""
                # my server
                SETTINGS:
                  # ten shards feels right
                  KILL-SHARD-REWARD: 10   # was 1
                  MY-OWN-NOTE: keep
                  "STARTING-BALANCE": 250.5
                ENTITY-SWEEP:
                  INTERVAL-MINUTES: 7
                  SKIPPED-WORLDS:
                  - EXCLUDED-WORLDS
                  - lobby
                """), lines);
        assertEquals(0, SettingRenames.bundled().apply("config.yml", lines), "a second start changes nothing");
    }

    @Test
    void sameWordIsOnlyReplacedWhereItIsTheOldSetting() {
        List<String> config = lines("""
                COMMANDS:
                  SHOP: false
                KEY-ALL:
                  COMMANDS:
                  - say hi
                """);
        SettingRenames.bundled().apply("config.yml", config);
        assertEquals(lines("""
                COMMAND-TOGGLES:
                  SHOP: false
                KEY-GIVEAWAY:
                  COMMANDS:
                  - say hi
                """), config);
    }

    @Test
    void namesPickedByTheServerAreLeftAlone() {
        List<String> crates = lines("""
                CRATES:
                  KEY-ALL:
                    MENU:
                      BACK-BUTTON:
                        MATERIAL: ARROW
                """);
        assertEquals(1, SettingRenames.bundled().apply("crates.yml", crates));
        assertEquals("  KEY-ALL:", crates.get(1), "players own keys of this crate by its name");
        assertEquals("      RETURN-BUTTON:", crates.get(3));

        List<String> shop = lines("""
                CATEGORIES:
                  MENU-SIZE: 27
                  SELL-MENU:
                    OPEN-MENU: SELL-MENU
                """);
        SettingRenames.bundled().apply("shop.yml", shop);
        assertEquals(lines("""
                CATEGORIES:
                  HUB-SIZE: 27
                  SELL-MENU:
                    OPENS-PAGE: SELL-MENU
                """), shop);
    }

    @Test
    void languageFilesFollowTheFileTheyTranslate() {
        List<String> language = lines("""
                MENUS:
                  TEAM-MENUS:
                    TEAM:
                      TITLE: Tim
                CONFIG:
                  RTP:
                    MESSAGES:
                      MAX-ATTEMPTS: gagal
                DEATH_MESSAGES:
                  MESSAGES:
                    FALL:
                      PVP: jatuh
                MESSAGES:
                  PRIVATE_MESSAGES:
                    PM_ENABLED: nyala
                """);
        SettingRenames.bundled().apply("languages\\id_ID.yml", language);
        assertEquals(lines("""
                MENUS:
                  TEAM-SCREENS:
                    ROSTER:
                      TITLE: Tim
                CONFIG:
                  RTP:
                    MESSAGES:
                      NOTHING-FOUND: gagal
                DEATH_MESSAGES:
                  MESSAGES:
                    FALL:
                      BY-PLAYER: jatuh
                MESSAGES:
                  DM-TOGGLE:
                    RECEIVING_ON: nyala
                """), language);
    }

    @Test
    void textThatOnlyLooksLikeASettingIsNotTouched() {
        String text = """
                SERVER-LIST:
                  MOTD: |
                    KEY-ALL: tonight
                  NOTE: "first line
                    CLEAR-LAG: second line"
                  LINES:
                  - KEY-ALL: in a list
                    CLEAR-LAG: too
                """;
        List<String> lines = lines(text);
        assertEquals(0, SettingRenames.bundled().apply("config.yml", lines));
        assertEquals(lines(text), lines);
    }

    @Test
    void currentNameWinsWhenAFileHasBoth() {
        List<String> lines = lines("""
                SETTINGS:
                  STARTING-BALANCE: 5
                  MONEY-PER-DEFAULT: 1000
                """);
        assertEquals(0, SettingRenames.bundled().apply("config.yml", lines));
        assertEquals("  STARTING-BALANCE: 5", lines.get(1));
    }

    @Test
    void readingAnOldFileDoesNotChangeItOnDisk() throws Exception {
        Path file = folder.resolve("dialog.yml");
        String old = "DONUT_SMP_DIALOG:\r\n  TITLE: Mine\r\n  BUTTON-WIDTH: 90\r\n";
        Files.writeString(file, old);

        YamlConfiguration dialog = SettingRenames.bundled().read("dialog.yml", file);

        assertEquals("Mine", dialog.getString("MAIN-SCREEN.TITLE"));
        assertEquals(90, dialog.getInt("MAIN-SCREEN.CELL-WIDTH"));
        assertEquals(old, Files.readString(file));
        assertTrue(dialog.getKeys(false).contains("MAIN-SCREEN"));
    }

    private static List<String> lines(String text) {
        return new ArrayList<>(List.of(text.split("\n", -1)));
    }
}
