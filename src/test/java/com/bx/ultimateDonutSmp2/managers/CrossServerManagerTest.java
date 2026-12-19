package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrossServerManagerTest {

    @Test
    void offNeedsNothing() {
        assertNull(CrossServerManager.refusalReason(false, "SQLITE", false, false, false));
    }

    @Test
    void sqliteIsRefused() {
        String reason = CrossServerManager.refusalReason(true, "SQLITE", false, true, true);
        assertNotNull(reason);
        assertTrue(reason.contains("SQLITE"));
    }

    @Test
    void mongoDbIsRefusedBecauseItRewritesEverything() {
        String reason = CrossServerManager.refusalReason(true, "MONGODB", false, true, true);
        assertNotNull(reason);
        assertTrue(reason.contains("MONGODB"));
    }

    @Test
    void mySqlMustHaveConnected() {
        assertNotNull(CrossServerManager.refusalReason(true, "MYSQL", false, true, true));
    }

    @Test
    void redisIsRequired() {
        assertTrue(CrossServerManager.refusalReason(true, "MYSQL", true, false, false).contains("REDIS.ENABLED"));
        assertNotNull(CrossServerManager.refusalReason(true, "MYSQL", true, true, false));
    }

    @Test
    void mySqlWithRedisStarts() {
        assertNull(CrossServerManager.refusalReason(true, "mysql", true, true, true));
    }

    @Test
    void messagesRoundTrip() {
        UUID player = UUID.randomUUID();
        String payload = CrossServerManager.formatMessage(CrossServerManager.TYPE_BALANCE, "token-1", player);

        CrossServerManager.SyncMessage message = CrossServerManager.parseMessage(payload);

        assertNotNull(message);
        assertEquals(CrossServerManager.TYPE_BALANCE, message.type());
        assertEquals("token-1", message.senderToken());
        assertEquals(player, message.playerUuid());
    }

    @Test
    void aRefreshForEveryoneParses() {
        CrossServerManager.SyncMessage message = CrossServerManager.parseMessage(
                CrossServerManager.formatMessage(CrossServerManager.TYPE_REFRESH_ALL, "token-2", new UUID(0L, 0L)));

        assertNotNull(message);
        assertEquals(CrossServerManager.TYPE_REFRESH_ALL, message.type());
    }

    @Test
    void malformedMessagesAreIgnored() {
        assertNull(CrossServerManager.parseMessage(null));
        assertNull(CrossServerManager.parseMessage(""));
        assertNull(CrossServerManager.parseMessage("1|BALANCE|token"));
        assertNull(CrossServerManager.parseMessage("1|BALANCE|token|not-a-uuid"));
        assertNull(CrossServerManager.parseMessage("2|BALANCE|token|" + UUID.randomUUID()));
    }

    @Test
    void aPlayerHeldByThisInstanceOrNobodyIsFree() {
        assertFalse(CrossServerManager.isHeldElsewhere(null, "me"));
        assertFalse(CrossServerManager.isHeldElsewhere("", "me"));
        assertFalse(CrossServerManager.isHeldElsewhere("me", "me"));
        assertTrue(CrossServerManager.isHeldElsewhere("other", "me"));
    }
}
