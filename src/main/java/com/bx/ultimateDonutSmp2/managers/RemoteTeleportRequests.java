package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.ThreeChoice;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerLocation;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * {@code /tpa} and {@code /tpahere} between two servers of the network.
 *
 * <p>The request waits on the target's server, which knows their settings and answers for them. Once
 * accepted, whoever travels gets the normal countdown on their own server and is then handed over
 * like a player using a home on another server. Everything here runs on the main thread.</p>
 */
public final class RemoteTeleportRequests {

    static final long EXPIRY_MILLIS = 15L * 60L * 1000L;
    private static final long ANSWER_TICKS = 60L;

    /** What the target's server says about a request. */
    enum Answer {
        SENT,
        ALREADY_SENT,
        IN_COMBAT,
        IN_DUEL,
        BLOCKED,
        TURNED_OFF,
        FRIENDS_ONLY,
        ACCEPTED,
        DENIED
    }

    /** A request waiting for a player on this server. */
    record Incoming(UUID requester, String name, String displayName, boolean here, PlayerLocation spot, long expiresAt) {
    }

    private record Unanswered(UUID target, boolean here) {
    }

    private final UltimateDonutSmp2 plugin;
    private final Map<UUID, List<Incoming>> incoming = new HashMap<>();
    private final Map<UUID, Set<UUID>> outgoing = new HashMap<>();
    private final Map<UUID, Unanswered> unanswered = new HashMap<>();

    public RemoteTeleportRequests(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    /** Asks a player on another server. Their server answers with {@link #receiveAnswer}. */
    public void send(Player requester, NetworkRoster.RemotePlayer target, boolean here) {
        Unanswered waiting = new Unanswered(target.uuid(), here);
        unanswered.put(requester.getUniqueId(), waiting);
        outgoing.computeIfAbsent(requester.getUniqueId(), ignored -> new HashSet<>()).add(target.uuid());
        plugin.getSpigotScheduler().runEntityLater(requester, () -> {
            if (unanswered.remove(requester.getUniqueId(), waiting)) {
                send(requester, "&cThat player is offline.");
            }
        }, ANSWER_TICKS);
        notice(target.uuid(), CrossServerManager.NOTICE_TPA_REQUEST,
                requester.getUniqueId().toString(),
                plugin.getHideManager().plainPublicName(requester),
                plugin.getHideManager().publicName(requester),
                Boolean.toString(here),
                formatSpot(requester.getLocation()));
    }

    /** A request from another server for a player on this one. */
    void receive(Player target, List<String> fields, IncomingNotifier notifier) {
        UUID requester = UUID.fromString(fields.get(0));
        boolean here = Boolean.parseBoolean(fields.get(3));
        NetworkRoster.RemotePlayer sender = plugin.getCrossServerManager().roster().byUuid(requester);
        PlayerLocation spot = parseSpot(requester, sender == null ? "" : sender.serverId(), fields.get(4));
        if (sender == null || spot == null) {
            return;
        }
        Incoming request = new Incoming(requester, fields.get(1), fields.get(2), here, spot,
                System.currentTimeMillis() + EXPIRY_MILLIS);

        Answer refusal = refusal(target, requester, here);
        if (refusal != null) {
            answer(request, target, refusal);
            return;
        }
        if (acceptsAutomatically(target, requester, here)) {
            send(target, LanguageManager.filledIn("&7Auto-accepted teleport request from &b{1}&7.", request.displayName()));
            accept(target, request);
            return;
        }
        if (find(target.getUniqueId(), request.name(), here) != null) {
            answer(request, target, Answer.ALREADY_SENT);
            return;
        }
        incoming.computeIfAbsent(target.getUniqueId(), ignored -> new ArrayList<>()).add(request);
        answer(request, target, Answer.SENT);
        notifier.show(target, request.name(), request.displayName(), here);
    }

    /** Shows a waiting request the way a local one is shown. */
    public interface IncomingNotifier {
        void show(Player target, String requesterName, String requesterDisplayName, boolean here);
    }

    private Answer refusal(Player target, UUID requester, boolean here) {
        UUID uuid = target.getUniqueId();
        if (plugin.getDuelManager() != null
                && (plugin.getDuelManager().isInDuel(uuid) || plugin.getDuelManager().isTransitioning(uuid))) {
            return Answer.IN_DUEL;
        }
        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(uuid)) {
            return Answer.IN_COMBAT;
        }
        FriendsManager friends = plugin.getFriendsManager();
        if (plugin.getIgnoreManager().isIgnoring(uuid, requester)
                || friends != null && friends.isTeleportRequestBlocked(requester, uuid)) {
            return Answer.BLOCKED;
        }
        PlayerData data = plugin.getPlayerDataManager().get(target);
        if (data == null || friends != null && friends.isTpaAutoAcceptEnabled(requester, uuid)) {
            return null;
        }
        ThreeChoice choice = here ? data.getTpaHereRequestsChoice() : data.getTpaRequestsChoice();
        if (choice == ThreeChoice.OFF) {
            return Answer.TURNED_OFF;
        }
        if (choice == ThreeChoice.FRIENDS_FOLLOWED && (friends == null || !friends.isFollowing(uuid, requester))) {
            return Answer.FRIENDS_ONLY;
        }
        return null;
    }

    private boolean acceptsAutomatically(Player target, UUID requester, boolean here) {
        if (plugin.getFriendsManager() != null
                && plugin.getFriendsManager().isTpaAutoAcceptEnabled(requester, target.getUniqueId())) {
            return true;
        }
        PlayerData data = plugin.getPlayerDataManager().get(target);
        return data != null && (here ? data.isAutoTpaHereEnabled() : data.isTpauto());
    }

    /** Accepts the newest waiting request, or the newest from {@code name}. False when there is none. */
    public boolean accept(Player target, String name) {
        Incoming request = take(target.getUniqueId(), name);
        if (request == null) {
            return false;
        }
        Answer refusal = plugin.getDuelManager() != null && plugin.getDuelManager().isInDuel(target.getUniqueId())
                ? Answer.IN_DUEL : null;
        if (refusal != null) {
            send(target, "&cyou cannot use TPA during a duel.");
            answer(request, target, refusal);
            return true;
        }
        accept(target, request);
        return true;
    }

    private void accept(Player target, Incoming request) {
        if (request.here()) {
            plugin.getTeleportManager().queue(target, request.spot(), "TPAHERE", null);
        }
        send(target, plugin.getConfigManager().getMessage(
                request.here() ? "TPA.HERE-ACCEPTED" : "TPA.ACCEPTED", "{player}", request.displayName()));
        play(target, "TPA.CONFIRM");
        notice(request.requester(), CrossServerManager.NOTICE_TPA_ANSWER,
                target.getUniqueId().toString(), plugin.getHideManager().publicName(target),
                Boolean.toString(request.here()), Answer.ACCEPTED.name(), formatSpot(target.getLocation()));
    }

    /** Turns down the newest waiting request, or the newest from {@code name}. False when there is none. */
    public boolean deny(Player target, String name) {
        Incoming request = take(target.getUniqueId(), name);
        if (request == null) {
            return false;
        }
        send(target, "&7TPA request denied.");
        answer(request, target, Answer.DENIED);
        return true;
    }

    private void answer(Incoming request, Player target, Answer answer) {
        notice(request.requester(), CrossServerManager.NOTICE_TPA_ANSWER,
                target.getUniqueId().toString(), plugin.getHideManager().publicName(target),
                Boolean.toString(request.here()), answer.name(), "");
    }

    /** What became of a request a player on this server sent. */
    void receiveAnswer(Player requester, List<String> fields) {
        UUID target = UUID.fromString(fields.get(0));
        String name = fields.get(1);
        boolean here = Boolean.parseBoolean(fields.get(2));
        Answer answer = Answer.valueOf(fields.get(3));

        unanswered.remove(requester.getUniqueId(), new Unanswered(target, here));
        Set<UUID> waiting = outgoing.get(requester.getUniqueId());
        if (answer != Answer.SENT && answer != Answer.ALREADY_SENT && waiting != null) {
            boolean known = waiting.remove(target);
            if (waiting.isEmpty()) {
                outgoing.remove(requester.getUniqueId());
            }
            if (!known) {
                return;
            }
        }

        switch (answer) {
            case SENT -> {
                send(requester, plugin.getConfigManager().getMessage(
                        here ? "TPA.HERE-INVITE-DELIVERED" : "TPA.INVITE-DELIVERED", "{player}", name));
                play(requester, "TPA.REQUEST-OUT");
            }
            case ALREADY_SENT -> send(requester, plugin.getConfigManager().getMessage("TPA.STILL-WAITING", "{player}", name));
            case IN_COMBAT -> send(requester, LanguageManager.filledIn("&c{1} is currently in combat.", name));
            case IN_DUEL -> send(requester, "&cyou cannot use TPA during a duel.");
            case BLOCKED -> send(requester, LanguageManager.filledIn("&c{1} has disabled teleport requests from you.", name));
            case TURNED_OFF -> send(requester, LanguageManager.filledIn("&c{1} has teleport requests turned off.", name));
            case FRIENDS_ONLY -> send(requester, LanguageManager.filledIn(
                    "&c{1} only accepts teleport requests from friends/followed.",
                    name));
            case DENIED -> send(requester, "&7Your teleport request was denied.");
            case ACCEPTED -> {
                if (!here) {
                    NetworkRoster.RemotePlayer remote = plugin.getCrossServerManager().roster().byUuid(target);
                    PlayerLocation spot = remote == null ? null : parseSpot(target, remote.serverId(), fields.get(4));
                    if (spot == null) {
                        send(requester, "&cThat player is offline.");
                        return;
                    }
                    plugin.getTeleportManager().queue(requester, spot, "TPA", null);
                }
                send(requester, plugin.getConfigManager().getMessage(
                        here ? "TPA.TARGET-SAID-YES-HERE" : "TPA.TARGET-SAID-YES", "{player}", name));
                play(requester, "TPA.CONFIRM");
            }
        }
    }

    /** Takes back everything this player asked for on other servers. */
    public void cancelAll(UUID requester) {
        unanswered.remove(requester);
        Set<UUID> targets = outgoing.remove(requester);
        if (targets != null) {
            for (UUID target : targets) {
                notice(target, CrossServerManager.NOTICE_TPA_CANCEL, requester.toString());
            }
        }
    }

    void receiveCancel(Player target, List<String> fields) {
        UUID requester = UUID.fromString(fields.get(0));
        List<Incoming> waiting = incoming.get(target.getUniqueId());
        if (waiting != null) {
            waiting.removeIf(request -> request.requester().equals(requester));
        }
    }

    /** Clears both directions for a player leaving this server. */
    public void forget(UUID uuid) {
        cancelAll(uuid);
        incoming.remove(uuid);
    }

    /** Names of waiting requesters, for tab completion of /tpaccept and /tpadeny. */
    public List<String> waitingNames(UUID target) {
        List<String> names = new ArrayList<>();
        for (Incoming request : live(target)) {
            names.add(request.name());
        }
        return names;
    }

    public boolean isWaiting(UUID target, String name, boolean here) {
        return find(target, name, here) != null;
    }

    private Incoming find(UUID target, String name, boolean here) {
        for (Incoming request : live(target)) {
            if (request.here() == here && request.name().equalsIgnoreCase(name)) {
                return request;
            }
        }
        return null;
    }

    private Incoming take(UUID target, String name) {
        List<Incoming> waiting = live(target);
        for (int i = waiting.size() - 1; i >= 0; i--) {
            if (name == null || waiting.get(i).name().equalsIgnoreCase(name)) {
                return waiting.remove(i);
            }
        }
        return null;
    }

    private List<Incoming> live(UUID target) {
        List<Incoming> waiting = incoming.get(target);
        if (waiting == null) {
            return new ArrayList<>();
        }
        long now = System.currentTimeMillis();
        waiting.removeIf(request -> request.expiresAt() <= now);
        return waiting;
    }

    static String formatSpot(Location location) {
        return NetworkRoster.encode(location.getWorld() == null ? "" : location.getWorld().getName())
                + "|" + location.getX() + "|" + location.getY() + "|" + location.getZ()
                + "|" + location.getYaw() + "|" + location.getPitch();
    }

    static PlayerLocation parseSpot(UUID player, String serverId, String value) {
        String[] parts = value == null ? new String[0] : value.split("\\|", -1);
        if (parts.length != 6 || parts[0].isEmpty()) {
            return null;
        }
        try {
            return new PlayerLocation(player, serverId, NetworkRoster.decode(parts[0]),
                    Double.parseDouble(parts[1]), Double.parseDouble(parts[2]), Double.parseDouble(parts[3]),
                    Float.parseFloat(parts[4]), Float.parseFloat(parts[5]));
        } catch (NumberFormatException invalid) {
            return null;
        }
    }

    private void notice(UUID player, String kind, String... fields) {
        plugin.getCrossServerManager().sendNotice(player, kind, fields);
    }

    private void send(Player player, String message) {
        player.sendMessage(ColorUtils.toComponent(message));
    }

    private void play(Player player, String path) {
        SoundUtils.play(plugin, player, plugin.getConfigManager().getSound(path),
                PlayerSettingUtils.SoundChannel.NOTIFICATION);
    }
}
