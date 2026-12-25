package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.PunishmentType;
import com.bx.ultimateDonutSmp2.models.ThreeChoice;
import com.bx.ultimateDonutSmp2.models.PunishmentRecord;
import com.bx.ultimateDonutSmp2.commands.PunishmentMessages;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import com.bx.ultimateDonutSmp2.utils.TypedColorPolicy;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PrivateMessageManager {

    private static final String BYPASS_DISABLED_PERMISSION = "ultimatedonutsmp2.message.bypass-disabled";

    private final UltimateDonutSmp2 plugin;
    /** How long the sender waits for the other server to answer before being told nobody is there. */
    private static final long REMOTE_ANSWER_TICKS = 60L;

    /** What the receiving server made of a message that came from another one. */
    enum RemoteResult {
        DELIVERED,
        BLOCKED,
        BLOCKED_FOLLOWER,
        DISABLED,
        FRIENDS_ONLY
    }

    private record AwaitedMessage(String id, UUID target, String targetName, String message) {
    }

    private final Map<UUID, UUID> replyTargets = new ConcurrentHashMap<>();
    private final Map<UUID, AwaitedMessage> awaitedMessages = new ConcurrentHashMap<>();

    public PrivateMessageManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    /**
     * Shows a muted player their mute and reports true, so nothing is sent. A mute that left /msg
     * open only moved the problem out of public chat (#377).
     */
    public boolean refuseMuted(CommandSender sender) {
        if (!(sender instanceof Player player) || !plugin.getChatManager().muteBlocksPrivateMessages()) {
            return false;
        }
        PunishmentRecord mute = plugin.getPunishmentManager()
                .getActiveRecord(player.getUniqueId(), player.getName(), PunishmentType.MUTE)
                .orElse(null);
        if (mute == null) {
            return false;
        }
        player.sendMessage(ColorUtils.toComponent(new PunishmentMessages(plugin, true).build(mute)));
        return true;
    }

    /**
     * Writes to a player on another server. That server knows the player's settings, so it decides
     * whether the message gets through and answers; the sender sees the same lines as for somebody
     * next to them.
     */
    public void sendRemotePrivateMessage(CommandSender sender, NetworkRoster.RemotePlayer target, String message) {
        if (sender == null || target == null || message == null || message.isBlank()) {
            return;
        }
        message = TypedColorPolicy.apply(sender, message);
        boolean bypassIgnore = plugin.getIgnoreManager().canBypassIgnore(sender);
        boolean bypassDisabled = PermissionUtils.has(sender, BYPASS_DISABLED_PERMISSION);
        String messageId = UUID.randomUUID().toString();

        if (sender instanceof Player player) {
            AwaitedMessage awaited = new AwaitedMessage(messageId, target.uuid(), target.publicName(), message);
            awaitedMessages.put(player.getUniqueId(), awaited);
            plugin.getSpigotScheduler().runEntityLater(player, () -> {
                if (awaitedMessages.remove(player.getUniqueId(), awaited)) {
                    send(player, configuredMessage(
                            "MESSAGES.PLAYER_NOT_ONLINE", "PRIVATE-MESSAGE.PLAYER-NOT-ONLINE", "&cThat player is offline."));
                }
            }, REMOTE_ANSWER_TICKS);
            plugin.getCrossServerManager().sendNotice(target.uuid(), CrossServerManager.NOTICE_MESSAGE,
                    messageId, player.getUniqueId().toString(), player.getName(),
                    plugin.getHideManager().publicName(player), replyName(player), message,
                    Boolean.toString(bypassIgnore), Boolean.toString(bypassDisabled));
            return;
        }

        plugin.getCrossServerManager().sendNotice(target.uuid(), CrossServerManager.NOTICE_MESSAGE,
                messageId, "", "Console", "console", "", message, "true", Boolean.toString(bypassDisabled));
        send(sender, applyPlaceholders(sentFormat(), target.publicName(), message));
    }

    /** A message from another server for a player on this one. */
    void receiveRemote(Player target, List<String> fields) {
        String messageId = fields.get(0);
        UUID senderUuid = fields.get(1).isEmpty() ? null : UUID.fromString(fields.get(1));
        String senderName = fields.get(2);
        String senderPublicName = fields.get(3);
        String replyName = fields.get(4);
        String message = fields.get(5);
        RemoteResult result = judge(target, senderUuid, Boolean.parseBoolean(fields.get(6)), Boolean.parseBoolean(fields.get(7)));

        if (result == RemoteResult.DELIVERED) {
            deliverReceived(target, applyPlaceholders(receivedFormat(), senderPublicName, message),
                    replyName.isEmpty() ? null : replyName);
            playReceiveSound(target);
            if (senderUuid != null) {
                rememberReply(target.getUniqueId(), senderUuid);
            }
            if (plugin.getChatManager().isPrivateChatLoggingEnabled()) {
                plugin.getPlayerLogsManager().log(target.getUniqueId(), target.getName(), "messages",
                        "MSG_RECEIVED", "From " + senderName + ": " + message);
            }
        }
        if (senderUuid != null) {
            plugin.getCrossServerManager().sendNotice(
                    senderUuid, CrossServerManager.NOTICE_MESSAGE_RESULT, messageId, result.name());
        }
    }

    private RemoteResult judge(Player target, UUID senderUuid, boolean bypassIgnore, boolean bypassDisabled) {
        if (senderUuid != null) {
            if (!bypassIgnore && plugin.getIgnoreManager().isIgnoring(target.getUniqueId(), senderUuid)) {
                return RemoteResult.BLOCKED;
            }
            if (plugin.getFriendsManager() != null
                    && plugin.getFriendsManager().isMessageBlocked(senderUuid, target.getUniqueId())) {
                return RemoteResult.BLOCKED_FOLLOWER;
            }
        }
        if (bypassDisabled) {
            return RemoteResult.DELIVERED;
        }
        PlayerData data = plugin.getPlayerDataManager().get(target);
        if (senderUuid != null && data != null) {
            if (data.getPrivateMessagesChoice() == ThreeChoice.OFF) {
                return RemoteResult.DISABLED;
            }
            if (data.getPrivateMessagesChoice() == ThreeChoice.FRIENDS_FOLLOWED
                    && (plugin.getFriendsManager() == null
                    || !plugin.getFriendsManager().isFollowing(target.getUniqueId(), senderUuid))) {
                return RemoteResult.FRIENDS_ONLY;
            }
        }
        return targetPrivateMessagesEnabled(target) ? RemoteResult.DELIVERED : RemoteResult.DISABLED;
    }

    /** The other server's answer to a message sent from here. */
    void receiveRemoteResult(Player sender, List<String> fields) {
        AwaitedMessage awaited = awaitedMessages.get(sender.getUniqueId());
        if (awaited == null || !awaited.id().equals(fields.get(0))
                || !awaitedMessages.remove(sender.getUniqueId(), awaited)) {
            return;
        }
        String name = awaited.targetName();
        switch (RemoteResult.valueOf(fields.get(1))) {
            case DELIVERED -> {
                send(sender, applyPlaceholders(sentFormat(), name, awaited.message()));
                rememberReply(sender.getUniqueId(), awaited.target());
                if (plugin.getChatManager().isPrivateChatLoggingEnabled()) {
                    plugin.getPlayerLogsManager().log(sender.getUniqueId(), sender.getName(), "messages",
                            "MSG_SENT", "To " + ColorUtils.strip(name) + ": " + awaited.message());
                }
            }
            case BLOCKED -> send(sender, applyPlaceholders(configuredMessage(
                    "MESSAGES.TARGET_IGNORES_YOU", "IGNORE.MESSAGE-BLOCKED-SENDER", "&c%player% is ignoring you."), name, ""));
            case BLOCKED_FOLLOWER -> send(sender, LanguageManager.filledIn("&c{1} is ignoring you.", name));
            case DISABLED -> send(sender, applyPlaceholders(configuredMessage(
                    "MESSAGES.TARGET_DMS_OFF", null, "&c%player% does not take private messages."), name, ""));
            case FRIENDS_ONLY -> send(sender, applyPlaceholders(configuredMessage(
                    "MESSAGES.PMS_DISABLED_FRIENDS", null,
                    "&c%player% only accepts private messages from friends/followed."), name, ""));
        }
    }

    private void rememberReply(UUID player, UUID other) {
        replyTargets.put(player, other);
        if (plugin.getCrossServerManager() != null) {
            plugin.getCrossServerManager().rememberReplyTarget(player, other);
        }
    }

    /** Puts a conversation back for a player who arrived from another server. */
    void restoreReplyTarget(UUID player, UUID other) {
        replyTargets.putIfAbsent(player, other);
    }

    private String sentFormat() {
        return configuredMessage("MESSAGES.OUTGOING_FORMAT", "PRIVATE-MESSAGE.SENT", "&e(to &a%player%&e) %message%");
    }

    private String receivedFormat() {
        return configuredMessage("MESSAGES.INCOMING_FORMAT", "PRIVATE-MESSAGE.RECEIVED", "&e(from &a%player%&e) %message%");
    }

    public boolean sendPrivateMessage(CommandSender sender, Player target, String message) {
        if (sender == null || target == null || message == null || message.isBlank()) {
            return false;
        }

        // Both formats colour the whole line after the message goes into it, so the codes have to
        // come out here for anyone not allowed to colour their own text. reply() lands here too.
        message = TypedColorPolicy.apply(sender, message);

        String senderName = sender instanceof Player player ? player.getName() : "console";
        if (sender instanceof Player publicSender) {
            senderName = plugin.getHideManager().publicName(publicSender);
        }
        String targetName = plugin.getHideManager().publicName(target);

        if (sender instanceof Player player) {
            if (player.getUniqueId().equals(target.getUniqueId())) {
                send(sender, configuredMessage(
                        "MESSAGES.SELF_DM_BLOCKED",
                        "PRIVATE-MESSAGE.CANNOT-MESSAGE-SELF",
                        "&cMessage somebody other than yourself."
                ));
                return false;
            }

            if (plugin.getIgnoreManager().isIgnoring(target.getUniqueId(), player.getUniqueId())
                    && !plugin.getIgnoreManager().canBypassIgnore(sender)) {
                send(sender, applyPlaceholders(configuredMessage(
                        "MESSAGES.TARGET_IGNORES_YOU",
                        "IGNORE.MESSAGE-BLOCKED-SENDER",
                        "&c%player% is ignoring you."
                ), targetName, message));
                return false;
            }

            if (plugin.getFriendsManager() != null && plugin.getFriendsManager().isMessageBlocked(player.getUniqueId(), target.getUniqueId())) {
                send(sender, ColorUtils.colorize("&c%player% is ignoring you.").replace("%player%", targetName));
                return false;
            }

            PlayerData targetData = plugin.getPlayerDataManager().get(target);
            if (targetData != null && !PermissionUtils.has(sender, BYPASS_DISABLED_PERMISSION)) {
                com.bx.ultimateDonutSmp2.models.ThreeChoice choice = targetData.getPrivateMessagesChoice();
                if (choice == com.bx.ultimateDonutSmp2.models.ThreeChoice.OFF) {
                    send(sender, applyPlaceholders(configuredMessage(
                            "MESSAGES.TARGET_DMS_OFF",
                            null,
                            "&c%player% does not take private messages."
                    ), targetName, message));
                    return false;
                }
                if (choice == com.bx.ultimateDonutSmp2.models.ThreeChoice.FRIENDS_FOLLOWED) {
                    boolean followed = plugin.getFriendsManager() != null && plugin.getFriendsManager().isFollowing(target.getUniqueId(), player.getUniqueId());
                    if (!followed) {
                        send(sender, applyPlaceholders(configuredMessage(
                                "MESSAGES.PMS_DISABLED_FRIENDS",
                                null,
                                "&c%player% only accepts private messages from friends/followed."
                        ), targetName, message));
                        return false;
                    }
                }
            }
        }

        if (!targetPrivateMessagesEnabled(target) && !PermissionUtils.has(sender, BYPASS_DISABLED_PERMISSION)) {
            send(sender, applyPlaceholders(configuredMessage(
                    "MESSAGES.TARGET_DMS_OFF",
                    null,
                    "&c%player% does not take private messages."
            ), targetName, message));
            return false;
        }

        send(sender, applyPlaceholders(sentFormat(), targetName, message));
        String replyName = sender instanceof Player playerSender ? replyName(playerSender) : null;
        String from = senderName;
        String text = message;
        Viewer.run(target, () -> deliverReceived(target, applyPlaceholders(receivedFormat(), from, text), replyName));
        playReceiveSound(target);

        boolean logPrivateMessages = plugin.getChatManager().isPrivateChatLoggingEnabled();

        if (sender instanceof Player player) {
            rememberReply(player.getUniqueId(), target.getUniqueId());
            rememberReply(target.getUniqueId(), player.getUniqueId());

            if (!logPrivateMessages) {
                return true;
            }

            plugin.getPlayerLogsManager().log(
                    player.getUniqueId(),
                    player.getName(),
                    "messages",
                    "MSG_SENT",
                    "To " + target.getName() + ": " + message
            );
            plugin.getPlayerLogsManager().log(
                    target.getUniqueId(),
                    target.getName(),
                    "messages",
                    "MSG_RECEIVED",
                    "From " + player.getName() + ": " + message
            );
        } else if (logPrivateMessages) {
            plugin.getPlayerLogsManager().log(
                    target.getUniqueId(),
                    target.getName(),
                    "messages",
                    "MSG_RECEIVED",
                    "From Console: " + message
            );
        }
        return true;
    }

    public boolean reply(Player sender, String message) {
        if (sender == null || message == null || message.isBlank()) {
            return false;
        }

        UUID targetUuid = replyTargets.get(sender.getUniqueId());
        if (targetUuid == null) {
            sendNoConversation(sender);
            return true;
        }

        Player target = Bukkit.getPlayer(targetUuid);
        if (target == null || !target.isOnline()) {
            NetworkRoster.RemotePlayer remote = plugin.getCrossServerManager() == null
                    ? null
                    : plugin.getCrossServerManager().roster().byUuid(targetUuid);
            if (remote != null) {
                sendRemotePrivateMessage(sender, remote, message);
                return true;
            }
            replyTargets.remove(sender.getUniqueId());
            sendNoConversation(sender);
            return true;
        }

        sendPrivateMessage(sender, target, message);
        return true;
    }

    public void clearPlayer(UUID uuid) {
        if (uuid == null) {
            return;
        }

        replyTargets.remove(uuid);
        awaitedMessages.remove(uuid);
        // On a network they may only have changed servers. reply() finds out when it matters.
        if (plugin.getCrossServerManager() == null || !plugin.getCrossServerManager().isActive()) {
            replyTargets.entrySet().removeIf(entry -> uuid.equals(entry.getValue()));
        }
    }

    public void clear() {
        replyTargets.clear();
    }

    static String replySuggestCommand(String playerName) {
        if (playerName == null || playerName.isBlank()) {
            return "";
        }
        return "/msg " + playerName + " ";
    }

    private void deliverReceived(Player target, String received, String replyName) {
        String command = replySuggestCommand(replyName);
        if (command.isEmpty()) {
            target.sendMessage(ColorUtils.toComponent(received, target));
            return;
        }
        TextComponent component = ColorUtils.toBaseComponent(received, target);
        component.setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command));
        component.setHoverEvent(new HoverEvent(
                HoverEvent.Action.SHOW_TEXT,
                ColorUtils.toBaseComponents(clickToReplyHover(), target)
        ));
        target.spigot().sendMessage(component);
    }

    private String clickToReplyHover() {
        String fallback = "&7Click to reply";
        if (plugin.getLanguageManager() == null) {
            return fallback;
        }
        return plugin.getLanguageManager().text("MESSAGES.CLICK_TO_REPLY", null, fallback);
    }

    private String replyName(Player sender) {
        if (plugin.getHideManager() != null) {
            return plugin.getHideManager().plainPublicName(sender);
        }
        return sender.getName();
    }

    private void playReceiveSound(Player target) {
        if (plugin.getConfigManager() == null) {
            return;
        }
        SoundUtils.play(
                plugin,
                target,
                plugin.getConfigManager().getSound("PRIVATE_MESSAGE.RECEIVED"),
                PlayerSettingUtils.SoundChannel.NOTIFICATION
        );
    }

    private String applyPlaceholders(String format, String playerName, String message) {
        return format
                .replace("%player%", playerName)
                .replace("{player}", playerName)
                .replace("%message%", message)
                .replace("{message}", message);
    }

    private void send(CommandSender sender, String message) {
        if (sender instanceof Player player) {
            player.sendMessage(ColorUtils.toComponent(message, player));
            return;
        }
        sender.sendMessage(ColorUtils.colorize(message));
    }

    private boolean targetPrivateMessagesEnabled(Player target) {
        PlayerData data = plugin.getPlayerDataManager().get(target);
        if (data == null) {
            data = plugin.getPlayerDataManager().loadOrCreate(target);
        }
        return data == null || data.isPrivateMessagesEnabled();
    }

    private void sendNoConversation(Player sender) {
        sender.sendMessage(ColorUtils.toComponent(configuredMessage(
                "MESSAGES.NOBODY_TO_REPLY",
                "PRIVATE-MESSAGE.NO-REPLY-TARGET",
                "&cThere is nobody to reply to, or they went offline."
        ), sender));
    }

    private String configuredMessage(String path, String fallbackPath, String fallback) {
        String value = plugin.getConfigManager().getMessages().getString(path);
        if (value != null) {
            return value;
        }
        if (fallbackPath != null) {
            value = plugin.getConfigManager().getMessages().getString(fallbackPath);
            if (value != null) {
                return value;
            }
        }
        return fallback;
    }
}
