package com.bx.ultimateDonutSmp2.utils;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A server behind a proxy has to know Bedrock players without having Floodgate itself (#400). */
class BedrockPlayersTest {

    @Test
    void floodgateIdsStartWithZeros() {
        assertTrue(BedrockPlayers.hasFloodgateId(UUID.fromString("00000000-0000-0000-0009-01f3a2b4c5d6")));
    }

    @Test
    void javaIdsDoNot() {
        assertFalse(BedrockPlayers.hasFloodgateId(UUID.randomUUID()), "a Mojang account");
        assertFalse(BedrockPlayers.hasFloodgateId(
                UUID.nameUUIDFromBytes("OfflinePlayer:Steve".getBytes(StandardCharsets.UTF_8))), "offline mode");
        assertFalse(BedrockPlayers.hasFloodgateId(new UUID(0L, 0L)), "nobody");
        assertFalse(BedrockPlayers.hasFloodgateId(null));
    }
}
