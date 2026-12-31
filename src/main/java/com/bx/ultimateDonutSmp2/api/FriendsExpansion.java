package com.bx.ultimateDonutSmp2.api;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.FriendsManager;
import com.bx.ultimateDonutSmp2.managers.HideManager;
import com.bx.ultimateDonutSmp2.managers.StaffModeManager;
import com.bx.ultimateDonutSmp2.models.FollowEntry;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Friends placeholders (#254). A friend is a mutual follow, the same rule FriendsManager uses.
 *
 * <ul>
 *     <li>{@code %friends_count%} - number of friends</li>
 *     <li>{@code %friends_online_count%} - friends online right now, without staff in vanish the player may not see</li>
 *     <li>{@code %friends_online%} / {@code %friends_list%} - names of the online friends, at most
 *     {@value #DEFAULT_LIMIT}, then "+N more"</li>
 *     <li>{@code %friends_online_<n>%} / {@code %friends_list_<n>%} - the same with your own limit</li>
 *     <li>{@code %friends_all%} / {@code %friends_all_<n>%} - every friend, online or not</li>
 *     <li>{@code %friends_following_count%}, {@code %friends_followers_count%}</li>
 * </ul>
 */
public class FriendsExpansion extends PlaceholderExpansion {

    static final int DEFAULT_LIMIT = 5;
    static final String NONE = "None";

    private final UltimateDonutSmp2 plugin;

    public FriendsExpansion(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "friends";
    }

    @Override
    public @NotNull String getAuthor() {
        return "UltimateDonutSmp2";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        return Viewer.callFor(player, () -> answer(player, params));
    }

    private @Nullable String answer(OfflinePlayer player, @NotNull String params) {
        FriendsManager friends = plugin.getFriendsManager();
        if (player == null || friends == null) {
            return null;
        }
        UUID uuid = player.getUniqueId();
        String key = params.toLowerCase(Locale.ROOT);

        switch (key) {
            case "count":
                return String.valueOf(friendIds(friends, uuid).size());
            case "online_count":
                return String.valueOf(onlineFriendNames(friends, player).size());
            case "following_count":
                return String.valueOf(safeSize(friends.getFollowing(uuid)));
            case "followers_count":
                return String.valueOf(safeSize(friends.getFollowers(uuid)));
            default:
                break;
        }

        if (key.equals("online") || key.equals("list") || key.startsWith("online_") || key.startsWith("list_")) {
            return formatList(onlineFriendNames(friends, player), parseLimit(key), NONE);
        }
        if (key.equals("all") || key.startsWith("all_")) {
            return formatList(allFriendNames(friends, uuid), parseLimit(key), NONE);
        }
        return null;
    }

    /** "A, B, C +2 more"; {@code none} when the list is empty. */
    static String formatList(List<String> names, int limit, String none) {
        if (names == null || names.isEmpty()) {
            return none;
        }
        int shown = Math.min(Math.max(1, limit), names.size());
        String joined = String.join(", ", names.subList(0, shown));
        int hidden = names.size() - shown;
        return hidden > 0 ? joined + " +" + hidden + " more" : joined;
    }

    /** The number after the last underscore ({@code online_3} -> 3), else the default limit. */
    static int parseLimit(String key) {
        int index = key.lastIndexOf('_');
        if (index < 0 || index == key.length() - 1) {
            return DEFAULT_LIMIT;
        }
        try {
            int parsed = Integer.parseInt(key.substring(index + 1));
            return parsed > 0 ? parsed : DEFAULT_LIMIT;
        } catch (NumberFormatException exception) {
            return DEFAULT_LIMIT;
        }
    }

    private List<UUID> friendIds(FriendsManager friends, UUID uuid) {
        List<UUID> ids = new ArrayList<>();
        try {
            for (FollowEntry entry : new ArrayList<>(friends.getFollowing(uuid))) {
                if (entry != null && friends.isFollowing(entry.followedUuid(), uuid)) {
                    ids.add(entry.followedUuid());
                }
            }
        } catch (RuntimeException ignored) {
            // the follow maps are updated on the main thread; a tablist plugin may ask from its own
        }
        return ids;
    }

    private List<String> onlineFriendNames(FriendsManager friends, OfflinePlayer player) {
        StaffModeManager staffMode = plugin.getStaffModeManager();
        Player viewer = player.getPlayer();
        List<String> names = new ArrayList<>();
        for (UUID id : friendIds(friends, player.getUniqueId())) {
            Player online = Bukkit.getPlayer(id);
            if (online != null && online.isOnline()
                    && (staffMode == null || !staffMode.isVanishedFrom(viewer, online))) {
                names.add(displayName(id, online.getName()));
            }
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    private List<String> allFriendNames(FriendsManager friends, UUID uuid) {
        List<String> names = new ArrayList<>();
        try {
            for (FollowEntry entry : new ArrayList<>(friends.getFollowing(uuid))) {
                if (entry == null || !friends.isFollowing(entry.followedUuid(), uuid)) {
                    continue;
                }
                Player online = Bukkit.getPlayer(entry.followedUuid());
                String name = online != null ? online.getName() : entry.followedNameSnapshot();
                if (name != null && !name.isBlank()) {
                    names.add(displayName(entry.followedUuid(), name));
                }
            }
        } catch (RuntimeException ignored) {
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    // hidden players show their alias, never the real account name
    private String displayName(UUID uuid, String name) {
        HideManager hide = plugin.getHideManager();
        return hide == null ? name : hide.plainPublicName(uuid, name);
    }

    private static int safeSize(java.util.Collection<?> collection) {
        return collection == null ? 0 : collection.size();
    }
}
