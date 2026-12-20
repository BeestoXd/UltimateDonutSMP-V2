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
        assertEquals(player, message.uuidArgument());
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
        assertNull(CrossServerManager.parseMessage("1|BALANCE|token|"));
        assertNull(CrossServerManager.parseMessage("2|BALANCE|token|" + UUID.randomUUID()));
        assertNull(CrossServerManager.parseMessage("1|BALANCE|token|not-a-uuid").uuidArgument());
    }

    @Test
    void aTeamNameTravelsAsIs() {
        CrossServerManager.SyncMessage message = CrossServerManager.parseMessage(
                CrossServerManager.formatMessage(CrossServerManager.TYPE_TEAM, "token-3", "Donut_1"));

        assertNotNull(message);
        assertEquals("Donut_1", message.argument());
    }

    @Test
    void anAuctionSaleKeepsABuyerNameWithSeparatorsInIt() {
        UUID buyer = UUID.randomUUID();
        String payload = CrossServerManager.formatMessage(
                CrossServerManager.TYPE_AUCTION_SOLD,
                "token-4",
                CrossServerManager.formatAuctionSale(42L, buyer, "&bWeird|Name:x"));

        CrossServerManager.SyncMessage message = CrossServerManager.parseMessage(payload);
        assertNotNull(message);
        CrossServerManager.AuctionSale sale = CrossServerManager.parseAuctionSale(message.argument());

        assertNotNull(sale);
        assertEquals(42L, sale.listingId());
        assertEquals(buyer, sale.buyerUuid());
        assertEquals("&bWeird|Name:x", sale.buyerName());
    }

    @Test
    void aParkedTeleportRoundTrips() {
        String value = CrossServerManager.formatPendingTeleport("alpha", "world_nether", 1.5D, 64D, -20.25D, 90F, -10F);

        CrossServerManager.PendingTeleport pending = CrossServerManager.parsePendingTeleport(value);

        assertNotNull(pending);
        assertEquals("alpha", pending.serverId());
        assertEquals("world_nether", pending.world());
        assertEquals(-20.25D, pending.z());
        assertEquals(90F, pending.yaw());
    }

    @Test
    void aBrokenParkedTeleportIsIgnored() {
        assertNull(CrossServerManager.parsePendingTeleport(null));
        assertNull(CrossServerManager.parsePendingTeleport("alpha|world|1|2|3|4"));
        assertNull(CrossServerManager.parsePendingTeleport("alpha|world|x|2|3|4|5"));
        assertNull(CrossServerManager.parsePendingTeleport("|world|1|2|3|4|5"));
    }

    @Test
    void aPunishmentNoticeRoundTrips() {
        String payload = CrossServerManager.formatMessage(
                CrossServerManager.TYPE_PUNISHMENT,
                "token-5",
                CrossServerManager.formatPunishmentNotice(17L, true));

        CrossServerManager.SyncMessage message = CrossServerManager.parseMessage(payload);
        assertNotNull(message);
        assertEquals(CrossServerManager.TYPE_PUNISHMENT, message.type());
        CrossServerManager.PunishmentNotice notice = CrossServerManager.parsePunishmentNotice(message.argument());

        assertNotNull(notice);
        assertEquals(17L, notice.recordId());
        assertTrue(notice.closingAdvice());
        assertFalse(CrossServerManager.parsePunishmentNotice(
                CrossServerManager.formatPunishmentNotice(3L, false)).closingAdvice());
    }

    @Test
    void aBrokenPunishmentNoticeIsIgnored() {
        assertNull(CrossServerManager.parsePunishmentNotice(null));
        assertNull(CrossServerManager.parsePunishmentNotice("17"));
        assertNull(CrossServerManager.parsePunishmentNotice("x:1"));
        assertNull(CrossServerManager.parsePunishmentNotice("0:1"));
        assertNull(CrossServerManager.parsePunishmentNotice("17:yes"));
    }

    @Test
    void wipeTargetsRoundTripInAFixedOrder() {
        java.util.Set<StatsWipeManager.WipeTarget> targets = java.util.EnumSet.of(
                StatsWipeManager.WipeTarget.BOUNTIES,
                StatsWipeManager.WipeTarget.PLAYER_STATS,
                StatsWipeManager.WipeTarget.HOME_DOCUMENTS);

        String argument = CrossServerManager.formatWipeTargets(targets);
        CrossServerManager.SyncMessage message = CrossServerManager.parseMessage(
                CrossServerManager.formatMessage(CrossServerManager.TYPE_STATS_WIPED, "token-6", argument));

        assertEquals("PLAYER_STATS,HOME_DOCUMENTS,BOUNTIES", argument);
        assertNotNull(message);
        assertEquals(targets, CrossServerManager.parseWipeTargets(message.argument()));
    }

    @Test
    void unknownWipeTargetsAreSkipped() {
        assertEquals(java.util.EnumSet.of(StatsWipeManager.WipeTarget.TEAM_DOCUMENTS),
                CrossServerManager.parseWipeTargets("TEAM_DOCUMENTS,SOMETHING_NEW,"));
        assertTrue(CrossServerManager.parseWipeTargets("").isEmpty());
        assertTrue(CrossServerManager.parseWipeTargets(null).isEmpty());
        assertEquals("", CrossServerManager.formatWipeTargets(java.util.Set.of()));
    }

    @Test
    void aBrokenAuctionSaleIsIgnored() {
        assertNull(CrossServerManager.parseAuctionSale("x:" + UUID.randomUUID() + ":Name"));
        assertNull(CrossServerManager.parseAuctionSale("42:not-a-uuid:Name"));
        assertNull(CrossServerManager.parseAuctionSale("42"));
    }

    @Test
    void aPlayerHeldByThisInstanceOrNobodyIsFree() {
        assertFalse(CrossServerManager.isHeldElsewhere(null, "me"));
        assertFalse(CrossServerManager.isHeldElsewhere("", "me"));
        assertFalse(CrossServerManager.isHeldElsewhere("me", "me"));
        assertTrue(CrossServerManager.isHeldElsewhere("other", "me"));
    }
}
