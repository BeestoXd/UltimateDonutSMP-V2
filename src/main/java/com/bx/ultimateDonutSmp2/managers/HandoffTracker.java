package com.bx.ultimateDonutSmp2.managers;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Players who joined this server while another server still held them.
 *
 * <p>Behind Velocity or BungeeCord a switch logs the player in here first and only then
 * disconnects them from the server they are leaving, so that server's quit save always lands
 * after this server read the row. Until its {@code SAVED} message arrives, the copy here is out of
 * date: this server holds back saving anything but balances, and reads the row again once the
 * message comes. A player whose old server never reports (it crashed, Redis dropped the message)
 * stops being held back after the pause runs out.</p>
 */
final class HandoffTracker {

    /** How long an arrival is remembered at all, so a lost message cannot leak an entry. */
    static final long FORGET_AFTER_MILLIS = 60_000L;

    private record Arrival(long pauseUntil, long forgetAt, boolean saved) {
    }

    private final Map<UUID, Arrival> arrivals = new ConcurrentHashMap<>();

    /** A player is logging in here while another server still holds them. */
    void begin(UUID uuid, long now, long pauseMillis) {
        if (uuid == null) {
            return;
        }
        arrivals.put(uuid, new Arrival(now + Math.max(0L, pauseMillis), now + FORGET_AFTER_MILLIS, false));
    }

    /**
     * The server the player came from has saved them. True when the player was arriving here, so
     * their row has to be read again; false for anyone else.
     */
    boolean markSaved(UUID uuid, long now) {
        Arrival arrival = uuid == null ? null : arrivals.get(uuid);
        if (arrival == null) {
            return false;
        }
        if (now > arrival.forgetAt()) {
            arrivals.remove(uuid);
            return false;
        }
        arrivals.put(uuid, new Arrival(arrival.pauseUntil(), arrival.forgetAt(), true));
        return true;
    }

    /** Whether saving this player's row has to wait for the other server. */
    boolean savesPaused(UUID uuid, long now) {
        Arrival arrival = uuid == null ? null : arrivals.get(uuid);
        return arrival != null && !arrival.saved() && now < arrival.pauseUntil();
    }

    /** True once, when the other server's save has arrived and the row is due to be read again. */
    boolean takeSaved(UUID uuid) {
        Arrival arrival = uuid == null ? null : arrivals.get(uuid);
        if (arrival == null || !arrival.saved()) {
            return false;
        }
        arrivals.remove(uuid);
        return true;
    }

    void forget(UUID uuid) {
        if (uuid != null) {
            arrivals.remove(uuid);
        }
    }

    void prune(long now) {
        arrivals.entrySet().removeIf(entry -> now > entry.getValue().forgetAt());
    }

    void clear() {
        arrivals.clear();
    }
}
