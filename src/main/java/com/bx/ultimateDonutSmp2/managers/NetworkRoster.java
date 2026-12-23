package com.bx.ultimateDonutSmp2.managers;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Who is online on the other servers of the network.
 *
 * <p>Every server announces its own players whenever somebody joins or leaves, and again every few
 * seconds. Commands can look a player up here without asking Redis or the database, so they stay on
 * the main thread. A server that stops announcing is forgotten after {@link #SILENT_AFTER_MILLIS}.</p>
 */
public final class NetworkRoster {

    static final long SILENT_AFTER_MILLIS = 35_000L;

    /**
     * A player on another server.
     *
     * @param name       their account name
     * @param publicName what other players may call them: the alias while they use /hide
     * @param vanished   whether staff vanish hides them, in which case only staff may find them
     * @param serverId   the server they are on, by its proxy name
     * @param punishExempt whether their permissions protect them from punishments
     * @param freezeExempt whether their permissions protect them from /freeze
     */
    public record RemotePlayer(UUID uuid, String name, String publicName, boolean vanished, String serverId,
                               boolean punishExempt, boolean freezeExempt) {

        RemotePlayer(UUID uuid, String name, String publicName, boolean vanished, String serverId) {
            this(uuid, name, publicName, vanished, serverId, false, false);
        }

        /** One letter for each thing that is true, so another one can be added without a new format. */
        private String flags() {
            return (vanished ? "v" : "") + (punishExempt ? "p" : "") + (freezeExempt ? "f" : "");
        }
    }

    private record RemoteServer(String serverId, long heardAt, Map<UUID, RemotePlayer> players) {
    }

    private final Map<String, RemoteServer> servers = new ConcurrentHashMap<>();

    /** Takes over the list one server sent about itself. */
    void update(String senderToken, String announcement, long now) {
        RemoteServer server = parse(announcement, now);
        if (senderToken != null && server != null) {
            servers.put(senderToken, server);
        }
    }

    void forget(String senderToken) {
        if (senderToken != null) {
            servers.remove(senderToken);
        }
    }

    void clear() {
        servers.clear();
    }

    void prune(long now) {
        servers.values().removeIf(server -> now - server.heardAt() > SILENT_AFTER_MILLIS);
    }

    public RemotePlayer byUuid(UUID uuid) {
        if (uuid == null) {
            return null;
        }
        for (RemoteServer server : servers.values()) {
            RemotePlayer player = server.players().get(uuid);
            if (player != null) {
                return player;
            }
        }
        return null;
    }

    /**
     * Finds a player by what they are called. Without {@code seesEveryone} a hidden player only
     * answers to their alias and a vanished one to nothing, as on their own server.
     */
    public RemotePlayer byName(String name, boolean seesEveryone) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String wanted = name.trim();
        for (RemoteServer server : servers.values()) {
            for (RemotePlayer player : server.players().values()) {
                if (player.vanished() && !seesEveryone) {
                    continue;
                }
                if (player.publicName().equalsIgnoreCase(wanted)
                        || seesEveryone && player.name().equalsIgnoreCase(wanted)) {
                    return player;
                }
            }
        }
        return null;
    }

    /**
     * Everybody to offer in a menu, by name. Players behind an alias are left out like on their own
     * server, because an entry in a menu carries the player's ID.
     */
    public List<RemotePlayer> listed(boolean seesEveryone) {
        List<RemotePlayer> listed = new ArrayList<>();
        for (RemoteServer server : servers.values()) {
            for (RemotePlayer player : server.players().values()) {
                if (seesEveryone || !player.vanished() && player.publicName().equals(player.name())) {
                    listed.add(player);
                }
            }
        }
        listed.sort(java.util.Comparator.comparing(RemotePlayer::name, String.CASE_INSENSITIVE_ORDER));
        return listed;
    }

    /** Names to suggest while typing a command. */
    public Collection<String> names(boolean seesEveryone) {
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (RemoteServer server : servers.values()) {
            for (RemotePlayer player : server.players().values()) {
                if (seesEveryone || !player.vanished()) {
                    names.add(player.publicName());
                }
            }
        }
        return names;
    }

    static String format(String serverId, Collection<RemotePlayer> players) {
        List<String> parts = new ArrayList<>();
        parts.add(encode(serverId));
        for (RemotePlayer player : players) {
            parts.add(player.uuid() + "," + encode(player.name()) + "," + encode(player.publicName())
                    + "," + player.flags());
        }
        return String.join(";", parts);
    }

    private static RemoteServer parse(String announcement, long now) {
        if (announcement == null || announcement.isBlank()) {
            return null;
        }
        String[] parts = announcement.split(";");
        String serverId = decode(parts[0]);
        Map<UUID, RemotePlayer> players = new HashMap<>();
        for (int i = 1; i < parts.length; i++) {
            String[] fields = parts[i].split(",", -1);
            if (fields.length != 4) {
                continue;
            }
            try {
                UUID uuid = UUID.fromString(fields[0]);
                String flags = fields[3];
                players.put(uuid, new RemotePlayer(uuid, decode(fields[1]), decode(fields[2]), flags.contains("v"),
                        serverId, flags.contains("p"), flags.contains("f")));
            } catch (IllegalArgumentException invalid) {
                // One unreadable entry should not hide everybody else.
            }
        }
        return new RemoteServer(serverId, now, Map.copyOf(players));
    }

    static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
