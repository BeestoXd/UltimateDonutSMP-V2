package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.commands.PunishmentMessages;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.PunishmentRecord;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.LazyLocation;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.scheduler.BukkitTask;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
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
 *     <li>each server marks the players it holds. A player switching servers reaches the new one
 *     before the old one has saved them, so the new server holds back saving them until the old
 *     one reports its save, then reads their row again.</li>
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
    static final String TYPE_AUCTIONS = "AUCTIONS";
    static final String TYPE_AUCTION_SOLD = "AUCTION_SOLD";
    static final String TYPE_TEAM = "TEAM";
    static final String TYPE_BOUNTY = "BOUNTY";
    static final String TYPE_FOLLOWS = "FOLLOWS";
    static final String TYPE_IGNORES = "IGNORES";
    static final String TYPE_CRATE_KEYS = "CRATE_KEYS";
    static final String TYPE_WARPS = "WARPS";
    static final String TYPE_SAVED = "SAVED";
    static final String TYPE_PUNISHMENT = "PUNISHMENT";
    static final String TYPE_VOICE_MUTE = "VOICE_MUTE";
    static final String TYPE_PLAYER_DATA_RESET = "PLAYER_DATA_RESET";
    static final String TYPE_STATS_WIPED = "STATS_WIPED";
    static final String TYPE_FREEZE = "FREEZE";
    static final String TYPE_HIDE = "HIDE";
    static final String TYPE_ROSTER = "ROSTER";
    static final String TYPE_ROSTER_REQUEST = "ROSTER_REQUEST";
    static final String TYPE_ROSTER_GONE = "ROSTER_GONE";
    static final String TYPE_NOTICE = "NOTICE";
    static final String TYPE_TEAM_LINE = "TEAM_LINE";
    static final String TYPE_CHAT = "CHAT";
    static final String TYPE_KEY_ALL = "KEY_ALL";
    static final String TYPE_KEY_ALL_ANSWER = "KEY_ALL_ANSWER";
    static final String NOTICE_MESSAGE = "MESSAGE";
    static final String NOTICE_MESSAGE_RESULT = "MESSAGE_RESULT";
    static final String NOTICE_TEAM_INVITE = "TEAM_INVITE";
    static final String NOTICE_TEAM_INVITE_ANSWER = "TEAM_INVITE_ANSWER";
    static final String NOTICE_TEAM_KICKED = "TEAM_KICKED";
    static final String NOTICE_TPA_REQUEST = "TPA_REQUEST";
    static final String NOTICE_TPA_ANSWER = "TPA_ANSWER";
    static final String NOTICE_TPA_CANCEL = "TPA_CANCEL";
    public static final String NOTICE_MONEY_PAID = "MONEY_PAID";
    public static final String NOTICE_SHARDS_PAID = "SHARDS_PAID";
    static final String NOTICE_ORDER_DELIVERY = "ORDER_DELIVERY";
    private static final long PENDING_TELEPORT_TTL_SECONDS = 60L;
    /** How long /r still knows its conversation after a server switch. */
    private static final long REPLY_TTL_SECONDS = 600L;
    private static final long PENDING_TELEPORT_DELAY_TICKS = 10L;
    private static final UUID EVERYONE = new UUID(0L, 0L);
    static final long DEFAULT_HANDOFF_WAIT_MILLIS = 10000L;
    static final long MAX_HANDOFF_WAIT_MILLIS = 30000L;

    private static final long PRESENCE_TTL_SECONDS = 30L;
    private static final long PRESENCE_REFRESH_TICKS = 200L;
    private static final long REDIS_RETRY_TICKS = 200L;

    /**
     * Something for one player, handled by whichever server they are on.
     *
     * @param kind   one of the {@code NOTICE_} constants
     * @param fields whatever that kind needs, in the order its sender wrote them
     */
    record Notice(UUID player, String kind, List<String> fields) {
    }

    /** A parsed sync message. The argument is a player UUID, a team name or an auction sale. */
    record SyncMessage(String type, String senderToken, String argument) {
        UUID uuidArgument() {
            try {
                return UUID.fromString(argument);
            } catch (IllegalArgumentException invalidUuid) {
                return null;
            }
        }
    }

    /** What an {@code AUCTION_SOLD} message carries, so the seller's server can tell them. */
    record AuctionSale(long listingId, UUID buyerUuid, String buyerName) {
    }

    /** What a {@code PUNISHMENT} message carries: the record, and which message ending to use. */
    record PunishmentNotice(long recordId, boolean closingAdvice) {
    }

    private final UltimateDonutSmp2 plugin;
    private final String instanceToken = UUID.randomUUID().toString();
    private final Set<UUID> heldPlayers = ConcurrentHashMap.newKeySet();
    private final HandoffTracker handoffs = new HandoffTracker();
    private final NetworkRoster roster = new NetworkRoster();
    private final RemoteTeleportRequests teleportRequests;
    private final NetworkKeyAll keyAll;
    private final NetworkChat chat;
    private final java.util.concurrent.atomic.AtomicBoolean rosterQueued =
            new java.util.concurrent.atomic.AtomicBoolean(false);
    /** Players logging in who had team chat on at the server they are coming from. */
    private final Set<UUID> teamChatArrivals = ConcurrentHashMap.newKeySet();
    private final java.util.Map<UUID, UUID> replyArrivals = new ConcurrentHashMap<>();

    private volatile Mode mode = Mode.OFF;
    private volatile String refusal = "";
    private volatile String channel = DEFAULT_CHANNEL;
    private volatile String keyPrefix = DEFAULT_KEY_PREFIX;
    private volatile long handoffWaitMillis = DEFAULT_HANDOFF_WAIT_MILLIS;
    private volatile BukkitTask presenceTask;
    private volatile BukkitTask redisRetryTask;

    public CrossServerManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
        this.teleportRequests = new RemoteTeleportRequests(plugin);
        this.keyAll = new NetworkKeyAll(plugin);
        this.chat = new NetworkChat(plugin);
        reload();
    }

    public void reload() {
        stopPresenceTask();
        stopRedisRetryTask();

        FileConfiguration config = plugin.getConfigManager().getDatabase();
        boolean enabled = config.getBoolean("NETWORK-SYNC.ENABLED", false);
        String previousChannel = channel;
        String previousKeyPrefix = keyPrefix;
        channel = nonBlank(config.getString("NETWORK-SYNC.CHANNEL"), DEFAULT_CHANNEL);
        keyPrefix = nonBlank(config.getString("NETWORK-SYNC.KEY-PREFIX"), DEFAULT_KEY_PREFIX);
        handoffWaitMillis = Math.max(0L, Math.min(MAX_HANDOFF_WAIT_MILLIS,
                config.getLong("NETWORK-SYNC.HANDOFF-WAIT-MS", DEFAULT_HANDOFF_WAIT_MILLIS)));

        RedisManager redis = plugin.getRedisManager();
        DatabaseManager database = plugin.getDatabaseManager();
        if (redis != null && mode == Mode.ACTIVE) {
            redis.unsubscribe(previousChannel);
        }

        boolean mySqlConnected = database != null && database.isMySql() && database.getConnection() != null;
        boolean redisEnabled = redis != null && redis.isEnabled();
        String reason = refusalReason(
                enabled,
                storageType(database),
                mySqlConnected,
                redisEnabled,
                enabled && mySqlConnected && redisEnabled && redis.ping()
        );

        if (!enabled || reason != null) {
            mode = enabled ? Mode.REFUSED : Mode.OFF;
            refusal = reason == null ? "" : reason;
            letGoOfEveryone(redis, previousKeyPrefix);
            roster.clear();
            boolean waitsForRedis = waitsForRedis(enabled, mySqlConnected, redisEnabled);
            if (database != null) {
                // The other servers still use this database, so balances go in as changes even while
                // Redis is away. Writing totals would undo whatever they paid out in the meantime.
                database.setSharedBalances(waitsForRedis);
                database.setBalanceChangeListener(null);
            }
            if (enabled) {
                plugin.getLogger().severe("Cross-server mode is NOT active: " + reason
                        + (waitsForRedis
                        ? " It turns on by itself once Redis answers. Until then changes made on other"
                                + " servers only show up here after a player rejoins."
                        : " This server keeps running on its own with the database it already has."));
            }
            if (waitsForRedis) {
                startRedisRetryTask();
            }
            return;
        }

        mode = Mode.ACTIVE;
        refusal = "";
        database.setSharedBalances(true);
        database.setBalanceChangeListener(this::announceBalanceChange);
        redis.subscribe(channel, this::handleMessage);
        startPresenceTask();
        holdOnlinePlayers();
        refreshBalances(null);
        publish(formatMessage(TYPE_ROSTER_REQUEST, instanceToken, "-"));
        queueRoster();
        plugin.getLogger().info("Cross-server mode is on as server '" + serverId()
                + "'. Player balances are shared through MySQL and kept in step over Redis channel '"
                + channel + "'.");
    }

    /**
     * Holds everyone already online. A reload can turn cross-server mode on while players are on
     * this server, and they would otherwise stay invisible to the network until they rejoin.
     */
    private void holdOnlinePlayers() {
        PlayerDataManager players = plugin.getPlayerDataManager();
        if (players == null) {
            return;
        }
        for (PlayerData data : new ArrayList<>(players.getAll())) {
            markHeld(data.getUuid());
        }
    }

    /** Drops this server's claim on its players when a reload turns cross-server mode off. */
    private void letGoOfEveryone(RedisManager redis, String presencePrefix) {
        if (heldPlayers.isEmpty()) {
            return;
        }
        List<UUID> released = new ArrayList<>(heldPlayers);
        heldPlayers.clear();
        handoffs.clear();
        if (redis == null) {
            return;
        }
        runOffMainThread(() -> {
            for (UUID uuid : released) {
                redis.compareAndDelete(presencePrefix + "presence:" + uuid, instanceToken);
            }
        });
    }

    /**
     * Saves every player this server holds and lets go of them, while Redis is still up. The
     * shared save path stays on so the plugin's own final save cannot fall back to overwriting.
     * {@code savePlayers} is false while a server wipe is shutting down, which must not save.
     */
    public void shutdown(boolean savePlayers) {
        stopPresenceTask();
        stopRedisRetryTask();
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
                redis.publish(channel, formatMessage(TYPE_SAVED, instanceToken, uuid));
            }
            redis.publish(channel, formatMessage(TYPE_ROSTER_GONE, instanceToken, "-"));
            redis.unsubscribe(channel);
        }
        heldPlayers.clear();
        handoffs.clear();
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
        queueRoster();
        if (teamChatArrivals.remove(uuid) && plugin.getTeamManager() != null) {
            plugin.getTeamManager().setTeamChat(uuid, true);
        }
        UUID replyTarget = replyArrivals.remove(uuid);
        if (replyTarget != null && plugin.getPrivateMessageManager() != null) {
            plugin.getPrivateMessageManager().restoreReplyTarget(uuid, replyTarget);
        }
        // The server they came from may have reported its save while they were still logging in.
        if (handoffs.takeSaved(uuid)) {
            reloadArrivedPlayer(uuid);
        }
    }

    /**
     * Lets go of a player. Called after their quit save has finished, and tells the server they
     * moved to that the row is final now.
     */
    public void release(UUID uuid) {
        if (uuid != null) {
            handoffs.forget(uuid);
        }
        if (uuid == null || !heldPlayers.remove(uuid) || mode != Mode.ACTIVE) {
            return;
        }
        queueRoster();
        String saved = formatMessage(TYPE_SAVED, instanceToken, uuid);
        runOffMainThread(() -> {
            RedisManager redis = plugin.getRedisManager();
            if (redis != null) {
                redis.compareAndDelete(presenceKey(uuid), instanceToken);
                redis.publish(channel, saved);
            }
        });
    }

    /**
     * Whether this server must not write a player's row yet, because the server they came from has
     * not reported its save. Balances can still be written: they go in as changes.
     */
    public boolean savesPaused(UUID uuid) {
        return mode == Mode.ACTIVE && handoffs.savesPaused(uuid, System.currentTimeMillis());
    }

    /**
     * Notes a player logging in here while another server still holds them, which is how every
     * switch behind a proxy looks: the proxy only disconnects them from the old server after this
     * login. Runs on the pre-login thread and returns straight away; the row read now is corrected
     * when that server's {@code SAVED} message arrives.
     */
    public void noteArrival(UUID uuid) {
        if (uuid == null || mode != Mode.ACTIVE) {
            return;
        }
        RedisManager redis = plugin.getRedisManager();
        if (redis == null) {
            return;
        }
        if (redis.get(teamChatKey(uuid)) != null) {
            teamChatArrivals.add(uuid);
        } else {
            teamChatArrivals.remove(uuid);
        }
        replyArrivals.remove(uuid);
        String replyTarget = redis.get(replyKey(uuid));
        if (replyTarget != null) {
            try {
                replyArrivals.put(uuid, UUID.fromString(replyTarget));
            } catch (IllegalArgumentException invalid) {
                // Not one of ours.
            }
        }
        if (handoffWaitMillis <= 0L) {
            return;
        }
        if (isHeldElsewhere(redis.get(presenceKey(uuid)), instanceToken)) {
            handoffs.begin(uuid, System.currentTimeMillis(), handoffWaitMillis);
        }
    }

    /**
     * Keeps a short-lived note that a player is in team chat, so the next server they join turns it
     * on as well. It is renewed while they stay here and runs out soon after they really log off.
     */
    public void rememberTeamChat(UUID uuid, boolean enabled) {
        if (uuid == null || mode != Mode.ACTIVE) {
            return;
        }
        runOffMainThread(() -> {
            RedisManager redis = plugin.getRedisManager();
            if (redis == null) {
                return;
            }
            if (enabled) {
                redis.setex(teamChatKey(uuid), "1", PRESENCE_TTL_SECONDS);
            } else {
                redis.del(teamChatKey(uuid));
            }
        });
    }

    /** Lets /r find its conversation again on the next server this player joins. */
    void rememberReplyTarget(UUID uuid, UUID other) {
        if (uuid == null || other == null || mode != Mode.ACTIVE) {
            return;
        }
        runOffMainThread(() -> {
            RedisManager redis = plugin.getRedisManager();
            if (redis != null) {
                redis.setex(replyKey(uuid), other.toString(), REPLY_TTL_SECONDS);
            }
        });
    }

    /** Reads a player's row again once the server they came from has saved it. */
    private void reloadArrivedPlayer(UUID uuid) {
        PlayerData data = plugin.getPlayerDataManager() == null ? null : plugin.getPlayerDataManager().get(uuid);
        if (data == null || !plugin.isEnabled()) {
            return;
        }
        plugin.getSpigotScheduler().runAsync(() -> {
            if (plugin.getDatabaseManager().reloadPlayerState(data)) {
                plugin.getSpigotScheduler().runGlobal(() -> {
                    com.bx.ultimateDonutSmp2.utils.PlayerSettingDefaults.applyDisabledOptions(plugin, data);
                    forgetArenaStats(uuid);
                });
            }
        });
    }

    /**
     * Duel, FFA and ranked stats are cached here and saved as totals. The player may have finished
     * matches on another server since they were last here, and saving over those would lose them (#360).
     */
    public void forgetArenaStats(UUID uuid) {
        if (plugin.getDuelManager() != null) {
            plugin.getDuelManager().forgetStats(uuid);
        }
        if (plugin.getFfaManager() != null) {
            plugin.getFfaManager().forgetStats(uuid);
        }
        if (plugin.getPvpManager() != null) {
            plugin.getPvpManager().forgetStats(uuid);
        }
    }

    /** Players on the other servers. Empty while cross-server mode is off. */
    public NetworkRoster roster() {
        return roster;
    }

    /** /tpa and /tpahere requests to and from other servers. */
    public NetworkChat chat() {
        return chat;
    }

    public NetworkKeyAll keyAll() {
        return keyAll;
    }

    public RemoteTeleportRequests teleportRequests() {
        return teleportRequests;
    }

    /** Whether a player is online on any server of the network, vanished staff not included. */
    public boolean isOnlineAnywhere(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        if (Bukkit.getPlayer(uuid) != null) {
            return true;
        }
        NetworkRoster.RemotePlayer remote = mode == Mode.ACTIVE ? roster.byUuid(uuid) : null;
        return remote != null && !remote.vanished();
    }

    /** Finds a player on another server by the name this viewer may use for them, or null. */
    public NetworkRoster.RemotePlayer findRemotePlayer(org.bukkit.command.CommandSender viewer, String name) {
        if (mode != Mode.ACTIVE) {
            return null;
        }
        boolean seesEveryone = plugin.getHideManager() != null && plugin.getHideManager().canSeeRealIdentity(viewer);
        return roster.byName(name, seesEveryone);
    }

    /** Players on the other servers that a menu may offer to somebody. */
    public List<NetworkRoster.RemotePlayer> listRemotePlayers(org.bukkit.command.CommandSender viewer) {
        if (mode != Mode.ACTIVE) {
            return List.of();
        }
        return roster.listed(plugin.getHideManager() != null && plugin.getHideManager().canSeeRealIdentity(viewer));
    }

    /** Names of players on the other servers, for tab completion. */
    public java.util.Collection<String> remoteNames(org.bukkit.command.CommandSender viewer) {
        if (mode != Mode.ACTIVE) {
            return List.of();
        }
        return roster.names(plugin.getHideManager() != null && plugin.getHideManager().canSeeRealIdentity(viewer));
    }

    /** Announces this server's players on the next tick, once for however many changes happen until then. */
    public void queueRoster() {
        if (mode != Mode.ACTIVE || !plugin.isEnabled() || !rosterQueued.compareAndSet(false, true)) {
            return;
        }
        plugin.getSpigotScheduler().runGlobalLater(() -> {
            rosterQueued.set(false);
            publishRoster();
        }, 1L);
    }

    private void publishRoster() {
        if (mode != Mode.ACTIVE) {
            return;
        }
        List<NetworkRoster.RemotePlayer> players = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            players.add(new NetworkRoster.RemotePlayer(
                    uuid,
                    player.getName(),
                    plugin.getHideManager() == null ? player.getName() : plugin.getHideManager().plainPublicName(player),
                    plugin.getStaffModeManager() != null && plugin.getStaffModeManager().isVanished(uuid),
                    serverId(),
                    com.bx.ultimateDonutSmp2.utils.PunishmentExemptPolicy.isExempt(player),
                    plugin.getFreezeManager() != null && plugin.getFreezeManager().isExempt(player)
            ));
        }
        publish(formatMessage(TYPE_ROSTER, instanceToken, NetworkRoster.format(serverId(), players)));
    }

    /** Hands something to a player on another server. Their server decides how to show it. */
    public void sendNotice(UUID player, String kind, String... fields) {
        if (player != null) {
            publish(formatMessage(TYPE_NOTICE, instanceToken, formatNotice(player, kind, fields)));
        }
    }

    static String formatNotice(UUID player, String kind, String... fields) {
        List<String> parts = new ArrayList<>();
        parts.add(player.toString());
        parts.add(kind);
        for (String field : fields) {
            parts.add(NetworkRoster.encode(field));
        }
        return String.join(",", parts);
    }

    static Notice parseNotice(String value) {
        String[] parts = value == null ? new String[0] : value.split(",", -1);
        if (parts.length < 2) {
            return null;
        }
        try {
            List<String> fields = new ArrayList<>();
            for (int i = 2; i < parts.length; i++) {
                fields.add(NetworkRoster.decode(parts[i]));
            }
            return new Notice(UUID.fromString(parts[0]), parts[1], List.copyOf(fields));
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private void deliverNotice(Notice notice) {
        Player player = Bukkit.getPlayer(notice.player());
        if (player == null) {
            return;
        }
        plugin.getSpigotScheduler().runEntity(player, () -> {
            try {
                switch (notice.kind()) {
                    case NOTICE_TEAM_INVITE -> receiveTeamInvite(player, notice.fields());
                    case NOTICE_TEAM_INVITE_ANSWER -> receiveTeamInviteAnswer(player, notice.fields());
                    case NOTICE_TEAM_KICKED -> player.sendMessage(ColorUtils.toComponent(
                            plugin.getConfigManager().getMessage("TEAM.REMOVED-NOTICE")));
                    case NOTICE_TPA_REQUEST -> teleportRequests.receive(player, notice.fields(),
                            new com.bx.ultimateDonutSmp2.commands.TPACommand(plugin)::showRemoteRequest);
                    case NOTICE_TPA_ANSWER -> teleportRequests.receiveAnswer(player, notice.fields());
                    case NOTICE_TPA_CANCEL -> teleportRequests.receiveCancel(player, notice.fields());
                    case NOTICE_MESSAGE -> plugin.getPrivateMessageManager().receiveRemote(player, notice.fields());
                    case NOTICE_MESSAGE_RESULT ->
                            plugin.getPrivateMessageManager().receiveRemoteResult(player, notice.fields());
                    case NOTICE_MONEY_PAID -> com.bx.ultimateDonutSmp2.utils.PaymentUtils.tellMoneyReceived(
                            plugin, player, senderOf(notice), notice.fields().get(0),
                            Double.parseDouble(notice.fields().get(1)));
                    case NOTICE_SHARDS_PAID -> com.bx.ultimateDonutSmp2.utils.PaymentUtils.tellShardsReceived(
                            plugin, player, senderOf(notice), notice.fields().get(0),
                            Long.parseLong(notice.fields().get(1)));
                    case NOTICE_ORDER_DELIVERY -> plugin.getOrdersManager().showDelivery(player,
                            UUID.fromString(notice.fields().get(0)), notice.fields().get(1), notice.fields().get(2),
                            Integer.parseInt(notice.fields().get(3)), Integer.parseInt(notice.fields().get(4)),
                            Integer.parseInt(notice.fields().get(5)));
                    default -> {
                        // From a newer server on the network.
                    }
                }
            } catch (IndexOutOfBoundsException | IllegalArgumentException malformed) {
                plugin.getLogger().warning("Ignored an unreadable " + notice.kind() + " notice from another server.");
            }
        });
    }

    /** Who paid, or null when the message comes from a server with an older version. */
    private static UUID senderOf(Notice notice) {
        return notice.fields().size() > 2 ? UUID.fromString(notice.fields().get(2)) : null;
    }

    /** Tells the server holding this player that their balance changed in the database. */
    public void announceBalanceChange(UUID uuid) {
        announcePlayer(TYPE_BALANCE, uuid);
    }

    /** Tells every server to reload the balances of everyone it holds, after a network-wide wipe. */
    public void announceAllBalancesChanged() {
        publish(formatMessage(TYPE_REFRESH_ALL, instanceToken, EVERYONE.toString()));
    }

    /** Listings were created, bought or cancelled here; the others reload their auction cache. */
    public void announceAuctionsChanged() {
        publish(formatMessage(TYPE_AUCTIONS, instanceToken, "-"));
    }

    /** A listing sold here; the seller's server collects their payout and tells them. */
    public void announceAuctionSold(long listingId, UUID buyerUuid, String buyerName) {
        if (buyerUuid == null) {
            return;
        }
        publish(formatMessage(TYPE_AUCTION_SOLD, instanceToken, formatAuctionSale(listingId, buyerUuid, buyerName)));
    }

    /**
     * Shows a chat line to a team's members on the other servers.
     *
     * @param except a member who already saw it here, or null
     */
    public void announceTeamLine(String teamName, UUID except, net.md_5.bungee.api.chat.BaseComponent... line) {
        if (teamName == null || teamName.isBlank() || line == null) {
            return;
        }
        publish(formatMessage(TYPE_TEAM_LINE, instanceToken, NetworkRoster.encode(teamName) + ","
                + (except == null ? EVERYONE : except) + ","
                + NetworkRoster.encode(net.md_5.bungee.chat.ComponentSerializer.toString(line))));
    }

    /** Invites a player on another server. Their server checks their settings and answers. */
    public void sendTeamInvite(Player inviter, NetworkRoster.RemotePlayer target, String teamName) {
        sendNotice(target.uuid(), NOTICE_TEAM_INVITE, teamName, inviter.getUniqueId().toString());
    }

    private void receiveTeamInvite(Player target, List<String> fields) {
        TeamManager.InviteAnswer answer = plugin.getTeamManager().receiveInvite(target, fields.get(0));
        if (answer == TeamManager.InviteAnswer.SENT) {
            new com.bx.ultimateDonutSmp2.commands.TeamCommand(plugin).showInvite(
                    target, plugin.getTeamManager().getTeam(fields.get(0)).getName());
        }
        sendNotice(UUID.fromString(fields.get(1)), NOTICE_TEAM_INVITE_ANSWER, answer.name(),
                plugin.getHideManager().publicName(target));
    }

    private void receiveTeamInviteAnswer(Player inviter, List<String> fields) {
        String message = switch (TeamManager.InviteAnswer.valueOf(fields.get(0))) {
            case SENT -> "TEAM.INVITE-DELIVERED";
            case ALREADY_IN_TEAM -> "TEAM.TARGET-HAS-TEAM";
            case TURNED_OFF -> "TEAM.TARGET-REFUSES-INVITES";
        };
        Viewer.run(inviter, () -> inviter.sendMessage(ColorUtils.toComponent(
                plugin.getConfigManager().getMessage(message, "{player}", fields.get(1)))));
    }

    private void showTeamLine(String argument) {
        String[] parts = argument.split(",", 3);
        if (parts.length != 3 || plugin.getTeamManager() == null) {
            return;
        }
        try {
            plugin.getTeamManager().showToMembers(
                    NetworkRoster.decode(parts[0]),
                    UUID.fromString(parts[1]),
                    net.md_5.bungee.chat.ComponentSerializer.parse(NetworkRoster.decode(parts[2])));
        } catch (RuntimeException malformed) {
            plugin.getLogger().warning("Ignored an unreadable team chat line from another server.");
        }
    }

    /** A team was saved or disbanded here; the others reload it by name. */
    public void announceTeamChanged(String teamName) {
        if (teamName == null || teamName.isBlank()) {
            return;
        }
        publish(formatMessage(TYPE_TEAM, instanceToken, teamName));
    }

    public void announceBountyChanged(UUID targetUuid) {
        announcePlayer(TYPE_BOUNTY, targetUuid);
    }

    public void announceFollowsChanged(UUID playerUuid) {
        announcePlayer(TYPE_FOLLOWS, playerUuid);
    }

    public void announceIgnoresChanged(UUID ownerUuid) {
        announcePlayer(TYPE_IGNORES, ownerUuid);
    }

    public void announceCrateKeysChanged(UUID playerUuid) {
        announcePlayer(TYPE_CRATE_KEYS, playerUuid);
    }

    /**
     * A punishment was issued here for a player who is not on this server. Whichever server holds
     * them reads the record and kicks them or tells them, as the issuing server would have.
     */
    public void announcePunishment(long recordId, boolean closingAdvice) {
        if (recordId <= 0L) {
            return;
        }
        publish(formatMessage(TYPE_PUNISHMENT, instanceToken, formatPunishmentNotice(recordId, closingAdvice)));
    }

    /** A voice mute was added or removed here; the others refresh their voice chat cache for the player. */
    public void announceVoiceMuteChanged(UUID playerUuid) {
        announcePlayer(TYPE_VOICE_MUTE, playerUuid);
    }

    /** A player was frozen or released here; the others apply the same to them. */
    public void announceFreezeChanged(UUID playerUuid) {
        announcePlayer(TYPE_FREEZE, playerUuid);
    }

    /** A player's alias was set, changed or removed here; the others read it again. */
    public void announceHideChanged(UUID playerUuid) {
        announcePlayer(TYPE_HIDE, playerUuid);
        queueRoster();
    }

    /**
     * A player's stored data was wiped or restored from a backup here. The server holding them
     * drops its cached copy without saving it and reads everything back from the database.
     */
    public void announcePlayerDataReset(UUID playerUuid) {
        announcePlayer(TYPE_PLAYER_DATA_RESET, playerUuid);
    }

    /** A stats wipe ran here; the others reset the same data in their own caches. */
    public void announceStatsWiped(Set<StatsWipeManager.WipeTarget> targets) {
        String argument = formatWipeTargets(targets);
        if (!argument.isEmpty()) {
            publish(formatMessage(TYPE_STATS_WIPED, instanceToken, argument));
        }
    }

    static String formatWipeTargets(Set<StatsWipeManager.WipeTarget> targets) {
        if (targets == null || targets.isEmpty()) {
            return "";
        }
        List<String> names = new ArrayList<>();
        for (StatsWipeManager.WipeTarget target : StatsWipeManager.WipeTarget.values()) {
            if (targets.contains(target)) {
                names.add(target.name());
            }
        }
        return String.join(",", names);
    }

    /** Names this server does not know, from a newer server on the network, are skipped. */
    static java.util.EnumSet<StatsWipeManager.WipeTarget> parseWipeTargets(String value) {
        java.util.EnumSet<StatsWipeManager.WipeTarget> targets = java.util.EnumSet.noneOf(StatsWipeManager.WipeTarget.class);
        if (value == null || value.isBlank()) {
            return targets;
        }
        for (String name : value.split(",")) {
            try {
                targets.add(StatsWipeManager.WipeTarget.valueOf(name.trim()));
            } catch (IllegalArgumentException unknown) {
                // Skipped on purpose.
            }
        }
        return targets;
    }

    /** A warp was set or deleted here; the others reload theirs. */
    public void announceWarpsChanged() {
        publish(formatMessage(TYPE_WARPS, instanceToken, "-"));
    }

    /**
     * The server a home, warp or team home has to be reached on, when that is not this one. Null
     * when the destination is here, has no server recorded, or cross-server mode is off.
     */
    public String remoteServerFor(Location destination) {
        if (mode != Mode.ACTIVE) {
            return null;
        }
        String target = LazyLocation.serverIdOf(destination);
        return target == null || target.equalsIgnoreCase(serverId()) ? null : target;
    }

    /** What to call the server from {@link #remoteServerFor} in a menu, or null for a place on this one. */
    public String remoteServerName(Location destination) {
        String server = remoteServerFor(destination);
        return server == null ? null : plugin.getNetworkStatusManager().resolveDisplayName(server);
    }

    /**
     * Sends a player to the server a destination lives on and teleports them there once they
     * arrive. The destination is parked in Redis first, so the receiving server can find it when
     * the player joins; the proxy switch happens only after that write.
     */
    public void transferAndTeleport(Player player, Location destination, String targetServer) {
        if (player == null || destination == null || targetServer == null) {
            return;
        }
        String world = destination instanceof LazyLocation lazy ? lazy.getWorldName()
                : destination.getWorld() == null ? null : destination.getWorld().getName();
        if (world == null) {
            return;
        }
        String value = formatPendingTeleport(targetServer, world, destination.getX(), destination.getY(),
                destination.getZ(), destination.getYaw(), destination.getPitch())
                + (destination instanceof com.bx.ultimateDonutSmp2.utils.PlayerLocation follow ? "|" + follow.getPlayer() : "");
        UUID uuid = player.getUniqueId();
        plugin.getSpigotScheduler().runAsync(() -> {
            RedisManager redis = plugin.getRedisManager();
            boolean stored = redis != null && redis.setex(pendingTeleportKey(uuid), value, PENDING_TELEPORT_TTL_SECONDS);
            plugin.getSpigotScheduler().runEntity(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                if (!stored) {
                    player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                            "TELEPORT.FAILED", "&cTeleport failed. Please try again.")));
                    return;
                }
                connect(player, targetServer);
            });
        });
    }

    /**
     * Finishes a transfer that started on another server. Waits a few ticks so the join's own
     * spawn handling has run, then moves the player and clears the record.
     */
    public void applyPendingTeleport(Player player) {
        if (player == null || mode != Mode.ACTIVE) {
            return;
        }
        UUID uuid = player.getUniqueId();
        String key = pendingTeleportKey(uuid);
        plugin.getSpigotScheduler().runAsync(() -> {
            RedisManager redis = plugin.getRedisManager();
            String value = redis == null ? null : redis.get(key);
            if (value == null || !redis.compareAndDelete(key, value)) {
                return;
            }
            PendingTeleport pending = parsePendingTeleport(value);
            if (pending == null || !pending.serverId().equalsIgnoreCase(serverId())) {
                return;
            }
            plugin.getSpigotScheduler().runEntityLater(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                Player follow = pending.follow() == null ? null : Bukkit.getPlayer(pending.follow());
                World world = follow != null ? follow.getWorld() : Bukkit.getWorld(pending.world());
                if (world == null) {
                    plugin.getLogger().warning("Could not finish the cross-server teleport of " + player.getName()
                            + ": world '" + pending.world() + "' is not loaded on this server.");
                    return;
                }
                Location target = follow != null
                        ? follow.getLocation()
                        : new Location(world, pending.x(), pending.y(), pending.z(), pending.yaw(), pending.pitch());
                plugin.getSpigotScheduler().teleport(player, target).whenComplete((success, throwable) ->
                        plugin.getSpigotScheduler().runEntity(player, () -> {
                            if (player.isOnline() && throwable == null && Boolean.TRUE.equals(success)) {
                                player.sendMessage(ColorUtils.toComponent(
                                        plugin.getConfigManager().getMessage("TELEPORT.SUCCESS")));
                            }
                        }));
            }, PENDING_TELEPORT_DELAY_TICKS);
        });
    }

    private void connect(Player player, String targetServer) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeUTF("Connect");
            out.writeUTF(targetServer);
            player.sendPluginMessage(plugin, "BungeeCord", bytes.toByteArray());
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Failed to send " + player.getName() + " to " + targetServer, exception);
        }
    }

    private String pendingTeleportKey(UUID uuid) {
        return keyPrefix + "teleport:" + uuid;
    }

    /** {@code follow} is the player to land next to, or null when the coordinates are the destination. */
    record PendingTeleport(String serverId, String world, double x, double y, double z, float yaw, float pitch,
                           UUID follow) {
    }

    static String formatPendingTeleport(String serverId, String world, double x, double y, double z, float yaw, float pitch) {
        return serverId + "|" + world + "|" + x + "|" + y + "|" + z + "|" + yaw + "|" + pitch;
    }

    static PendingTeleport parsePendingTeleport(String value) {
        if (value == null) {
            return null;
        }
        String[] parts = value.split("\\|", -1);
        if (parts.length != 7 && parts.length != 8 || parts[0].isBlank() || parts[1].isBlank()) {
            return null;
        }
        try {
            return new PendingTeleport(parts[0], parts[1],
                    Double.parseDouble(parts[2]), Double.parseDouble(parts[3]), Double.parseDouble(parts[4]),
                    Float.parseFloat(parts[5]), Float.parseFloat(parts[6]),
                    parts.length == 8 ? UUID.fromString(parts[7]) : null);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    static String formatPunishmentNotice(long recordId, boolean closingAdvice) {
        return recordId + ":" + (closingAdvice ? "1" : "0");
    }

    static PunishmentNotice parsePunishmentNotice(String value) {
        if (value == null) {
            return null;
        }
        String[] parts = value.split(":", -1);
        if (parts.length != 2 || !(parts[1].equals("0") || parts[1].equals("1"))) {
            return null;
        }
        try {
            long recordId = Long.parseLong(parts[0]);
            return recordId > 0L ? new PunishmentNotice(recordId, parts[1].equals("1")) : null;
        } catch (NumberFormatException invalid) {
            return null;
        }
    }

    private void announcePlayer(String type, UUID uuid) {
        if (uuid != null) {
            publish(formatMessage(type, instanceToken, uuid.toString()));
        }
    }

    /** Sends something to all the other servers, which get it in {@link #handleMessage}. */
    void tellServers(String type, String argument) {
        publish(formatMessage(type, instanceToken, argument));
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
        switch (message.type()) {
            case TYPE_BALANCE -> {
                UUID uuid = message.uuidArgument();
                if (uuid != null && heldPlayers.contains(uuid)) {
                    refreshBalances(uuid);
                }
            }
            case TYPE_REFRESH_ALL -> refreshBalances(null);
            case TYPE_SAVED -> {
                UUID uuid = message.uuidArgument();
                if (uuid != null && handoffs.markSaved(uuid, System.currentTimeMillis())) {
                    onMainThread(() -> {
                        if (plugin.getPlayerDataManager().get(uuid) != null && handoffs.takeSaved(uuid)) {
                            reloadArrivedPlayer(uuid);
                        }
                    });
                }
            }
            case TYPE_AUCTIONS -> onMainThread(() -> {
                if (plugin.getAuctionHouseManager() != null) {
                    plugin.getAuctionHouseManager().refreshCache();
                }
            });
            case TYPE_AUCTION_SOLD -> {
                AuctionSale sale = parseAuctionSale(message.argument());
                if (sale != null) {
                    onMainThread(() -> {
                        if (plugin.getAuctionHouseManager() != null) {
                            plugin.getAuctionHouseManager().handleRemoteSale(
                                    sale.listingId(), sale.buyerUuid(), sale.buyerName());
                        }
                    });
                }
            }
            case TYPE_TEAM -> onMainThread(() -> {
                if (plugin.getTeamManager() != null) {
                    plugin.getTeamManager().reloadTeam(message.argument());
                }
            });
            case TYPE_BOUNTY -> withPlayer(message, uuid -> {
                if (plugin.getBountyManager() != null) {
                    plugin.getBountyManager().reloadBounty(uuid);
                }
            });
            case TYPE_FOLLOWS -> withPlayer(message, uuid -> {
                if (plugin.getFriendsManager() != null) {
                    plugin.getFriendsManager().reloadPlayer(uuid);
                }
            });
            case TYPE_IGNORES -> withPlayer(message, uuid -> {
                if (plugin.getIgnoreManager() != null) {
                    plugin.getIgnoreManager().reloadPlayer(uuid);
                }
            });
            case TYPE_WARPS -> onMainThread(() -> {
                if (plugin.getWarpManager() != null) {
                    plugin.getWarpManager().loadAll();
                }
            });
            case TYPE_PUNISHMENT -> {
                PunishmentNotice notice = parsePunishmentNotice(message.argument());
                if (notice != null) {
                    deliverPunishment(notice);
                }
            }
            case TYPE_VOICE_MUTE -> withPlayer(message, uuid -> {
                Player player = Bukkit.getPlayer(uuid);
                VoiceChatConsentManager voiceChat = plugin.getVoiceChatConsentManager();
                if (player != null && voiceChat != null) {
                    String name = player.getName();
                    plugin.getSpigotScheduler().runAsync(() -> voiceChat.refreshVoiceMute(uuid, name));
                }
            });
            case TYPE_ROSTER -> roster.update(message.senderToken(), message.argument(), System.currentTimeMillis());
            case TYPE_ROSTER_REQUEST -> queueRoster();
            case TYPE_ROSTER_GONE -> roster.forget(message.senderToken());
            case TYPE_NOTICE -> {
                Notice notice = parseNotice(message.argument());
                if (notice != null) {
                    onMainThread(() -> deliverNotice(notice));
                }
            }
            case TYPE_TEAM_LINE -> onMainThread(() -> showTeamLine(message.argument()));
            case TYPE_CHAT -> onMainThread(() -> chat.receive(message.argument()));
            case TYPE_KEY_ALL -> onMainThread(() -> keyAll.receive(message.argument()));
            case TYPE_KEY_ALL_ANSWER -> keyAll.receiveAnswer(message.argument());
            case TYPE_FREEZE -> withPlayer(message, uuid -> {
                if (plugin.getFreezeManager() != null) {
                    plugin.getFreezeManager().syncFromDatabase(uuid);
                }
            });
            case TYPE_HIDE -> withPlayer(message, uuid -> {
                if (plugin.getHideManager() != null) {
                    plugin.getHideManager().reloadPlayer(uuid);
                }
            });
            case TYPE_PLAYER_DATA_RESET -> withPlayer(message, uuid -> {
                if (plugin.getPlayerUnwipeManager() != null) {
                    plugin.getPlayerUnwipeManager().reloadAfterRemoteChange(uuid);
                }
            });
            case TYPE_STATS_WIPED -> {
                java.util.EnumSet<StatsWipeManager.WipeTarget> targets = parseWipeTargets(message.argument());
                if (!targets.isEmpty()) {
                    onMainThread(() -> {
                        if (plugin.getStatsWipeManager() != null) {
                            plugin.getStatsWipeManager().applyRemoteWipe(targets);
                        }
                    });
                }
            }
            case TYPE_CRATE_KEYS -> withPlayer(message, uuid -> {
                if (plugin.getCrateManager() != null) {
                    plugin.getCrateManager().unloadKeyBalanceCache(uuid);
                }
            });
            default -> {
                // A newer server on the network may send types this one does not know yet.
            }
        }
    }

    /** Reads the record, then gives it to its target if they are on this server and it still applies. */
    private void deliverPunishment(PunishmentNotice notice) {
        if (!plugin.isEnabled()) {
            return;
        }
        plugin.getSpigotScheduler().runAsync(() -> {
            PunishmentRecord record = plugin.getDatabaseManager().loadPunishmentRecord(notice.recordId());
            PunishmentManager punishments = plugin.getPunishmentManager();
            if (record == null || record.getTargetUuid() == null || punishments == null || !punishments.isActive(record)) {
                return;
            }
            onMainThread(() -> {
                Player target = Bukkit.getPlayer(record.getTargetUuid());
                if (target == null) {
                    return;
                }
                plugin.getSpigotScheduler().runEntity(target, () -> {
                    if (target.isOnline()) {
                        new PunishmentMessages(plugin, notice.closingAdvice())
                                .applyRuntimeEffect(record.getType(), target, record);
                    }
                });
            });
        });
    }

    private void withPlayer(SyncMessage message, java.util.function.Consumer<UUID> action) {
        UUID uuid = message.uuidArgument();
        if (uuid != null) {
            onMainThread(() -> action.accept(uuid));
        }
    }

    /** The caches these messages touch belong to the main thread. */
    private void onMainThread(Runnable runnable) {
        if (plugin.isEnabled()) {
            plugin.getSpigotScheduler().runGlobal(runnable);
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
                if (plugin.getTeamManager() != null && plugin.getTeamManager().isTeamChatEnabled(uuid)) {
                    redis.expire(teamChatKey(uuid), PRESENCE_TTL_SECONDS);
                }
            }
            handoffs.prune(System.currentTimeMillis());
            roster.prune(System.currentTimeMillis());
            queueRoster();
        }, PRESENCE_REFRESH_TICKS, PRESENCE_REFRESH_TICKS);
    }

    private void stopPresenceTask() {
        BukkitTask task = presenceTask;
        presenceTask = null;
        cancel(task);
    }

    /** Whether the only thing keeping cross-server mode off is a Redis that does not answer yet. */
    static boolean waitsForRedis(boolean enabled, boolean mySqlConnected, boolean redisEnabled) {
        return enabled && mySqlConnected && redisEnabled;
    }

    /** Tries Redis again every few seconds after a refused start, and reloads once it answers. */
    private void startRedisRetryTask() {
        if (!plugin.isEnabled()) {
            return;
        }
        redisRetryTask = plugin.getSpigotScheduler().runAsyncTimer(() -> {
            RedisManager redis = plugin.getRedisManager();
            if (redis == null || !redis.ping()) {
                return;
            }
            onMainThread(() -> {
                if (mode == Mode.REFUSED && redisRetryTask != null) {
                    reload();
                }
            });
        }, REDIS_RETRY_TICKS, REDIS_RETRY_TICKS);
    }

    private void stopRedisRetryTask() {
        BukkitTask task = redisRetryTask;
        redisRetryTask = null;
        cancel(task);
    }

    private void cancel(BukkitTask task) {
        if (task != null) {
            try {
                task.cancel();
            } catch (RuntimeException exception) {
                plugin.getLogger().log(Level.FINE, "Failed to cancel a cross-server task", exception);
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

    private String teamChatKey(UUID uuid) {
        return keyPrefix + "teamchat:" + uuid;
    }

    private String replyKey(UUID uuid) {
        return keyPrefix + "reply:" + uuid;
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
        return formatMessage(type, senderToken, String.valueOf(playerUuid));
    }

    static String formatMessage(String type, String senderToken, String argument) {
        return MESSAGE_VERSION + "|" + type + "|" + senderToken + "|" + argument;
    }

    static SyncMessage parseMessage(String payload) {
        if (payload == null || payload.isBlank()) {
            return null;
        }
        // The argument is last and may hold anything, a buyer's display name included.
        String[] parts = payload.split("\\|", 4);
        if (parts.length != 4 || !MESSAGE_VERSION.equals(parts[0]) || parts[1].isBlank()
                || parts[2].isBlank() || parts[3].isBlank()) {
            return null;
        }
        return new SyncMessage(parts[1], parts[2], parts[3]);
    }

    static String formatAuctionSale(long listingId, UUID buyerUuid, String buyerName) {
        return listingId + ":" + buyerUuid + ":" + (buyerName == null ? "" : buyerName);
    }

    static AuctionSale parseAuctionSale(String argument) {
        if (argument == null) {
            return null;
        }
        String[] parts = argument.split(":", 3);
        if (parts.length != 3) {
            return null;
        }
        try {
            return new AuctionSale(Long.parseLong(parts[0]), UUID.fromString(parts[1]), parts[2]);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private static String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
