package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerSettingsConfigurationTest {

    private static final List<String> REQUIRED_SETTINGS = List.of(
            "PUBLIC_CHAT",
            "PRIVATE_MESSAGES",
            "SERVER_BROADCASTS",
            "ACTIONBAR_NOTICES",
            "PAYMENT_NOTICES",
            "BOUNTY_NOTICES",
            "AUCTION_NOTIFICATIONS",
            "CRYSTAL_SPEED",
            "EXPLOSION_PARTICLES",
            "QUICK_AUCTION_PURCHASE",
            "MOB_FREE_ZONE",
            "NOTIFICATION_SOUNDS",
            "ORDER_NOTIFICATIONS",
            "DUEL_REQUESTS",
            "ACCEPT_TPA",
            "ACCEPT_PAYMENTS",
            "TEAM_CHAT_VISIBILITY",
            "PRICE_TAGS",
            "MONEY_NAMETAGS",
            "REMOVE_PEARLS_ON_DEATH",
            "RANDOMIZED_COORDS",
            "DEATH_NOTICES",
            "ADVANCEMENT_MESSAGES",
            "JOIN_QUIT_NOTICES",
            "TELEPORT_ALERTS",
            "RTP_COORDINATES",
            "FOLLOW_ALERT_SETTINGS",
            "EXPLOSION_SOUNDS",
            "DISPLAY_DONUT_PLUS",
            "QUICK_AUCTION_SELL",
            "SHOW_SCOREBOARD",
            "SCOREBOARD_STYLE",
            "SHOW_MONEY",
            "SHOW_SHARDS",
            "SHOW_KILLS",
            "SHOW_DEATHS",
            "SHOW_PLAYTIME",
            "COMBAT_TIMER",
            "ACCEPT_TEAM_INVITES",
            "DUEL_MUSIC",
            "ENTITY_SWEEP_NOTICES",
            "HIDE_ALL_PLAYERS",
            "TOTEM_EFFECTS",
            "QUIET_SPAWN"
    );

    @Test
    void settingsMenuContainsEveryRequestedSettingInUniqueValidSlots() throws Exception {
        YamlConfiguration menus = load("menus.yml");
        assertEquals(54, menus.getInt("PREFERENCES-MENU.SIZE"));

        ConfigurationSection buttons = menus.getConfigurationSection("PREFERENCES-MENU.BUTTONS");
        assertNotNull(buttons);

        Set<Integer> usedSlots = new HashSet<>();
        for (String key : buttons.getKeys(false)) {
            assertFalse(key.startsWith("HEADER_"), key + " must not render a category header");
            int slot = buttons.getInt(key + ".SLOT", -1);
            assertTrue(slot >= 0 && slot < 54, key + " has invalid slot " + slot);
            assertTrue(usedSlots.add(slot), key + " duplicates slot " + slot);
        }

        for (String setting : REQUIRED_SETTINGS) {
            assertTrue(buttons.isConfigurationSection(setting), setting);
        }

        // One theme per row, left aligned, mirroring the reference menu the layout follows:
        // chat, alerts, gameplay and display, who may reach you, the scoreboard, the world.
        Map<String, Integer> groupedSlots = Map.ofEntries(
                Map.entry("PUBLIC_CHAT", 0),
                Map.entry("PRIVATE_MESSAGES", 1),
                Map.entry("SERVER_BROADCASTS", 2),
                Map.entry("ACTIONBAR_NOTICES", 3),
                Map.entry("DEATH_NOTICES", 4),
                Map.entry("ADVANCEMENT_MESSAGES", 5),
                Map.entry("JOIN_QUIT_NOTICES", 6),
                Map.entry("TEAM_CHAT_VISIBILITY", 7),
                Map.entry("AMETHYST_BREAK_MESSAGES", 8),
                Map.entry("PAYMENT_NOTICES", 9),
                Map.entry("TELEPORT_ALERTS", 10),
                Map.entry("BOUNTY_NOTICES", 11),
                Map.entry("AUCTION_NOTIFICATIONS", 12),
                Map.entry("ORDER_NOTIFICATIONS", 13),
                Map.entry("NOTIFICATION_SOUNDS", 14),
                Map.entry("FOLLOW_ALERT_SETTINGS", 15),
                Map.entry("KEY_ALL_NOTIFICATIONS", 16),
                Map.entry("RTP_COORDINATES", 17),
                Map.entry("CRYSTAL_SPEED", 18),
                Map.entry("EXPLOSION_PARTICLES", 19),
                Map.entry("EXPLOSION_SOUNDS", 20),
                Map.entry("COMBAT_TIMER", 21),
                Map.entry("DISPLAY_DONUT_PLUS", 22),
                Map.entry("MONEY_NAMETAGS", 23),
                Map.entry("PRICE_TAGS", 24),
                Map.entry("TPA_PROMPTS", 25),
                Map.entry("ACCEPT_TPA", 27),
                Map.entry("ACCEPT_TPAHERE", 28),
                Map.entry("ACCEPT_PAYMENTS", 29),
                Map.entry("RANDOMIZED_COORDS", 30),
                Map.entry("DUEL_REQUESTS", 31),
                Map.entry("PAY_PROMPTS", 32),
                Map.entry("AUTO_CONFIRM_TPAS", 33),
                Map.entry("ACCEPT_TEAM_INVITES", 34),
                Map.entry("DUEL_MUSIC", 35),
                Map.entry("SHOW_SCOREBOARD", 36),
                Map.entry("SHOW_MONEY", 37),
                Map.entry("SHOW_SHARDS", 38),
                Map.entry("SHOW_KILLS", 39),
                Map.entry("SHOW_DEATHS", 40),
                Map.entry("SHOW_PLAYTIME", 41),
                Map.entry("ENTITY_SWEEP_NOTICES", 42),
                Map.entry("SCOREBOARD_STYLE", 43),
                Map.entry("QUICK_AUCTION_PURCHASE", 45),
                Map.entry("QUICK_AUCTION_SELL", 46),
                Map.entry("MOB_FREE_ZONE", 47),
                Map.entry("PHANTOM_FREE_ZONE", 48),
                Map.entry("NIGHT_VISION", 49),
                Map.entry("REMOVE_PEARLS_ON_DEATH", 50),
                Map.entry("HIDE_ALL_PLAYERS", 51),
                Map.entry("TOTEM_EFFECTS", 52),
                Map.entry("QUIET_SPAWN", 53)
        );
        groupedSlots.forEach((key, slot) ->
                assertEquals(slot, buttons.getInt(key + ".SLOT"), key));
        assertEquals(groupedSlots.size(), buttons.getKeys(false).size(),
                "every button belongs to one of the six groups");
    }

    @Test
    void noRowOfTheSettingsMenuRepeatsAnIcon() throws Exception {
        YamlConfiguration menus = load("menus.yml");
        ConfigurationSection buttons = menus.getConfigurationSection("PREFERENCES-MENU.BUTTONS");
        assertNotNull(buttons);

        // Icons repeat between rows, the same way the reference menu reuses ender pearls and
        // gold ingots. Two buttons sitting side by side under the same icon is the unreadable case.
        Map<Integer, Map<String, String>> rows = new HashMap<>();
        for (String key : buttons.getKeys(false)) {
            String material = buttons.getString(key + ".MATERIAL");
            assertNotNull(material, key);
            int row = buttons.getInt(key + ".SLOT") / 9;
            String previous = rows.computeIfAbsent(row, r -> new HashMap<>()).put(material, key);
            assertNull(previous, key + " repeats the " + material + " icon of " + previous
                    + " on row " + row);
        }
    }

    @Test
    void hiddenRtpTemplatesNeverExposeCoordinates() throws Exception {
        YamlConfiguration rtp = load("rtp.yml");

        for (String path : List.of(
                "MESSAGES.SAFE-LOCATION-FOUND-HIDDEN",
                "MESSAGES.SEARCH-FOUND-ACTIONBAR-HIDDEN"
        )) {
            String message = rtp.getString(path);
            assertNotNull(message, path);
            assertFalse(message.contains("{x}"), path);
            assertFalse(message.contains("{y}"), path);
            assertFalse(message.contains("{z}"), path);
        }
    }

    private static YamlConfiguration load(String fileName) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.load(Path.of("src/main/resources", fileName).toFile());
        return configuration;
    }
}
