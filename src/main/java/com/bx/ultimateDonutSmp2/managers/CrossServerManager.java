package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Runs several servers on one shared database.
 *
 * <p>The switch lives in {@code database.yml} under {@code CROSS-SERVER}. It needs MySQL (or
 * MariaDB) and Redis; on anything else it refuses, says why in the console, and the server keeps
 * running on its own exactly as before. When it is on:</p>
 * <ul>
 *     <li>player saves write money and shards as a change rather than a total, so two servers
 *     paying the same player both count;</li>
 *     <li>a server that changed a balance says so over Redis, and the server that player is on
 *     pulls the new value in;</li>
 *     <li>each server marks the players it holds, and a join waits briefly for the previous server
 *     to finish saving before loading the player.</li>
 * </ul>
 */
public class CrossServerManager {

    public enum Mode {
        OFF,
        ACTIVE,
        REFUSED
    }

    static final String DEFAULT_CHANNEL = "ultimatedonutsmp2:sync";
    static final String DEFAULT_KEY_PREFIX = "ultimatedonutsmp2:";
    static final String MESSAGE_VERSION = "1";
    static final String TYPE_BALANCE = "BALANCE";
    static final String TYPE_REFRESH_ALL = "REFRESH_ALL";
    private static final UUID EVERYONE = new UUID(0L, 0L);
    static final long DEFAULT_HANDOFF_WAIT_MILLIS = 3000L;
    static final long MAX_HANDOFF_WAIT_MILLIS = 30000L;

    private static final long PRESENCE_TTL_SECONDS = 30L;
    private static final long PRESENCE_REFRESH_TICKS = 200L;
    private static final long HANDOFF_POLL_MILLIS = 50L;

    /** A parsed sync message. */
    record SyncMessage(String type, String senderToken, UUID playerUuid) {
    }

    private final UltimateDonutSmp2 plugin;
    private final String instanceToken = UUID.randomUUID().toString();
    private final Set<UUID> heldPlayers = ConcurrentHashMap.newKeySet();

    private volatile Mode mode = Mode.OFF;
    private volatile String refusal = "";
    private volatile String channel = DEFAULT_CHANNEL;
    private volatile String keyPrefix = DEFAULT_KEY_PREFIX;
    private volatile long handoffWaitMillis = DEFAULT_HANDOFF_WAIT_MILLIS;
    private volatile BukkitTask presenceTask;

    public CrossServerManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        stopPresenceTask();

        FileConfiguration config = plugin.getConfigManager().getDatabase();
        boolean enabled = config.getBoolean("CROSS-SERVER.ENABLED", false);
        String previousChannel = channel;
        channel = nonBlank(config.getString("CROSS-SERVER.CHANNEL"), DEFAULT_CHANNEL);
        keyPrefix = nonBlank(config.getString("CROSS-SERVER.KEY-PREFIX"), DEFAULT_KEY_PREFIX);
        handoffWaitMillis = Math.max(0L, Math.min(MAX_HANDOFF_WAIT_MILLIS,
                config.getLong("CROSS-SERVER.HANDOFF-WAIT-MS", DEFAULT_HANDOFF_WAIT_MILLIS)));

        RedisManager redis = plugin.getRedisManager();
        DatabaseManager database = plugin.getDatabaseManager();
        if (redis != null && mode == Mode.ACTIVE) {
            redis.unsubscribe(previousChannel);
        }

        String reason = refusalReason(
                enabled,
                storageType(database),
                database != null && database.isMySql() && database.getConnection() != null,
                redis != null && redis.isEnabled(),
                redis != null && redis.isConnected()
        );

        if (!enabled || reason != null) {
            mode = enabled ? Mode.REFUSED : Mode.OFF;
            refusal = reason == null ? "" : reason;
            if (database != null) {
                database.setSharedBalances(false);
                database.setBalanceChangeListener(null);
            }
            if (enabled) {
                plugin.getLogger().severe("Cross-server mode is NOT active: " + reason
                        + " This server keeps running on its own with the database it already has.");
            }
            return;
        }

        mode = Mode.ACTIVE;
        refusal = "";
        database.setSharedBalances(true);
        database.setBalanceChangeListener(this::announceBalanceChange);
        redis.subscribe(channel, this::handleMessage);
        startPresenceTask();
        plugin.getLogger().info("Cross-server mode is on as server '" + serverId()
                + "'. Player balances are shared through MySQL and kept in step over Redis channel '"
                + channel + "'.");
    }

    /**
     * Saves every player this server holds and lets go of them, while Redis is still up. The
     * shared save path stays on so the plugin's own final save cannot fall back to overwriting.
     * {@code savePlayers} is false while a server wipe is shutting down, which must not save.
     */
    public void shutdown(boolean savePlayers) {
        stopPresenceTask();
        if (mode != Mode.ACTIVE) {
            return;
        }
        if (savePlayers && plugin.getPlayerDataManager() != null) {
            plugin.getPlayerDataManager().saveAll();
        }
        RedisManager redis = plugin.getRedisManager();
        if (redis != null) {
            for (UUID uuid : heldPlayers) {
                redis.compareAndDelete(presenceKey(uuid), instanceToken);
            }
            redis.unsubscribe(channel);
        }
        heldPlayers.clear();
        if (plugin.getDatabaseManager() != null) {
            plugin.getDatabaseManager().setBalanceChangeListener(null);
        }
    }

    public Mode getMode() {
        return mode;
    }

    public boolean isActive() {
        return mode == Mode.ACTIVE;
    }

    public String getRefusal() {
        return refusal;
    }

    public String serverId() {
        FileConfiguration network = plugin.getConfigManager().getNetwork();
        String id = network == null ? null : network.getString("NETWORK.LOCAL_SERVER_ID");
        return nonBlank(id, "local");
    }

    /** One line for {@code /uds setup status}. */
    public String describe() {
        return switch (mode) {
            case OFF -> "off (single server)";
            case ACTIVE -> "on as '" + serverId() + "', balances shared";
            case REFUSED -> refusal;
        };
    }

    /** Marks a player as held by this server. Called once their data is in the cache. */
    public void markHeld(UUID uuid) {
        if (uuid == null || mode != Mode.ACTIVE) {
            return;
        }
        heldPlayers.add(uuid);
        runOffMainThread(() -> {
            RedisManager redis = plugin.getRedisManager();
            if (redis != null) {
                redis.setex(presenceKey(uuid), instanceToken, PRESENCE_TTL_SECONDS);
            }
        });
    }

    /** Lets go of a player. Called after their quit save has finished. */
    public void release(UUID uuid) {
        if (uuid == null || !heldPlayers.remove(uuid) || mode != Mode.ACTIVE) {
            return;
        }
        runOffMainThread(() -> {
            RedisManager redis = plugin.getRedisManager();
            if (redis != null) {
                redis.compareAndDelete(presenceKey(uuid), instanceToken);
            }
        });
    }

    /**
     * Waits for another server to finish saving a player who is moving here. Runs on the
     * pre-login thread, never on the main thread. Gives up after {@code HANDOFF-WAIT-MS} and loads
     * the player anyway: their money is safe either way, only the last moments of stats from the
     * other server could be missed.
     */
    public void awaitHandoff(UUID uuid) {
        if (uuid == null || mode != Mode.ACTIVE || handoffWaitMillis <= 0L || Bukkit.isPrimaryThread()) {
            return;
        }
        RedisManager redis = plugin.getRedisManager();
        if (redis == null) {
            return;
        }
        long deadline = System.currentTimeMillis() + handoffWaitMillis;
        while (true) {
            String holder = redis.get(presenceKey(uuid));
            if (!isHeldElsewhere(holder, instanceToken)) {
                return;
            }
            if (System.currentTimeMillis() >= deadline) {
                plugin.getLogger().warning("Player " + uuid + " is still marked online on another server after "
                        + handoffWaitMillis + " ms. Loading their data anyway.");
                return;
            }
            try {
                Thread.sleep(HANDOFF_POLL_MILLIS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /** Tells the server holding this player that their balance changed in the database. */
    public void announceBalanceChange(UUID uuid) {
        if (uuid == null) {
            return;
        }
        publish(formatMessage(TYPE_BALANCE, instanceToken, uuid));
    }

    /** Tells every server to reload the balances of everyone it holds, after a network-wide wipe. */
    public void announceAllBalancesChanged() {
        publish(formatMessage(TYPE_REFRESH_ALL, instanceToken, EVERYONE));
    }

    private void publish(String payload) {
        if (mode != Mode.ACTIVE) {
            return;
        }
        runOffMainThread(() -> {
            RedisManager redis = plugin.getRedisManager();
            if (redis != null) {
                redis.publish(channel, payload);
            }
        });
    }

    private void handleMessage(String payload) {
        SyncMessage message = parseMessage(payload);
        if (message == null || instanceToken.equals(message.senderToken())) {
            return;
        }
        if (TYPE_BALANCE.equals(message.type()) && heldPlayers.contains(message.playerUuid())) {
            refreshBalances(message.playerUuid());
        } else if (TYPE_REFRESH_ALL.equals(message.type())) {
            refreshBalances(null);
        }
    }

    /** Reloads one held player's balances, or everyone's when {@code uuid} is null. */
    private void refreshBalances(UUID uuid) {
        if (!plugin.isEnabled()) {
            return;
        }
        // The player cache belongs to the main thread; the database reads do not.
        plugin.getSpigotScheduler().runGlobal(() -> {
            List<PlayerData> targets = new ArrayList<>();
            if (uuid == null) {
                targets.addAll(plugin.getPlayerDataManager().getAll());
            } else {
                PlayerData data = plugin.getPlayerDataManager().get(uuid);
                if (data != null) {
                    targets.add(data);
                }
            }
            if (targets.isEmpty()) {
                return;
            }
            plugin.getSpigotScheduler().runAsync(() -> {
                for (PlayerData data : targets) {
                    plugin.getDatabaseManager().refreshPlayerBalances(data);
                }
            });
        });
    }

    private void startPresenceTask() {
        if (!plugin.isEnabled()) {
            return;
        }
        presenceTask = plugin.getSpigotScheduler().runAsyncTimer(() -> {
            RedisManager redis = plugin.getRedisManager();
            if (redis == null || mode != Mode.ACTIVE) {
                return;
            }
            for (UUID uuid : heldPlayers) {
                redis.setex(presenceKey(uuid), instanceToken, PRESENCE_TTL_SECONDS);
            }
        }, PRESENCE_REFRESH_TICKS, PRESENCE_REFRESH_TICKS);
    }

    private void stopPresenceTask() {
        BukkitTask task = presenceTask;
        presenceTask = null;
        if (task != null) {
            try {
                task.cancel();
            } catch (RuntimeException exception) {
                plugin.getLogger().log(Level.FINE, "Failed to cancel the cross-server presence task", exception);
            }
        }
    }

    private void runOffMainThread(Runnable runnable) {
        if (Bukkit.isPrimaryThread() && plugin.isEnabled()) {
            plugin.getSpigotScheduler().runAsync(runnable);
        } else {
            runnable.run();
        }
    }

    private String presenceKey(UUID uuid) {
        return keyPrefix + "presence:" + uuid;
    }

    private static String storageType(DatabaseManager database) {
        if (database == null) {
            return "UNKNOWN";
        }
        if (database.isMySql()) {
            return "MYSQL";
        }
        return database.isMongoDb() ? "MONGODB" : "SQLITE";
    }

    /** Why cross-server mode cannot start, or {@code null} when it can. */
    static String refusalReason(
            boolean enabled,
            String storageType,
            boolean mySqlConnected,
            boolean redisEnabled,
            boolean redisConnected
    ) {
        if (!enabled) {
            return null;
        }
        String type = storageType == null ? "" : storageType.toUpperCase(Locale.ROOT);
        switch (type) {
            case "SQLITE" -> {
                return "DATABASE.TYPE is SQLITE, a file only this server can open. Point every server at the same"
                        + " MYSQL database (MySQL or MariaDB).";
            }
            case "MONGODB" -> {
                return "DATABASE.TYPE is MONGODB, which keeps a local copy and rewrites every collection on"
                        + " autosave, so servers would overwrite each other. Use MYSQL (MySQL or MariaDB).";
            }
            case "MYSQL" -> {
                if (!mySqlConnected) {
                    return "the MySQL connection failed at startup. Fix DATABASE.MYSQL and restart.";
                }
            }
            default -> {
                return "DATABASE.TYPE " + type + " is not supported for cross-server mode. Use MYSQL.";
            }
        }
        if (!redisEnabled) {
            return "REDIS.ENABLED is false. Cross-server mode needs Redis to tell the other servers when a"
                    + " balance changes and when a player switches servers.";
        }
        if (!redisConnected) {
            return "Redis is enabled but could not be reached. Check REDIS.HOST and REDIS.PORT.";
        }
        return null;
    }

    /** Whether a presence key value means another server instance still holds the player. */
    static boolean isHeldElsewhere(String holder, String ownToken) {
        return holder != null && !holder.isBlank() && !holder.equals(ownToken);
    }

    static String formatMessage(String type, String senderToken, UUID playerUuid) {
        return MESSAGE_VERSION + "|" + type + "|" + senderToken + "|" + playerUuid;
    }

    static SyncMessage parseMessage(String payload) {
        if (payload == null || payload.isBlank()) {
            return null;
        }
        String[] parts = payload.split("\\|", -1);
        if (parts.length != 4 || !MESSAGE_VERSION.equals(parts[0]) || parts[1].isBlank() || parts[2].isBlank()) {
            return null;
        }
        try {
            return new SyncMessage(parts[1], parts[2], UUID.fromString(parts[3]));
        } catch (IllegalArgumentException invalidUuid) {
            return null;
        }
    }

    private static String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
