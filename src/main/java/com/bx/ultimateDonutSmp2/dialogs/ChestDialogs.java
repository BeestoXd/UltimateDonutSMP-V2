package com.bx.ultimateDonutSmp2.dialogs;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.screens.FriendsDialog;
import com.bx.ultimateDonutSmp2.dialogs.screens.HomesDialog;
import com.bx.ultimateDonutSmp2.dialogs.screens.MainDialog;
import com.bx.ultimateDonutSmp2.dialogs.screens.PayDialog;
import com.bx.ultimateDonutSmp2.dialogs.screens.RtpQueueDialog;
import com.bx.ultimateDonutSmp2.dialogs.screens.StatsDialog;
import com.bx.ultimateDonutSmp2.dialogs.screens.TeleportDialog;
import com.bx.ultimateDonutSmp2.utils.SignInputUtil;
import com.bx.ultimateDonutSmp2.utils.SpigotScheduler;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The screens that only existed as dialogs, as chests: homes, friends, the main menu and the player
 * lists (#448). For Spigot, which has no dialogs, and for servers that switched them off.
 *
 * <p>The screens themselves are the same classes with the same texts from dialog.yml. Settings,
 * statistics, leaderboards and orders have chest menus of their own, so their buttons run the
 * command.</p>
 */
public final class ChestDialogs implements Listener {

    /** Actions of the main menu that lead to a chest menu which already exists. */
    private static final Map<String, String> COMMANDS = Map.of(
            DialogActions.SETTINGS, "settings",
            DialogActions.LEADERBOARDS_MENU, "leaderboard",
            DialogActions.ORDERS, "orders",
            DialogActions.ORDERS_MENU, "orders"
    );

    private final UltimateDonutSmp2 plugin;
    private final DialogSession.Store sessions = new DialogSession.Store();
    private final MainDialog main;
    private final HomesDialog homes;
    private final FriendsDialog friends;
    private final PayDialog pay;
    private final TeleportDialog teleport;
    private final StatsDialog stats;
    private final RtpQueueDialog rtpQueue;
    private final List<DialogScreen> screens;

    public ChestDialogs(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
        DialogConfig config = new DialogConfig(plugin, true);
        this.main = new MainDialog(plugin, config, sessions);
        this.homes = new HomesDialog(plugin, config, sessions);
        this.friends = new FriendsDialog(plugin, config, sessions);
        this.pay = new PayDialog(plugin, config, sessions);
        this.teleport = new TeleportDialog(plugin, config, sessions);
        this.stats = new StatsDialog(plugin, config, sessions);
        this.rtpQueue = new RtpQueueDialog(plugin, config, sessions);
        this.screens = List.of(main, pay, stats, homes, friends, teleport, rtpQueue);
    }

    public boolean openMain(Player player) {
        return main.open(player);
    }

    public boolean openHomes(Player player) {
        return homes.open(player);
    }

    public boolean openFriends(Player player, DialogSession.FriendFilter filter, String search) {
        return friends.open(player, filter, search);
    }

    public boolean openPay(Player player) {
        return pay.open(player);
    }

    public boolean openTeleport(Player player) {
        return teleport.open(player);
    }

    public boolean openStats(Player player) {
        return stats.open(player);
    }

    /** The short profile of one player. */
    public boolean openStats(Player player, String targetName) {
        return stats.openFor(player, targetName);
    }

    public boolean openRtpQueue(Player player) {
        return rtpQueue.open(player);
    }

    /** Opens a finished screen. One that only asks for a text goes straight to the sign. */
    boolean show(Player player, ChestScreen screen) {
        if (screen.input() != null && !screen.buttons().isEmpty() && screen.buttons().size() <= 2) {
            ChestScreen.Button back = screen.buttons().size() > 1 ? screen.buttons().get(1) : screen.exit();
            ask(player, screen, answer -> {
                if (answer != null) {
                    perform(player, screen.buttons().get(0), answer);
                } else if (back != null) {
                    perform(player, back, null);
                }
            });
            return true;
        }
        new ChestDialogMenu(plugin, screen, 0).open(player);
        return true;
    }

    /** The first button of a screen with an input sends it, so that one asks for the text first. */
    void press(Player player, ChestScreen screen, ChestScreen.Button button) {
        if (screen.input() != null && button == screen.buttons().get(0)) {
            ask(player, screen, answer -> perform(player, button, answer));
        } else {
            perform(player, button, null);
        }
    }

    private void ask(Player player, ChestScreen screen, Consumer<String> then) {
        player.closeInventory();
        SignInputUtil.open(plugin, player,
                List.of("", "\u2191\u2191\u2191\u2191\u2191", DialogText.plain(screen.input().label()), ""), 0,
                answer -> plugin.getSpigotScheduler().runEntity(player, () -> {
                    if (player.isOnline()) {
                        then.accept(answer == null || answer.isBlank() ? null : answer.trim());
                    }
                }));
    }

    private void perform(Player player, ChestScreen.Button button, String answer) {
        if (button.command() != null) {
            run(player, button.command());
            return;
        }
        String action = button.action();
        if (action == null) {
            return;
        }
        String command = DialogActions.commandOf(action);
        if (command != null && !SpigotScheduler.mayRunCommand(player, command)
                || DialogActions.CLOSE.equals(action)) {
            player.closeInventory();
            return;
        }
        if (COMMANDS.containsKey(action) || isDialog(action)) {
            run(player, COMMANDS.getOrDefault(action, command));
            return;
        }
        sessions.answering(answer, () -> {
            for (DialogScreen screen : screens) {
                if (screen.handle(player, action, null)) {
                    return;
                }
            }
        });
    }

    /** With only some of the dialogs switched off, a button can lead from a chest to a dialog. */
    private boolean isDialog(String action) {
        String screen = DialogActions.screenOf(action);
        return screen != null && plugin.getDialogManager() != null
                && plugin.getDialogManager().getConfig().isScreenEnabled(screen);
    }

    private void run(Player player, String command) {
        player.closeInventory();
        String trimmed = command.trim();
        plugin.getSpigotScheduler().runEntity(player, () -> {
            if (player.isOnline()) {
                plugin.getSpigotScheduler().dispatchPlayerCommand(
                        player, trimmed.startsWith("/") ? trimmed.substring(1) : trimmed);
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sessions.remove(event.getPlayer().getUniqueId());
    }
}
