package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.managers.NetworkRoster.RemotePlayer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Finding players on the other servers, which /pay needs to reach them (#352). */
class NetworkRosterTest {

    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final UUID EVE = UUID.fromString("00000000-0000-0000-0000-00000000000e");
    private static final UUID MOD = UUID.fromString("00000000-0000-0000-0000-0000000000ad");

    private static NetworkRoster betaWith(RemotePlayer... players) {
        NetworkRoster roster = new NetworkRoster();
        roster.update("token-beta", NetworkRoster.format("beta", List.of(players)), 1_000L);
        return roster;
    }

    @Test
    void findsPlayersOnAnotherServer() {
        NetworkRoster roster = betaWith(new RemotePlayer(BOB, "Bob", "Bob", false, "beta"));
        assertEquals("beta", roster.byUuid(BOB).serverId());
        assertEquals(BOB, roster.byName("bob", false).uuid());
        assertNull(roster.byName("Alice", true));
        assertNull(roster.byName(" ", true));
    }

    @Test
    void hiddenPlayersOnlyAnswerToTheirAlias() {
        NetworkRoster roster = betaWith(new RemotePlayer(EVE, "Eve", "q2UULz_QOH", false, "beta"));
        assertNull(roster.byName("Eve", false), "this would give the hidden player away");
        assertNotNull(roster.byName("q2uulz_qoh", false));
        assertNotNull(roster.byName("Eve", true));
        assertTrue(roster.names(false).contains("q2UULz_QOH"));
    }

    @Test
    void vanishedStaffLookOffline() {
        NetworkRoster roster = betaWith(new RemotePlayer(MOD, "Mod", "Mod", true, "beta"));
        assertNull(roster.byName("Mod", false));
        assertTrue(roster.names(false).isEmpty());
        assertNotNull(roster.byName("Mod", true));
    }

    @Test
    void menusOfferNobodyWhoIsHidingButStaffSeeAll() {
        NetworkRoster roster = betaWith(
                new RemotePlayer(MOD, "Mod", "Mod", true, "beta"),
                new RemotePlayer(EVE, "Eve", "q2UULz_QOH", false, "beta"),
                new RemotePlayer(BOB, "Bob", "Bob", false, "beta"));
        roster.update("token-gamma", NetworkRoster.format("gamma", List.of(
                new RemotePlayer(new UUID(0L, 5L), "adam", "adam", false, "gamma"))), 1_000L);

        assertEquals(List.of("adam", "Bob"), names(roster.listed(false)));
        assertEquals(List.of("adam", "Bob", "Eve", "Mod"), names(roster.listed(true)));
    }

    private static List<String> names(List<RemotePlayer> players) {
        return players.stream().map(RemotePlayer::name).toList();
    }

    @Test
    void aNewListReplacesTheOldOneAndSilentServersDropOut() {
        NetworkRoster roster = betaWith(new RemotePlayer(BOB, "Bob", "Bob", false, "beta"));
        roster.update("token-beta", NetworkRoster.format("beta", List.of()), 2_000L);
        assertNull(roster.byUuid(BOB));

        roster.update("token-beta", NetworkRoster.format("beta", List.of(new RemotePlayer(BOB, "Bob", "Bob", false, "beta"))), 3_000L);
        roster.prune(3_000L + NetworkRoster.SILENT_AFTER_MILLIS);
        assertNotNull(roster.byUuid(BOB));
        roster.prune(3_001L + NetworkRoster.SILENT_AFTER_MILLIS);
        assertNull(roster.byUuid(BOB), "a crashed server must not keep its players online forever");
    }

    @Test
    void oddNamesAndBrokenEntriesSurviveTheTrip() {
        NetworkRoster roster = new NetworkRoster();
        String list = NetworkRoster.format("my server;1", List.of(new RemotePlayer(BOB, ".Bed,rock", "a|b", false, "x")));
        roster.update("t", list + ";broken;" + "not-a-uuid,a,b,0", 1L);
        RemotePlayer bob = roster.byUuid(BOB);
        assertEquals(".Bed,rock", bob.name());
        assertEquals("a|b", bob.publicName());
        assertEquals("my server;1", bob.serverId());
    }

    @Test
    void noticesKeepTheirFields() {
        String wire = CrossServerManager.formatNotice(BOB, CrossServerManager.NOTICE_MONEY_PAID, "§kAl,ice|", "2500.0");
        CrossServerManager.SyncMessage message = CrossServerManager.parseMessage(
                CrossServerManager.formatMessage(CrossServerManager.TYPE_NOTICE, "token", wire));
        CrossServerManager.Notice notice = CrossServerManager.parseNotice(message.argument());
        assertEquals(BOB, notice.player());
        assertEquals(List.of("§kAl,ice|", "2500.0"), notice.fields());
        assertNull(CrossServerManager.parseNotice("nonsense"));
        assertNull(CrossServerManager.parseNotice(null));
    }
}
