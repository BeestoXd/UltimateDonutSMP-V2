package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import org.bukkit.configuration.file.FileConfiguration;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.JedisPubSub;
import redis.clients.jedis.params.SetParams;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;

public class RedisManager {

    private static final String ROOT_PATH = "REDIS";

    private final UltimateDonutSmp2 plugin;
    private final Object lifecycleLock = new Object();
    private final Map<String, Consumer<String>> subscriptions = new ConcurrentHashMap<>();

    private volatile JedisPool pool;
    private volatile SubscriberSession subscriber;
    private volatile boolean connected;
    private volatile String lastFailureMessage = "";

    public RedisManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        synchronized (lifecycleLock) {
            stopSubscriber(false);
            subscriptions.clear();
            closePool();
            connected = false;
            lastFailureMessage = "";

            if (!isEnabled()) {
                plugin.getLogger().info("Redis integration is disabled.");
                return;
            }

            pool = createPool();
            testConnection();
        }
    }

    public void shutdown() {
        synchronized (lifecycleLock) {
            stopSubscriber(true);
            closePool();
            connected = false;
        }
    }

    public boolean isEnabled() {
        return getConfig().getBoolean(ROOT_PATH + ".ENABLED", true);
    }

    public boolean isConnected() {
        return connected;
    }

    /**
     * Asks Redis right now instead of trusting the last result, for a caller that decides something
     * long-lived on the answer. Blocks for up to {@code REDIS.TIMEOUT}.
     */
    public boolean ping() {
        return withJedis(jedis -> "PONG".equalsIgnoreCase(jedis.ping()), false);
    }

    public boolean publish(String channel, String payload) {
        if (!isEnabled() || channel == null || channel.isBlank() || payload == null) {
            return false;
        }

        JedisPool currentPool = pool;
        if (currentPool == null) {
            return false;
        }

        try (Jedis jedis = currentPool.getResource()) {
            jedis.publish(channel, payload);
            connected = true;
            lastFailureMessage = "";
            return true;
        } catch (Exception exception) {
            connected = false;
            logFailure("redis publish failed: " + exception.getMessage());
            return false;
        }
    }

    public boolean setIfAbsent(String key, String value, long ttlSeconds) {
        if (key == null || key.isBlank() || value == null) {
            return false;
        }
        return withJedis(jedis -> {
            SetParams params = SetParams.setParams().nx();
            if (ttlSeconds > 0L) {
                params.ex(ttlSeconds);
            }
            return "OK".equalsIgnoreCase(jedis.set(key, value, params));
        }, false);
    }

    public boolean setex(String key, String value, long ttlSeconds) {
        if (key == null || key.isBlank() || value == null || ttlSeconds <= 0L) {
            return false;
        }
        return withJedis(jedis -> {
            jedis.setex(key, ttlSeconds, value);
            return true;
        }, false);
    }

    public String get(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        return withJedis(jedis -> jedis.get(key), null);
    }

    public long del(String... keys) {
        if (keys == null || keys.length == 0) {
            return 0L;
        }
        return withJedis(jedis -> jedis.del(keys), 0L);
    }

    public boolean compareAndDelete(String key, String expectedValue) {
        if (key == null || key.isBlank() || expectedValue == null) {
            return false;
        }
        return withJedis(jedis -> {
            Object result = jedis.eval(
                    "if redis.call('get', KEYS[1]) == ARGV[1] then "
                            + "return redis.call('del', KEYS[1]) else return 0 end",
                    List.of(key),
                    List.of(expectedValue)
            );
            return result instanceof Number number && number.longValue() > 0L;
        }, false);
    }

    public boolean expire(String key, long ttlSeconds) {
        if (key == null || key.isBlank() || ttlSeconds <= 0L) {
            return false;
        }
        return withJedis(jedis -> jedis.expire(key, ttlSeconds) > 0L, false);
    }

    public boolean zadd(String key, double score, String member) {
        if (key == null || key.isBlank() || member == null || member.isBlank()) {
            return false;
        }
        return withJedis(jedis -> jedis.zadd(key, score, member) >= 0L, false);
    }

    public long zrem(String key, String... members) {
        if (key == null || key.isBlank() || members == null || members.length == 0) {
            return 0L;
        }
        return withJedis(jedis -> jedis.zrem(key, members), 0L);
    }

    public List<String> zrange(String key, long start, long stop) {
        if (key == null || key.isBlank()) {
            return List.of();
        }
        return withJedis(jedis -> jedis.zrange(key, start, stop), Collections.emptyList());
    }

    public List<String> zrangeByScore(String key, double min, double max) {
        if (key == null || key.isBlank()) {
            return List.of();
        }
        return withJedis(jedis -> jedis.zrangeByScore(key, min, max), Collections.emptyList());
    }

    public boolean hset(String key, Map<String, String> values) {
        if (key == null || key.isBlank() || values == null || values.isEmpty()) {
            return false;
        }
        return withJedis(jedis -> {
            jedis.hset(key, values);
            return true;
        }, false);
    }

    public Map<String, String> hgetAll(String key) {
        if (key == null || key.isBlank()) {
            return Map.of();
        }
        return withJedis(jedis -> jedis.hgetAll(key), Map.of());
    }

    public void subscribe(String channel, Consumer<String> messageConsumer) {
        Objects.requireNonNull(messageConsumer, "messageconsumer");

        synchronized (lifecycleLock) {
            String normalizedChannel = normalizeChannel(channel);
            if (normalizedChannel.isBlank()) {
                return;
            }

            subscriptions.put(normalizedChannel, messageConsumer);
            restartSubscriber();
        }
    }

    public void unsubscribe(String channel) {
        synchronized (lifecycleLock) {
            String normalizedChannel = normalizeChannel(channel);
            if (normalizedChannel.isBlank()) {
                return;
            }

            if (subscriptions.remove(normalizedChannel) != null) {
                restartSubscriber();
            }
        }
    }

    /**
     * Whether a consumer is still registered for the channel. reload() drops every subscription,
     * so a manager that remembers its own "already subscribed" flag has to check this as well.
     */
    public boolean isSubscribed(String channel) {
        String normalizedChannel = normalizeChannel(channel);
        return !normalizedChannel.isBlank() && subscriptions.containsKey(normalizedChannel);
    }

    public void stopSubscriber() {
        synchronized (lifecycleLock) {
            stopSubscriber(true);
        }
    }

    private <T> T withJedis(Function<Jedis, T> operation, T fallback) {
        if (!isEnabled() || operation == null) {
            return fallback;
        }

        JedisPool currentPool = pool;
        if (currentPool == null) {
            return fallback;
        }

        try (Jedis jedis = currentPool.getResource()) {
            T result = operation.apply(jedis);
            connected = true;
            lastFailureMessage = "";
            return result;
        } catch (Exception exception) {
            connected = false;
            logFailure("Redis operation failed: " + exception.getMessage());
            return fallback;
        }
    }

    private void restartSubscriber() {
        stopSubscriber(false);

        String[] channels = subscriptions.keySet().stream()
                .filter(channel -> channel != null && !channel.isBlank())
                .toArray(String[]::new);
        if (!isEnabled() || pool == null || channels.length == 0) {
            return;
        }

        SubscriberSession session = new SubscriberSession(channels);
        subscriber = session;
        Thread thread = new Thread(session, "UltimateDonutSmp2-RedisSubscriber");
        thread.setDaemon(true);
        thread.start();
    }

    private void stopSubscriber(boolean clearSubscriptions) {
        SubscriberSession current = subscriber;
        subscriber = null;
        if (current != null) {
            current.stop();
        }

        if (clearSubscriptions) {
            subscriptions.clear();
        }
    }

    /**
     * One subscriber connection and the thread reading it. Channels are registered one after another
     * while the plugin starts, and each one replaces the session. Sending UNSUBSCRIBE from the
     * registering thread used to land inside the SUBSCRIBE this thread was still writing, which
     * Redis answers with a protocol error (#350). Stopping a session closes its connection instead
     * and writes nothing.
     */
    private final class SubscriberSession implements Runnable {

        private final String[] channels;
        private final CountDownLatch stopSignal = new CountDownLatch(1);
        private volatile Jedis connection;

        private SubscriberSession(String[] channels) {
            this.channels = channels;
        }

        private boolean stopped() {
            return stopSignal.getCount() == 0L;
        }

        private void stop() {
            stopSignal.countDown();
            Jedis current = connection;
            if (current != null) {
                try {
                    current.disconnect();
                } catch (Exception ignored) {
                    // Already closed.
                }
            }
        }

        @Override
        public void run() {
            while (!stopped() && isEnabled()) {
                JedisPool currentPool = pool;
                if (currentPool == null) {
                    return;
                }

                try (Jedis jedis = currentPool.getResource()) {
                    connection = jedis;
                    if (stopped()) {
                        return;
                    }
                    jedis.subscribe(new JedisPubSub() {
                        @Override
                        public void onMessage(String subscribedChannel, String message) {
                            Consumer<String> consumer = subscriptions.get(subscribedChannel);
                            if (consumer != null && !stopped()) {
                                consumer.accept(message);
                            }
                        }
                    }, channels);
                } catch (Exception exception) {
                    // Only this connection failed. Whether Redis itself answers is for the calls
                    // that use the pool to say, so the connected flag stays out of it.
                    if (!stopped()) {
                        logFailure("redis subscriber failed: " + exception.getMessage());
                        waitBeforeReconnect();
                    }
                } finally {
                    connection = null;
                }
            }
        }

        private void waitBeforeReconnect() {
            try {
                stopSignal.await(getReconnectDelayMillis(), TimeUnit.MILLISECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                stopSignal.countDown();
            }
        }
    }

    private String normalizeChannel(String channel) {
        return channel == null ? "" : channel.trim();
    }

    private JedisPool createPool() {
        FileConfiguration config = getConfig();
        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(Math.max(1, config.getInt(ROOT_PATH + ".MAX-TOTAL", 50)));
        poolConfig.setMaxIdle(Math.max(0, config.getInt(ROOT_PATH + ".MAX-IDLE", 10)));
        poolConfig.setMinIdle(Math.max(0, config.getInt(ROOT_PATH + ".MIN-IDLE", 5)));
        poolConfig.setTestOnBorrow(config.getBoolean(ROOT_PATH + ".TEST-ON-BORROW", false));
        poolConfig.setTestOnReturn(config.getBoolean(ROOT_PATH + ".TEST-ON-RETURN", false));
        poolConfig.setTestWhileIdle(config.getBoolean(ROOT_PATH + ".TEST-WHILE-IDLE", false));

        String host = config.getString(ROOT_PATH + ".HOST", "localhost");
        int port = Math.max(1, Math.min(65535, config.getInt(ROOT_PATH + ".PORT", 6379)));
        int timeout = Math.max(250, config.getInt(ROOT_PATH + ".TIMEOUT", 2000));
        String password = config.getString(ROOT_PATH + ".PASSWORD", "");
        if (password != null && password.isBlank()) {
            password = null;
        }
        int database = Math.max(0, config.getInt(ROOT_PATH + ".DATABASE", 0));

        return new JedisPool(poolConfig, host, port, timeout, password, database);
    }

    private void testConnection() {
        JedisPool currentPool = pool;
        if (currentPool == null) {
            return;
        }

        try (Jedis jedis = currentPool.getResource()) {
            jedis.ping();
            connected = true;
            lastFailureMessage = "";
        } catch (Exception exception) {
            connected = false;
            logFailure("redis connection failed: " + exception.getMessage());
        }
    }

    private void closePool() {
        JedisPool currentPool = pool;
        pool = null;
        if (currentPool != null) {
            try {
                currentPool.close();
            } catch (Exception ignored) {
            }
        }
    }

    private long getReconnectDelayMillis() {
        return Math.max(1000L, getConfig().getLong(ROOT_PATH + ".RECONNECT-DELAY-MS", 5000L));
    }

    private void logFailure(String message) {
        String safeMessage = message == null ? "Redis operation failed." : message;
        if (safeMessage.equals(lastFailureMessage)) {
            return;
        }
        lastFailureMessage = safeMessage;
        plugin.getLogger().warning(safeMessage);
    }

    private FileConfiguration getConfig() {
        return plugin.getConfigManager().getDatabase();
    }
}
