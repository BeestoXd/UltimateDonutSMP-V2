package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.ChatClickMessages;
import com.bx.ultimateDonutSmp2.managers.CrossServerManager;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.managers.NetworkRoster;
import com.bx.ultimateDonutSmp2.managers.TPAManager;
import com.bx.ultimateDonutSmp2.menus.TpaConfirmMenu;
import com.bx.ultimateDonutSmp2.menus.TpaQueueMenu;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.UUID;

public class TPACommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public TPACommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player only.");
            return true;
        }

        // The name and not the label, which is "tpdeny" for the alias of /tpadeny.
        switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "tpa" -> handleTpa(player, args);
            case "tpahere" -> handleTpaHere(player, args);
            case "tpaccept" -> handleAccept(player, args);
            case "tpadeny" -> handleDeny(player, args);
            case "tpacancel" -> {
                plugin.getTPAManager().cancelRequestsByRequester(player.getUniqueId());
                plugin.getCrossServerManager().teleportRequests().cancelAll(player.getUniqueId());
                send(player, plugin.getConfigManager().getMessage("TPA.WITHDRAWN"));
            }
            default -> {
            }
        }
        return true;
    }

    private void handleTpa(Player player, String[] args) {
        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(player.getUniqueId())) {
            send(player, plugin.getCombatManager().getBlockMessage());
            return;
        }

        if (args.length == 0) {
            if (plugin.getDialogManager() != null && plugin.getDialogManager().openTeleport(player)) {
                return;
            }
            if (plugin.getTPAManager().getQueuedRequests(player.getUniqueId(), false).isEmpty()) {
                plugin.getChestDialogs().openTeleport(player);
            } else {
                new TpaQueueMenu(plugin, false).open(player);
            }
            return;
        }

        Player target = plugin.getHideManager().findOnlinePlayer(player, args[0]);
        if (target == null && sendToOtherServer(player, args[0], false)) {
            return;
        }
        if (target == null || target.equals(player)) {
            send(player, target == null ? "&cThat player is offline."
                    : plugin.getConfigManager().getMessage("TPA.SELF-INVITE-BLOCKED"));
            return;
        }

        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(target.getUniqueId())) {
            send(player, LanguageManager.filledIn("&c{1} is currently in combat.", target.getName()));
            return;
        }

        if (plugin.getIgnoreManager().blocks(target.getUniqueId(), player)
                || plugin.getFriendsManager() != null && plugin.getFriendsManager().isTeleportRequestBlocked(player.getUniqueId(), target.getUniqueId())) {
            send(player, LanguageManager.filledIn("&c{1} has disabled teleport requests from you.", target.getName()));
            return;
        }

        if (plugin.getFriendsManager() != null && plugin.getFriendsManager().isTpaAutoAcceptEnabled(player.getUniqueId(), target.getUniqueId())) {
            plugin.getSpigotScheduler().runEntity(player, () -> {
                plugin.getTeleportManager().queue(player, target.getLocation(), "TPA", null);
                send(player, plugin.getConfigManager().getMessage("TPA.TARGET-SAID-YES", "{player}", target.getName()));
                Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn(
                        "&7Auto-accepted teleport request from &b{1}&7.",
                        player.getName()))));
            });
            return;
        }

        PlayerData targetData = plugin.getPlayerDataManager().get(target);
        if (targetData != null) {
            com.bx.ultimateDonutSmp2.models.ThreeChoice choice = targetData.getTpaRequestsChoice();
            if (choice == com.bx.ultimateDonutSmp2.models.ThreeChoice.OFF) {
                int queuePosition = plugin.getTPAManager().queueManualTPA(player, target);
                if (queuePosition == 0) {
                    sendAlreadySent(player, target);
                    return;
                }

                send(player, plugin.getConfigManager().getMessage("TPA.INVITE-DELIVERED", "{player}", publicName(target)));
                send(player, LanguageManager.filledIn(
                        "&7Your /tpa request was stored in &b{1}&7's queue &8(#{2}&8).",
                        publicName(target), queuePosition));
                playNotification(player, "TPA.REQUEST-OUT");
                return;
            } else if (choice == com.bx.ultimateDonutSmp2.models.ThreeChoice.FRIENDS_FOLLOWED) {
                boolean isFriendOrFollowed = plugin.getFriendsManager() != null && plugin.getFriendsManager().isFollowing(target.getUniqueId(), player.getUniqueId());
                if (!isFriendOrFollowed) {
                    send(player, LanguageManager.filledIn(
                            "&c{1} only accepts teleport requests from friends/followed.",
                            target.getName()));
                    return;
                }
            }
        }

        if (targetData != null && targetData.isTpauto()) {
            int queuePosition = plugin.getTPAManager().queueAutoTPA(player, target, false);
            if (queuePosition == 0) {
                sendAlreadySent(player, target);
                return;
            }

            send(player, plugin.getConfigManager().getMessage("TPA.INVITE-DELIVERED", "{player}", publicName(target)));
            if (queuePosition > 1) {
                send(player, LanguageManager.filledIn(
                        "&7Your /tpa request was stored in &b{1}&7's auto-accept queue &8(#{2}&8).",
                        publicName(target), queuePosition));
            }
            playNotification(player, "TPA.REQUEST-OUT");
            plugin.getTPAManager().processQueuedAutoRequests(target.getUniqueId());
            return;
        }

        if (!plugin.getTPAManager().sendTPA(player, target)) {
            sendAlreadySent(player, target);
            return;
        }
        send(player, plugin.getConfigManager().getMessage("TPA.INVITE-DELIVERED", "{player}", publicName(target)));
        playNotification(player, "TPA.REQUEST-OUT");
        sendIncomingRequest(player, target, false);
    }

    private void handleTpaHere(Player player, String[] args) {
        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(player.getUniqueId())) {
            send(player, plugin.getCombatManager().getBlockMessage());
            return;
        }

        if (args.length == 0) {
            new TpaQueueMenu(plugin, true).open(player);
            return;
        }

        Player target = plugin.getHideManager().findOnlinePlayer(player, args[0]);
        if (target == null && sendToOtherServer(player, args[0], true)) {
            return;
        }
        if (target == null || target.equals(player)) {
            send(player, target == null ? "&cThat player is offline."
                    : plugin.getConfigManager().getMessage("TPA.SELF-INVITE-BLOCKED"));
            return;
        }

        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(target.getUniqueId())) {
            send(player, LanguageManager.filledIn("&c{1} is currently in combat.", target.getName()));
            return;
        }

        if (plugin.getIgnoreManager().blocks(target.getUniqueId(), player)
                || plugin.getFriendsManager() != null && plugin.getFriendsManager().isTeleportRequestBlocked(player.getUniqueId(), target.getUniqueId())) {
            send(player, LanguageManager.filledIn("&c{1} has disabled teleport requests from you.", target.getName()));
            return;
        }

        if (plugin.getFriendsManager() != null && plugin.getFriendsManager().isTpaAutoAcceptEnabled(player.getUniqueId(), target.getUniqueId())) {
            plugin.getSpigotScheduler().runEntity(target, () -> {
                plugin.getTeleportManager().queue(target, player.getLocation(), "TPAHERE", null);
                send(player, plugin.getConfigManager().getMessage("TPA.TARGET-SAID-YES-HERE", "{player}", target.getName()));
                target.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn(
                        "&7Auto-accepted teleport request from &b{1}&7.",
                        player.getName())));
            });
            return;
        }

        PlayerData targetData = plugin.getPlayerDataManager().get(target);
        if (targetData != null) {
            com.bx.ultimateDonutSmp2.models.ThreeChoice choice = targetData.getTpaHereRequestsChoice();
            if (choice == com.bx.ultimateDonutSmp2.models.ThreeChoice.OFF) {
                int queuePosition = plugin.getTPAManager().queueManualTPAHere(player, target);
                if (queuePosition == 0) {
                    sendAlreadySent(player, target);
                    return;
                }

                send(player, plugin.getConfigManager().getMessage("TPA.HERE-INVITE-DELIVERED", "{player}", publicName(target)));
                send(player, LanguageManager.filledIn(
                        "&7Your /tpahere request was added to &b{1}&7's queue &8(#{2}&8).",
                        publicName(target), queuePosition));
                playNotification(player, "TPA.REQUEST-OUT");
                return;
            } else if (choice == com.bx.ultimateDonutSmp2.models.ThreeChoice.FRIENDS_FOLLOWED) {
                boolean isFriendOrFollowed = plugin.getFriendsManager() != null && plugin.getFriendsManager().isFollowing(target.getUniqueId(), player.getUniqueId());
                if (!isFriendOrFollowed) {
                    send(player, LanguageManager.filledIn(
                            "&c{1} only accepts teleport-here requests from friends/followed.",
                            target.getName()));
                    return;
                }
            }
        }

        if (targetData != null && targetData.isAutoTpaHereEnabled()) {
            int queuePosition = plugin.getTPAManager().queueAutoTPAHere(player, target, false);
            if (queuePosition == 0) {
                sendAlreadySent(player, target);
                return;
            }

            send(player, plugin.getConfigManager().getMessage("TPA.HERE-INVITE-DELIVERED", "{player}", publicName(target)));
            if (queuePosition > 1) {
                send(player, LanguageManager.filledIn(
                        "&7Your /tpahere request was added to &b{1}&7's auto-accept queue &8(#{2}&8).",
                        publicName(target), queuePosition));
            }
            playNotification(player, "TPA.REQUEST-OUT");
            plugin.getTPAManager().processQueuedAutoRequests(target.getUniqueId());
            return;
        }

        if (!plugin.getTPAManager().sendTPAHere(player, target)) {
            sendAlreadySent(player, target);
            return;
        }
        send(player, plugin.getConfigManager().getMessage("TPA.HERE-INVITE-DELIVERED", "{player}", publicName(target)));
        playNotification(player, "TPA.REQUEST-OUT");
        sendIncomingRequest(player, target, true);
    }

    /** Hands the request to the other server when the player is there. False when they aren't anywhere. */
    private boolean sendToOtherServer(Player player, String name, boolean tpaHere) {
        CrossServerManager crossServer = plugin.getCrossServerManager();
        NetworkRoster.RemotePlayer remote = crossServer == null ? null : crossServer.findRemotePlayer(player, name);
        if (remote == null) {
            return false;
        }
        if (plugin.getDuelManager() != null && plugin.getDuelManager().isInDuel(player.getUniqueId())) {
            send(player, "&cyou cannot use TPA during a duel.");
        } else {
            crossServer.teleportRequests().send(player, remote, tpaHere);
        }
        return true;
    }

    /** The message, click and confirm menu for a request that came from another server. */
    public void showRemoteRequest(Player target, String requesterName, String requesterDisplayName, boolean tpaHere) {
        Viewer.run(target, () -> showRequest(target, requesterName, requesterDisplayName, tpaHere));
    }

    private void showRequest(Player target, String requesterName, String requesterDisplayName, boolean tpaHere) {
        PlayerData targetData = plugin.getPlayerDataManager().get(target);
        if (targetData != null && !targetData.isTeleportAlertsEnabled()) {
            return;
        }
        playNotification(target, "TPA.REQUEST-IN");
        String message = plugin.getConfigManager().getMessage(
                tpaHere ? "TPA.HERE-REQUEST-IN" : "TPA.REQUEST-IN", "{player}", requesterDisplayName);
        boolean sent = ChatClickMessages.sendInstantAction(plugin, target, message, "&eClick to accept", clicker -> {
            if (plugin.getCrossServerManager().teleportRequests().isWaiting(clicker.getUniqueId(), requesterName, tpaHere)) {
                clicker.closeInventory();
                handleAccept(clicker, new String[] {requesterName});
            }
        });
        if (!sent) {
            TextComponent line = ColorUtils.toBaseComponent(message);
            line.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpaccept " + requesterName));
            target.spigot().sendMessage(line);
        }
        nameTheCommand(target, requesterName);
        if (shouldOpenTpaConfirmMenu(target)) {
            plugin.getSpigotScheduler().runEntityLater(target, () -> {
                if (target.isOnline() && shouldOpenTpaConfirmMenu(target)
                        && plugin.getCrossServerManager().teleportRequests()
                        .isWaiting(target.getUniqueId(), requesterName, tpaHere)) {
                    new TpaConfirmMenu(plugin, requesterName, tpaHere).open(target);
                }
            }, 1L);
        }
    }

    private void handleAccept(Player player, String[] args) {
        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(player.getUniqueId())) {
            send(player, plugin.getCombatManager().getBlockMessage());
            return;
        }

        if (args.length > 0) {
            Player requester = plugin.getHideManager().findOnlineOrVanished(player, args[0]);
            if (requester == null
                    || !plugin.getTPAManager().hasPendingFrom(player.getUniqueId(), requester.getUniqueId())) {
                if (plugin.getCrossServerManager().teleportRequests().accept(player, args[0])) {
                    return;
                }
                send(player, plugin.getConfigManager().getMessage("TPA.NOTHING-PENDING", "{player}", args[0]));
                return;
            }
            plugin.getTPAManager().acceptPendingFrom(player, requester.getUniqueId());
            return;
        }

        if (!plugin.getTPAManager().hasRequest(player.getUniqueId())) {
            if (plugin.getCrossServerManager().teleportRequests().accept(player, null)) {
                return;
            }
            send(player, plugin.getConfigManager().getMessage("TPA.NO-REQUESTS"));
            return;
        }

        plugin.getTPAManager().acceptPendingRequest(player);
    }

    private void handleDeny(Player player, String[] args) {
        TPAManager.TpaRequest request;
        if (args.length > 0) {
            Player requester = plugin.getHideManager().findOnlineOrVanished(player, args[0]);
            request = requester == null
                    ? null
                    : plugin.getTPAManager().removePendingFrom(player.getUniqueId(), requester.getUniqueId());
            if (request == null) {
                if (plugin.getCrossServerManager().teleportRequests().deny(player, args[0])) {
                    return;
                }
                send(player, plugin.getConfigManager().getMessage("TPA.NOTHING-PENDING", "{player}", args[0]));
                return;
            }
        } else {
            request = plugin.getTPAManager().removeNewestPending(player.getUniqueId());
            if (request == null) {
                if (plugin.getCrossServerManager().teleportRequests().deny(player, null)) {
                    return;
                }
                send(player, plugin.getConfigManager().getMessage("TPA.NO-REQUESTS"));
                return;
            }
        }

        send(player, "&7TPA request denied.");
        Player requester = Bukkit.getPlayer(request.requester());
        if (requester != null) {
            Viewer.run(requester, () -> requester.sendMessage(ColorUtils.toComponent("&7Your teleport request was denied.")));
        }
    }

    private void sendAlreadySent(Player player, Player target) {
        send(player, plugin.getConfigManager().getMessage("TPA.STILL-WAITING", "{player}", publicName(target)));
    }

    private void send(Player player, String message) {
        player.sendMessage(ColorUtils.toComponent(message));
    }

    private void sendIncomingRequest(Player requester, Player target, boolean tpaHere) {
        String requesterName = plugin.getHideManager().plainPublicName(requester);
        String requesterDisplayName = publicName(requester);
        UUID requesterUuid = requester.getUniqueId();

        PlayerData targetData = plugin.getPlayerDataManager().get(target);
        boolean alertsEnabled = targetData == null || targetData.isTeleportAlertsEnabled();

        plugin.getSpigotScheduler().runEntity(target, () -> {
            if (!target.isOnline()) {
                return;
            }

            if (alertsEnabled) {
                playNotification(target, "TPA.REQUEST-IN");

                String messagePath = tpaHere ? "TPA.HERE-REQUEST-IN" : "TPA.REQUEST-IN";
                String message = plugin.getConfigManager().getMessage(messagePath, "{player}", requesterDisplayName);
                sendClickableAccept(target, message, requesterUuid, requesterName, tpaHere);

                if (shouldOpenTpaConfirmMenu(target)) {
                    plugin.getSpigotScheduler().runEntityLater(target,
                            () -> openTpaConfirmMenuIfPending(target, requesterUuid, requesterName, tpaHere),
                            1L);
                }
            }
        });
    }

    /**
     * Chat click accepts the request. Minecraft 1.21.6+ would otherwise open a command-confirm
     * dialog for {@code RUN_COMMAND}. Accept still starts the 5s TPA / TPAHERE warmup.
     */
    private void sendClickableAccept(
            Player target,
            String message,
            UUID requesterUuid,
            String requesterName,
            boolean tpaHere
    ) {
        boolean sent = ChatClickMessages.sendInstantAction(
                plugin,
                target,
                message,
                "&eClick to accept",
                clicker -> acceptFromChat(clicker, requesterUuid, tpaHere)
        );
        if (!sent) {
            TextComponent requestMsg = ColorUtils.toBaseComponent(message);
            requestMsg.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpaccept " + requesterName));
            target.spigot().sendMessage(requestMsg);
        }
        nameTheCommand(target, requesterName);
    }

    /** Bedrock has no chat lines to click on. */
    private void nameTheCommand(Player target, String requesterName) {
        if (BedrockPlayers.isBedrock(target)) {
            send(target, plugin.getConfigManager().getMessage(
                    "TPA.INVITE-COMMAND-LINE", "{command}", "/tpaccept " + requesterName));
        }
    }

    private void acceptFromChat(Player clicker, UUID requesterUuid, boolean tpaHere) {
        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(clicker.getUniqueId())) {
            Viewer.run(clicker, () -> clicker.sendMessage(ColorUtils.toComponent(plugin.getCombatManager().getBlockMessage())));
            return;
        }
        if (!plugin.getTPAManager().hasPending(clicker.getUniqueId(), requesterUuid, tpaHere)) {
            return;
        }
        clicker.closeInventory();
        plugin.getTPAManager().acceptPendingRequest(clicker, requesterUuid, tpaHere);
    }

    private void playNotification(Player player, String path) {
        SoundUtils.play(
                plugin,
                player,
                plugin.getConfigManager().getSound(path),
                PlayerSettingUtils.SoundChannel.NOTIFICATION
        );
    }

    private boolean shouldOpenTpaConfirmMenu(Player target) {
        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(target.getUniqueId())) {
            return false;
        }
        PlayerData currentTargetData = plugin.getPlayerDataManager().get(target);
        return currentTargetData == null || currentTargetData.isTpaConfirmMenuEnabled();
    }

    private void openTpaConfirmMenuIfPending(Player target, UUID requesterUuid, String requesterName, boolean tpaHere) {
        if (!target.isOnline() || !shouldOpenTpaConfirmMenu(target)) {
            return;
        }

        if (!plugin.getTPAManager().hasPending(target.getUniqueId(), requesterUuid, tpaHere)) {
            return;
        }

        new TpaConfirmMenu(plugin, requesterName, tpaHere).open(target);
    }

    private String publicName(Player player) {
        return plugin.getHideManager().publicName(player);
    }
}
