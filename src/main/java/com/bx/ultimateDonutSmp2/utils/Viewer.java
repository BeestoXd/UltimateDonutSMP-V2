package com.bx.ultimateDonutSmp2.utils;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.function.Supplier;

/**
 * The player that texts on this thread are made for. LanguageManager answers in the language of that
 * player, and in the one of the server while there is none.
 *
 * <p>Commands, events, menus and tasks of a player set it by themselves. Only what somebody else gets
 * to read in the meantime needs a call of its own.</p>
 */
public final class Viewer {

    private static final ThreadLocal<Player> CURRENT = new ThreadLocal<>();

    private Viewer() {
    }

    public static Player current() {
        return CURRENT.get();
    }

    /** @param player null for the language of the server */
    public static void run(Player player, Runnable work) {
        call(player, () -> {
            work.run();
            return null;
        });
    }

    /** @param player null for the language of the server */
    public static <T> T call(Player player, Supplier<T> work) {
        Player before = CURRENT.get();
        if (before == player) {
            return work.get();
        }
        set(player);
        try {
            return work.get();
        } finally {
            set(before);
        }
    }

    /** For something about a player that is shown to them, unless somebody else is looking already. */
    public static <T> T callFor(OfflinePlayer player, Supplier<T> work) {
        return current() == null && player instanceof Player online ? call(online, work) : work.get();
    }

    /** Sends a player a text in their own language. */
    public static void tell(Player player, Supplier<String> text) {
        run(player, () -> player.sendMessage(ColorUtils.toComponent(text.get())));
    }

    /** The same work with the viewer of this moment, for another thread or a later tick. */
    public static Runnable keep(Runnable work) {
        Player player = CURRENT.get();
        return player == null || work == null ? work : () -> run(player, work);
    }

    private static void set(Player player) {
        if (player == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(player);
        }
    }
}
