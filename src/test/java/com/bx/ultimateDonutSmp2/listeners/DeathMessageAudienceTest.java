package com.bx.ultimateDonutSmp2.listeners;

import com.bx.ultimateDonutSmp2.models.PlayerData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The death feed replaces the vanilla message, so its file has to ship switched on and complete. */
class DeathMessageAudienceTest {

    @Test
    void bundledDeathMessagesShipEnabled() {
        YamlConfiguration config = bundledDeathMessages();
        assertTrue(config.isBoolean("MESSAGES.ENABLED"));
        assertTrue(config.getBoolean("MESSAGES.ENABLED"));
    }

    /**
     * The file used to ship a SETTINGS block promising a radius the plugin never read, so an owner
     * could set it either way and watch nothing happen. Only MESSAGES is wired up; a key here that
     * nothing reads is a setting admins waste an evening on.
     */
    @Test
    void bundledDeathMessagesShipNothingTheCodeIgnores() {
        assertEquals(Set.of("MESSAGES"), bundledDeathMessages().getKeys(false));
    }

    private static YamlConfiguration bundledDeathMessages() {
        var stream = DeathMessageAudienceTest.class.getClassLoader()
                .getResourceAsStream("death-messages.yml");
        assertNotNull(stream);

        return YamlConfiguration.loadConfiguration(
                new InputStreamReader(stream, StandardCharsets.UTF_8)
        );
    }

    private static PlayerData newPlayer() {
        return new PlayerData(UUID.randomUUID(), "Tester");
    }
}
