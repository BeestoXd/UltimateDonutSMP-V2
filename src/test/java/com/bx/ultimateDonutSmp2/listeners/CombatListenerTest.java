package com.bx.ultimateDonutSmp2.listeners;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatListenerTest {

    @Test
    void playerDamageAlwaysTagsCombat() {
        assertTrue(CombatListener.shouldTagVictim(
                CombatListener.DamageSource.PLAYER,
                false,
                false
        ));
    }

    @Test
    void mobAndCrystalDamageRespectTheirToggles() {
        assertFalse(CombatListener.shouldTagVictim(
                CombatListener.DamageSource.MOB,
                false,
                true
        ));
        assertTrue(CombatListener.shouldTagVictim(
                CombatListener.DamageSource.MOB,
                true,
                false
        ));
        assertFalse(CombatListener.shouldTagVictim(
                CombatListener.DamageSource.ENDER_CRYSTAL,
                true,
                false
        ));
        assertTrue(CombatListener.shouldTagVictim(
                CombatListener.DamageSource.ENDER_CRYSTAL,
                false,
                true
        ));
    }

    @Test
    void unknownEntityDamageDoesNotTagCombat() {
        assertFalse(CombatListener.shouldTagVictim(
                CombatListener.DamageSource.OTHER,
                true,
                true
        ));
    }

    /**
     * Every path CombatManager and CombatListener read off COMBAT-TAG. A key the code reads
     * but the bundled config never ships is invisible to admins and silently keeps its java
     * fallback, so the feature behind it can never be switched on.
     */
    private static final List<String> COMBAT_PATHS = List.of(
            "COMBAT-TAG.ENABLED",
            "COMBAT-TAG.SECONDS",
            "COMBAT-TAG.KILL-ON-LOGOUT",
            "COMBAT-TAG.LOGOUT-TITLE",
            "COMBAT-TAG.LOGOUT-SUBTITLE",
            "COMBAT-TAG.ACTIONBAR-TEXT",
            "COMBAT-TAG.TAG-FROM-MOBS",
            "COMBAT-TAG.TAG-FROM-CRYSTAL",
            "COMBAT-TAG.TAG-FROM-PEARL",
            "COMBAT-TAG.TAG-FROM-ANCHOR",
            "COMBAT-TAG.DENY-MESSAGE",
            "COMBAT-TAG.BLOCKED-COMMANDS",
            "COMBAT-TAG.SKIPPED-WORLDS"
    );

    @Test
    void bundledConfigShipsEveryCombatPathTheCodeReads() {
        YamlConfiguration config = bundledConfig();
        for (String path : COMBAT_PATHS) {
            assertTrue(
                    config.contains(path),
                    "config.yml must ship " + path + " or admins cannot find the setting"
            );
        }
    }

    @Test
    void bundledConfigDisablesMobCombatByDefault() {
        YamlConfiguration config = bundledConfig();
        assertTrue(config.isBoolean("COMBAT-TAG.TAG-FROM-MOBS"));
        assertFalse(config.getBoolean("COMBAT-TAG.TAG-FROM-MOBS"));
    }

    @Test
    void bundledConfigKillsOnLogoutWithATitleByDefault() {
        YamlConfiguration config = bundledConfig();
        assertTrue(config.isBoolean("COMBAT-TAG.KILL-ON-LOGOUT"));
        assertTrue(config.getBoolean("COMBAT-TAG.KILL-ON-LOGOUT"), "logging out must not be a way out of a fight (#567)");
        assertEquals("&cYou died", config.getString("COMBAT-TAG.LOGOUT-TITLE"));
        assertEquals("&fYou logged out in combat", config.getString("COMBAT-TAG.LOGOUT-SUBTITLE"));
    }

    private static YamlConfiguration bundledConfig() {
        var stream = CombatListenerTest.class.getClassLoader().getResourceAsStream("config.yml");
        assertNotNull(stream);

        return YamlConfiguration.loadConfiguration(
                new InputStreamReader(stream, StandardCharsets.UTF_8)
        );
    }
}
