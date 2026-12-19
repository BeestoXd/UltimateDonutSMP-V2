package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * /ultimatedonutsmp2 reload reloads Redis from inside NetworkStaffChatManager.reload(), and
 * RedisManager.reload() clears every subscription. Orders, duels and maintenance had already
 * subscribed by then, and orders and duels kept a flag saying they were still subscribed, so
 * cross-server order events, duel requests and maintenance broadcasts went quiet until a restart
 * (#329).
 */
class RedisReloadResubscribeTest {

    private static final Path MAIN = Path.of("src/main/java/com/bx/ultimateDonutSmp2/UltimateDonutSmp2.java");
    private static final Path MANAGERS = Path.of("src/main/java/com/bx/ultimateDonutSmp2/managers");

    private static String read(Path path) throws IOException {
        return Files.readString(path).replace("\r\n", "\n");
    }

    private static String methodBody(String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(start >= 0, "missing " + signature);
        int open = source.indexOf('{', start);
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return source.substring(open, i + 1);
            }
        }
        throw new AssertionError("unbalanced braces after " + signature);
    }

    @Test
    void staffChatReloadIsWhereRedisDropsItsSubscriptions() throws IOException {
        String redisReload = methodBody(read(MANAGERS.resolve("RedisManager.java")), "public void reload()");
        assertTrue(redisReload.contains("subscriptions.clear()"));

        String staffChatReload = methodBody(read(MANAGERS.resolve("NetworkStaffChatManager.java")), "public void reload()");
        assertTrue(staffChatReload.contains("plugin.getRedisManager().reload()"),
                "the ordering check below assumes Redis is reloaded from the staff chat manager");
    }

    @Test
    void ordersDuelsAndMaintenanceSubscribeAgainAfterRedisReloads() throws IOException {
        String reload = methodBody(read(MAIN), "public void reloadAllPluginConfigurations()");
        int redisReload = reload.indexOf("networkStaffChatManager.reload();");
        assertTrue(redisReload >= 0);

        for (String call : new String[] {
                "ordersManager.initializeNetworkSync();",
                "duelManager.initializeCrossServer();",
                "maintenanceManager.initializeRedisListener();"
        }) {
            int at = reload.lastIndexOf(call);
            assertTrue(at > redisReload, call + " has to run after Redis drops its subscriptions");
        }
    }

    @Test
    void ordersDoNotTrustTheirOwnFlagAlone() throws IOException {
        String sync = methodBody(read(MANAGERS.resolve("OrdersManager.java")), "public void initializeNetworkSync()");
        assertTrue(sync.contains("plugin.getRedisManager().isSubscribed(networkChannel)"),
                "a stale networkSubscribed flag would skip the subscribe after a Redis reload");
    }

    @Test
    void duelsDoNotTrustTheirOwnFlagAlone() throws IOException {
        String init = methodBody(read(MANAGERS.resolve("DuelManager.java")), "public void initializeCrossServer()");
        assertTrue(init.contains("plugin.getRedisManager().isSubscribed(channel)"),
                "a stale crossServerSubscribed flag would skip the subscribe after a Redis reload");
    }

    @Test
    @SuppressWarnings("unchecked")
    void isSubscribedFollowsTheRegisteredChannels() throws Exception {
        RedisManager redis = new RedisManager(null);
        Field field = RedisManager.class.getDeclaredField("subscriptions");
        field.setAccessible(true);
        Map<String, Consumer<String>> subscriptions = (Map<String, Consumer<String>>) field.get(redis);

        assertFalse(redis.isSubscribed("ultimatedonutsmp2:orders"));

        subscriptions.put("ultimatedonutsmp2:orders", message -> { });
        assertTrue(redis.isSubscribed("ultimatedonutsmp2:orders"));
        assertTrue(redis.isSubscribed("  ultimatedonutsmp2:orders "), "channels are trimmed on subscribe");
        assertFalse(redis.isSubscribed(null));
        assertFalse(redis.isSubscribed(" "));

        subscriptions.clear();
        assertFalse(redis.isSubscribed("ultimatedonutsmp2:orders"), "what RedisManager.reload() leaves behind");
    }
}
