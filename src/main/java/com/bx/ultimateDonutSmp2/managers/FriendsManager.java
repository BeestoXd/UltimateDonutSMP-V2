package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.FollowEntry;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class FriendsManager {

    private final UltimateDonutSmp2 plugin;

    // followerUuid -> (followedUuid -> FollowEntry)
    private final Map<UUID, Map<UUID, FollowEntry>> followingMap = new ConcurrentHashMap<>();
    // followedUuid -> (followerUuid -> FollowEntry)
    private final Map<UUID, Map<UUID, FollowEntry>> followersMap = new ConcurrentHashMap<>();

    public FriendsManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public void applyPreloaded(UUID playerUuid, List<FollowEntry> following, List<FollowEntry> followers) {
        if (playerUuid == null) {
            return;
        }

        Map<UUID, FollowEntry> followingEntries = new ConcurrentHashMap<>();
        if (following != null) {
            for (FollowEntry entry : following) {
                if (entry != null && entry.followedUuid() != null) {
                    followingEntries.put(entry.followedUuid(), entry);
                }
            }
        }
        followingMap.put(playerUuid, followingEntries);

        Map<UUID, FollowEntry> followerEntries = new ConcurrentHashMap<>();
        if (followers != null) {
            for (FollowEntry entry : followers) {
                if (entry != null && entry.followerUuid() != null) {
                    followerEntries.put(entry.followerUuid(), entry);
                }
            }
        }
        followersMap.put(playerUuid, followerEntries);
    }

    public void loadPlayer(UUID playerUuid) {
        if (playerUuid == null) return;

        // Load who this player is following
        Map<UUID, FollowEntry> following = new ConcurrentHashMap<>();
        for (FollowEntry entry : plugin.getDatabaseManager().loadFollowsByFollower(playerUuid)) {
            following.put(entry.followedUuid(), entry);
        }
        followingMap.put(playerUuid, following);

        // Load who is following this player
        Map<UUID, FollowEntry> followers = new ConcurrentHashMap<>();
        for (FollowEntry entry : plugin.getDatabaseManager().loadFollowsByFollowed(playerUuid)) {
            followers.put(entry.followerUuid(), entry);
        }
        followersMap.put(playerUuid, followers);
    }

    public void unloadPlayer(UUID playerUuid) {
        if (playerUuid == null) return;
        followingMap.remove(playerUuid);
        followersMap.remove(playerUuid);
    }

    public void clear() {
        followingMap.clear();
        followersMap.clear();
    }

    public boolean followPlayer(Player follower, UUID followedUuid, String followedName) {
        if (follower == null || followedUuid == null) return false;
        UUID followerUuid = follower.getUniqueId();
        if (followerUuid.equals(followedUuid)) return false;

        long now = System.currentTimeMillis();
        boolean saved = plugin.getDatabaseManager().addFollow(followerUuid, followedUuid, followedName, now);
        if (!saved) return false;

        FollowEntry entry = new FollowEntry(
                followerUuid,
                followedUuid,
                followedName,
                true,  // transactionsEnabled
                true,  // messagesEnabled
                true,  // paymentsEnabled
                true,  // activityEnabled
                false, // tpaAutoAcceptEnabled
                true,  // teleportRequestsEnabled
                true,  // paymentAlertsEnabled
                now
        );

        getFollowingMap(followerUuid).put(followedUuid, entry);
        getFollowersMap(followedUuid).put(followerUuid, entry);
        notifyFollowed(follower, followedUuid);
        announce(followerUuid, followedUuid);
        return true;
    }

    private void notifyFollowed(Player follower, UUID followedUuid) {
        Player onlineTarget = Bukkit.getPlayer(followedUuid);
        if (onlineTarget == null || !onlineTarget.isOnline()) {
            return;
        }
        PlayerData targetData = plugin.getPlayerDataManager() == null
                ? null
                : plugin.getPlayerDataManager().get(onlineTarget);
        if (targetData != null && !targetData.isFollowAlertsEnabled()) {
            return;
        }
        String senderName = plugin.getHideManager() != null
                ? plugin.getHideManager().publicName(follower)
                : follower.getName();
        Viewer.run(onlineTarget, () -> onlineTarget.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                "FRIENDS.FOLLOW_ALERT_RECEIVED",
                "&e&lFollow &7» &b{player} &7is now following you.",
                "{player}", senderName,
                "{follower}", senderName
        ), onlineTarget)));
    }

    public boolean unfollowPlayer(Player follower, UUID followedUuid) {
        if (follower == null || followedUuid == null) return false;
        UUID followerUuid = follower.getUniqueId();

        boolean removed = plugin.getDatabaseManager().removeFollow(followerUuid, followedUuid);
        if (!removed) return false;

        getFollowingMap(followerUuid).remove(followedUuid);
        getFollowersMap(followedUuid).remove(followerUuid);
        announce(followerUuid, followedUuid);
        return true;
    }

    /**
     * Takes another server's change to who this player follows or is followed by. Players online
     * here are reloaded straight away; anyone else is dropped and read again when next needed.
     */
    public void reloadPlayer(UUID playerUuid) {
        if (playerUuid == null) return;
        if (Bukkit.getPlayer(playerUuid) != null) {
            loadPlayer(playerUuid);
        } else {
            unloadPlayer(playerUuid);
        }
    }

    private void announce(UUID followerUuid, UUID followedUuid) {
        if (plugin.getCrossServerManager() != null) {
            plugin.getCrossServerManager().announceFollowsChanged(followerUuid);
            plugin.getCrossServerManager().announceFollowsChanged(followedUuid);
        }
    }

    public boolean updateFollowSettings(UUID followerUuid, UUID followedUuid, boolean transactions, boolean messages, boolean payments, boolean activity, boolean tpaAutoAccept, boolean teleportRequests, boolean paymentAlerts) {
        if (followerUuid == null || followedUuid == null) return false;

        boolean updated = plugin.getDatabaseManager().updateFollowSettings(
                followerUuid, followedUuid, transactions, messages, payments, activity, tpaAutoAccept, teleportRequests, paymentAlerts
        );
        if (!updated) return false;

        FollowEntry oldEntry = getFollowingMap(followerUuid).get(followedUuid);
        FollowEntry entry = new FollowEntry(
                followerUuid,
                followedUuid,
                oldEntry != null ? oldEntry.followedNameSnapshot() : "",
                transactions,
                messages,
                payments,
                activity,
                tpaAutoAccept,
                teleportRequests,
                paymentAlerts,
                oldEntry != null ? oldEntry.createdAt() : System.currentTimeMillis()
        );

        getFollowingMap(followerUuid).put(followedUuid, entry);
        getFollowersMap(followedUuid).put(followerUuid, entry);
        announce(followerUuid, followedUuid);
        return true;
    }

    public boolean isFollowing(UUID followerUuid, UUID followedUuid) {
        if (followerUuid == null || followedUuid == null) return false;
        return getFollowingMap(followerUuid).containsKey(followedUuid);
    }

    public boolean isFollower(UUID followedUuid, UUID followerUuid) {
        if (followedUuid == null || followerUuid == null) return false;
        return getFollowersMap(followedUuid).containsKey(followerUuid);
    }

    public boolean isFriend(UUID uuid1, UUID uuid2) {
        return isFollowing(uuid1, uuid2) && isFollowing(uuid2, uuid1);
    }

    public FollowEntry getFollowEntry(UUID followerUuid, UUID followedUuid) {
        if (followerUuid == null || followedUuid == null) return null;
        return getFollowingMap(followerUuid).get(followedUuid);
    }

    public Collection<FollowEntry> getFollowing(UUID followerUuid) {
        if (followerUuid == null) return Collections.emptyList();
        return getFollowingMap(followerUuid).values();
    }

    public Collection<FollowEntry> getFollowers(UUID followedUuid) {
        if (followedUuid == null) return Collections.emptyList();
        return getFollowersMap(followedUuid).values();
    }

    /** How many players follow somebody. Asks the database when they aren't loaded here. */
    public int countFollowers(UUID followedUuid) {
        Map<UUID, FollowEntry> loaded = followedUuid == null ? null : followersMap.get(followedUuid);
        return loaded != null ? loaded.size() : plugin.getDatabaseManager().countFollowers(followedUuid);
    }

    // Interceptions
    public boolean isMessageBlocked(UUID senderUuid, UUID recipientUuid) {
        FollowEntry entry = getFollowEntry(recipientUuid, senderUuid); // recipient follows sender?
        return entry != null && !entry.messagesEnabled();
    }

    public boolean isPaymentBlocked(UUID senderUuid, UUID recipientUuid) {
        FollowEntry entry = getFollowEntry(recipientUuid, senderUuid); // recipient follows sender?
        return entry != null && !entry.paymentsEnabled();
    }

    /** Whether somebody doesn't want to hear about the money that a player they follow sends them. */
    public boolean isPaymentAlertBlocked(UUID senderUuid, UUID recipientUuid) {
        FollowEntry entry = getFollowEntry(recipientUuid, senderUuid);
        return entry != null && !entry.paymentAlertsEnabled();
    }

    public boolean isTeleportRequestBlocked(UUID requesterUuid, UUID targetUuid) {
        FollowEntry entry = getFollowEntry(targetUuid, requesterUuid); // target follows requester?
        return entry != null && !entry.teleportRequestsEnabled();
    }

    public boolean isTpaAutoAcceptEnabled(UUID requesterUuid, UUID targetUuid) {
        FollowEntry entry = getFollowEntry(targetUuid, requesterUuid); // target follows requester?
        return entry != null && entry.tpaAutoAcceptEnabled();
    }

    public boolean isTransactionMessageBlocked(UUID actorUuid, UUID recipientUuid) {
        if (plugin.getPlayerDataManager() != null) {
            PlayerData actorData = plugin.getPlayerDataManager().get(actorUuid);
            if (actorData != null && actorData.isPrivateTransactionsEnabled()) {
                return true;
            }
        }
        FollowEntry entry = getFollowEntry(recipientUuid, actorUuid); // recipient follows actor?
        return entry != null && !entry.transactionsEnabled();
    }

    // Activity Broadcasting
    public void handleJoin(Player player) {
        UUID playerUuid = player.getUniqueId();
        if (!followingMap.containsKey(playerUuid) || !followersMap.containsKey(playerUuid)) {
            loadPlayer(playerUuid);
        }

        tellFollowers(player, "FRIENDS.JOIN_BROADCAST");

        plugin.getSpigotScheduler().runEntityLater(player, () -> {
            if (!player.isOnline()) return;
            // Looked up now and not on joining: friends come and go in the second between the two (#574).
            List<String> onlineFollowed = onlineFollowedNames(player);
            if (onlineFollowed.isEmpty()) {
                player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("FRIENDS.NO_ONLINE_FOLLOWED"), player));
            } else {
                String names = String.join("&7, &f", onlineFollowed);
                player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("FRIENDS.ONLINE_FOLLOWED", "{players}", names), player));
            }
        }, 20L); // 1 second delay
    }

    public void handleQuit(Player player) {
        tellFollowers(player, "FRIENDS.QUIT_BROADCAST");
        unloadPlayer(player.getUniqueId());
    }

    /** Whether followers get a line of their own when somebody joins or leaves (#573). */
    public boolean announcesJoinsAndLeaves() {
        return plugin.getConfigManager().getConfig().getBoolean("SERVER-NOTIFICATIONS.FRIENDS-JOIN-LEAVE", true);
    }

    private void tellFollowers(Player player, String messageKey) {
        if (!announcesJoinsAndLeaves()) {
            return;
        }
        for (FollowEntry entry : getFollowersMap(player.getUniqueId()).values()) {
            if (!entry.activityEnabled()) {
                continue;
            }
            Player follower = Bukkit.getPlayer(entry.followerUuid());
            if (follower != null && follower.isOnline() && !isVanishedFrom(follower, player)) {
                Viewer.run(follower, () -> follower.sendMessage(ColorUtils.toComponent(
                        plugin.getConfigManager().getMessage(messageKey,
                                "{player}", plugin.getHideManager().publicName(player)),
                        follower)));
            }
        }
    }

    private List<String> onlineFollowedNames(Player viewer) {
        List<String> names = new ArrayList<>();
        for (FollowEntry entry : getFollowingMap(viewer.getUniqueId()).values()) {
            Player followed = Bukkit.getPlayer(entry.followedUuid());
            if (followed != null && followed.isOnline()) {
                if (!isVanishedFrom(viewer, followed)) {
                    names.add(plugin.getHideManager().publicName(followed));
                }
            } else if (plugin.getCrossServerManager() != null
                    && plugin.getCrossServerManager().isOnlineAnywhere(entry.followedUuid())) {
                names.add(plugin.getCrossServerManager().roster().byUuid(entry.followedUuid()).publicName());
            }
        }
        return names;
    }

    private boolean isVanishedFrom(Player viewer, Player target) {
        return plugin.getStaffModeManager() != null && plugin.getStaffModeManager().isVanishedFrom(viewer, target);
    }

    private Map<UUID, FollowEntry> getFollowingMap(UUID followerUuid) {
        return followingMap.computeIfAbsent(followerUuid, id -> {
            Map<UUID, FollowEntry> m = new ConcurrentHashMap<>();
            for (FollowEntry entry : plugin.getDatabaseManager().loadFollowsByFollower(id)) {
                m.put(entry.followedUuid(), entry);
            }
            return m;
        });
    }

    private Map<UUID, FollowEntry> getFollowersMap(UUID followedUuid) {
        return followersMap.computeIfAbsent(followedUuid, id -> {
            Map<UUID, FollowEntry> m = new ConcurrentHashMap<>();
            for (FollowEntry entry : plugin.getDatabaseManager().loadFollowsByFollowed(id)) {
                m.put(entry.followerUuid(), entry);
            }
            return m;
        });
    }
}
