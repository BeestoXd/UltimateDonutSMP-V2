package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every manager that registers a Redis channel at startup replaces the subscriber connection. Doing
 * that with UNSUBSCRIBE from another thread broke the SUBSCRIBE still being written, marked Redis as
 * down and left cross-server mode refused until a reload (#350). Cross-server duels polled Redis on
 * the main thread and froze the server when it stopped answering (#351).
 */
class RedisSubscriberRestartTest {

    private static final Path MANAGERS = Path.of("src/main/java/com/bx/ultimateDonutSmp2/managers");

    private static String read(String file) throws IOException {
        return Files.readString(MANAGERS.resolve(file)).replace("\r\n", "\n");
    }

    private static String body(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(start >= 0, "missing " + signature);
        int depth = 0;
        for (int i = source.indexOf('{', start); i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return source.substring(start, i + 1);
            }
        }
        throw new AssertionError("unbalanced braces after " + signature);
    }

    @Test
    void replacingTheSubscriberNeverWritesToTheOldConnection() throws IOException {
        String redis = read("RedisManager.java");
        assertFalse(redis.contains(".unsubscribe();"), "UNSUBSCRIBE from another thread corrupts the connection");
        assertTrue(body(redis, "private void stop()").contains("current.disconnect()"));
    }

    @Test
    void aFailedSubscriberConnectionDoesNotMarkRedisAsDown() throws IOException {
        String session = body(read("RedisManager.java"), "private final class SubscriberSession");
        assertFalse(session.contains("connected = "), "only calls that use the pool may move the flag");
    }

    @Test
    void crossServerModeAsksRedisInsteadOfReadingTheLastResult() throws IOException {
        String reload = body(read("CrossServerManager.java"), "public void reload()");
        assertTrue(reload.contains("redis.ping()"));
        assertFalse(reload.contains("isConnected()"));
        assertTrue(reload.contains("startRedisRetryTask()"));
        assertTrue(reload.contains("setSharedBalances(waitsForRedis)"));
    }

    @Test
    void onlyAMissingRedisIsWorthWaitingFor() {
        assertTrue(CrossServerManager.waitsForRedis(true, true, true));
        assertFalse(CrossServerManager.waitsForRedis(false, true, true), "cross-server mode is off");
        assertFalse(CrossServerManager.waitsForRedis(true, false, true), "SQLite, MongoDB or a dead MySQL");
        assertFalse(CrossServerManager.waitsForRedis(true, true, false), "REDIS.ENABLED is false");
    }

    @Test
    void duelMatchmakingKeepsRedisOffTheMainThread() throws IOException {
        String duels = read("DuelManager.java");
        for (String method : new String[] {
                "private void publishCrossServerQueueJoin(",
                "private void removeCrossServerQueueEntry(",
                "private void attemptCrossServerMatchmaking()",
                "private void publishTransferRequest("
        }) {
            String body = body(duels, method);
            int io = body.indexOf("runCrossServerIo(");
            assertTrue(io >= 0, method + " has to hand its Redis calls to the duels thread");
            assertEquals(-1, body.substring(0, io).indexOf("getRedisManager()"), method + " calls Redis before that");
        }
        assertFalse(body(duels, "private void pairCrossServerPlayers(").contains("getRedisManager()"));
        assertTrue(body(duels, "private void handleCrossServerPayload(").contains("runGlobal("));
    }
}
