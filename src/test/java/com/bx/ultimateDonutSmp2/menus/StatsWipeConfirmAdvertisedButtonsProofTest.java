package com.bx.ultimateDonutSmp2.menus;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatsWipeConfirmAdvertisedButtonsProofTest {

    private static final Path MENUS_YAML = Path.of("src/main/resources/menus.yml");
    private static final Path WIKI = Path.of("docs/wiki/Config-menus.yml.md");
    private static final Path CONFIRM_MENU = Path.of("src/main/java/com/bx/ultimateDonutSmp2/menus/StatsWipeConfirmMenu.java");
    private static final Path STATS_MENU = Path.of("src/main/java/com/bx/ultimateDonutSmp2/menus/StatsWipeMenu.java");
    private static final Path TEAM_DISBAND = Path.of("src/main/java/com/bx/ultimateDonutSmp2/menus/TeamDisbandConfirmMenu.java");
    private static final Path TEAM_KICK = Path.of("src/main/java/com/bx/ultimateDonutSmp2/menus/TeamKickConfirmMenu.java");
    private static final Path TEAM_EDIT = Path.of("src/main/java/com/bx/ultimateDonutSmp2/menus/TeamEditMenu.java");
    private static final Path TEAM_MENU = Path.of("src/main/java/com/bx/ultimateDonutSmp2/menus/TeamMenu.java");

    @Test
    void bundledYamlResolvesAdvertisedUppercaseKeys() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.load(MENUS_YAML.toFile());

        assertEquals("&cCancel", config.getString("STATS-WIPE-CONFIRM-MENU.BUTTONS.CANCEL.DISPLAY-NAME"));
        assertNull(config.getString("STATS-WIPE-CONFIRM-MENU.buttons.cancel.DISPLAY-NAME"));

        assertNotNull(config.getString("STATS-WIPE-MENU.BUTTONS.CLOSE.DISPLAY-NAME"));
        assertNull(config.getString("STATS-WIPE-MENU.buttons.close.DISPLAY-NAME"));

        assertNotNull(config.getString("TEAM-SCREENS.DISBAND-PROMPT.DECLINE-BUTTON.TITLE"));
        assertNotNull(config.getString("TEAM-SCREENS.DISBAND-PROMPT.ACCEPT-BUTTON.TITLE"));

        assertNotNull(config.getString("TEAM-SCREENS.REMOVE-PROMPT.DECLINE-BUTTON.TITLE"));
        assertNotNull(config.getString("TEAM-SCREENS.REMOVE-PROMPT.ACCEPT-BUTTON.TITLE"));

        assertNotNull(config.getString("TEAM-SCREENS.MEMBER-RIGHTS.REMOVE-BUTTON.TITLE"));
        assertNotNull(config.getString("TEAM-SCREENS.MEMBER-RIGHTS.RETURN-BUTTON.TITLE"));

        assertNotNull(config.getString("TEAM-SCREENS.ROSTER.TEAM-HOME-BUTTON.TITLE"));
    }

    @Test
    void confirmMenuBuildMustReadAdvertisedButtonKeys() throws Exception {
        String confirmSource = Files.readString(CONFIRM_MENU, StandardCharsets.UTF_8);
        assertTrue(confirmSource.contains("MENU_PATH + \".BUTTONS.TARGET\""),
                "Config-menus.yml.md tables STATS-WIPE-CONFIRM-MENU.BUTTONS.TARGET as live layout");
        assertTrue(confirmSource.contains("MENU_PATH + \".BUTTONS.CANCEL\""),
                "Config-menus.yml.md tables STATS-WIPE-CONFIRM-MENU.BUTTONS.CANCEL as live layout");
        assertTrue(confirmSource.contains("MENU_PATH + \".BUTTONS.CONFIRM\""),
                "Config-menus.yml.md tables STATS-WIPE-CONFIRM-MENU.BUTTONS.CONFIRM as live layout");
        assertFalse(confirmSource.contains(".buttons.cancel"),
                "StatsWipeConfirmMenu must not read lowercase .buttons.cancel");

        String statsSource = Files.readString(STATS_MENU, StandardCharsets.UTF_8);
        assertTrue(statsSource.contains("MENU_PATH + \".BUTTONS.CLOSE\""),
                "StatsWipeMenu must read STATS-WIPE-MENU.BUTTONS.CLOSE");
        assertFalse(statsSource.contains(".buttons.close"),
                "StatsWipeMenu must not read lowercase .buttons.close");

        String disbandSource = Files.readString(TEAM_DISBAND, StandardCharsets.UTF_8);
        assertTrue(disbandSource.contains("MENU_PATH + \".DECLINE-BUTTON\""),
                "TeamDisbandConfirmMenu must read DECLINE-BUTTON");
        assertTrue(disbandSource.contains("MENU_PATH + \".ACCEPT-BUTTON\""),
                "TeamDisbandConfirmMenu must read ACCEPT-BUTTON");
        assertFalse(disbandSource.contains(".decline-button"),
                "TeamDisbandConfirmMenu must not read lowercase .decline-button");

        String kickSource = Files.readString(TEAM_KICK, StandardCharsets.UTF_8);
        assertTrue(kickSource.contains("MENU_PATH + \".DECLINE-BUTTON\""),
                "TeamKickConfirmMenu must read DECLINE-BUTTON");
        assertTrue(kickSource.contains("MENU_PATH + \".ACCEPT-BUTTON\""),
                "TeamKickConfirmMenu must read ACCEPT-BUTTON");
        assertFalse(kickSource.contains(".decline-button"),
                "TeamKickConfirmMenu must not read lowercase .decline-button");

        String editSource = Files.readString(TEAM_EDIT, StandardCharsets.UTF_8);
        assertTrue(editSource.contains("MENU_PATH + \".REMOVE-BUTTON\""),
                "TeamEditMenu must read REMOVE-BUTTON");
        assertTrue(editSource.contains("MENU_PATH + \".RETURN-BUTTON\""),
                "TeamEditMenu must read RETURN-BUTTON");
        assertFalse(editSource.contains(".remove-button"),
                "TeamEditMenu must not read lowercase .remove-button");

        String teamSource = Files.readString(TEAM_MENU, StandardCharsets.UTF_8);
        assertTrue(teamSource.contains("MENU_PATH + \".HOME-BUTTON\""),
                "TeamMenu must read HOME-BUTTON");
        assertFalse(teamSource.contains(".home-button"),
                "TeamMenu must not read lowercase .home-button");
    }
}
