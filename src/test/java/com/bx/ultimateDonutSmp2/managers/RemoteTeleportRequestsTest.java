package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.LazyLocation;
import com.bx.ultimateDonutSmp2.utils.PlayerLocation;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** /tpa and /tpahere between servers (#374). */
class RemoteTeleportRequestsTest {

    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private Server originalServer;

    /** A location looks its world up as soon as it is made, and there is no server in a test. */
    @BeforeEach
    void installServer() throws Exception {
        originalServer = Bukkit.getServer();
        setServer((Server) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{Server.class}, (instance, method, args) -> null));
    }

    @AfterEach
    void restoreServer() throws Exception {
        setServer(originalServer);
    }

    private static void setServer(Server server) throws Exception {
        Field field = Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        field.set(null, server);
    }

    @Test
    void aSpotNamesItsServerSoTheTeleportGoesThroughTheProxy() {
        PlayerLocation spot = RemoteTeleportRequests.parseSpot(BOB, "beta", "my+world|1.5|-60.0|2.5|90.0|0.0");
        assertEquals("beta", LazyLocation.serverIdOf(spot));
        assertEquals("my world", spot.getWorldName());
        assertEquals(BOB, spot.getPlayer());
        assertEquals(-60.0, spot.getY());
        assertNull(RemoteTeleportRequests.parseSpot(BOB, "beta", "|1|2|3|0|0"));
        assertNull(RemoteTeleportRequests.parseSpot(BOB, "beta", "world|x|2|3|0|0"));
        assertNull(RemoteTeleportRequests.parseSpot(BOB, "beta", null));
    }

    @Test
    void aTransferCanFollowAPlayer() {
        String base = CrossServerManager.formatPendingTeleport("beta", "world", 1, 2, 3, 0f, 0f);
        assertNull(CrossServerManager.parsePendingTeleport(base).follow(), "homes and warps have fixed coordinates");
        assertEquals(BOB, CrossServerManager.parsePendingTeleport(base + "|" + BOB).follow());
        assertNull(CrossServerManager.parsePendingTeleport(base + "|not-a-uuid"));
    }

    @Test
    void everyAnswerIsExplainedToTheRequester() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/com/bx/ultimateDonutSmp2/managers/RemoteTeleportRequests.java"));
        String handler = source.substring(source.indexOf("void receiveAnswer("), source.indexOf("public void cancelAll("));
        for (RemoteTeleportRequests.Answer answer : RemoteTeleportRequests.Answer.values()) {
            assertTrue(handler.contains("case " + answer + " ->"), "no reply for " + answer);
        }
        assertNotNull(RemoteTeleportRequests.Answer.valueOf("ACCEPTED"));
    }
}
