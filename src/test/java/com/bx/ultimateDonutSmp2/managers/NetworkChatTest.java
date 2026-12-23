package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class NetworkChatTest {

    @Test
    void aLineSurvivesTheTrip() {
        var line = new NetworkChat.Line(UUID.randomUUID(), "beta", "{\"text\":\"hi, all | 100%; über\"}");
        assertEquals(line, NetworkChat.parse(NetworkChat.format(line)));
    }

    @Test
    void nonsenseIsIgnored() {
        assertNull(NetworkChat.parse("-"));
        assertNull(NetworkChat.parse("not-an-id,beta,x"));
    }

    @Test
    void nobodyGetsItWithoutTurningItOn() {
        assertFalse(YamlConfiguration.loadConfiguration(Path.of("src/main/resources/config.yml").toFile())
                .getBoolean("CHAT.NETWORK-CHAT.ENABLED", true));
    }
}
