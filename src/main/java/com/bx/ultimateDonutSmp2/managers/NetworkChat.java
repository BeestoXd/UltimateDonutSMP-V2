package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.chat.ComponentSerializer;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.UUID;

/**
 * Public chat shared between the servers of a network, for those that turn it on (#398).
 *
 * <p>A line is formatted, filtered and checked for mutes where it was typed. The servers that receive it
 * only decide which of their own players get to see it.
 */
public final class NetworkChat {

    record Line(UUID sender, String serverId, String json) {
    }

    private final UltimateDonutSmp2 plugin;

    NetworkChat(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    /** Shows a line on the other servers that was just shown here. */
    public void share(UUID sender, BaseComponent... line) {
        if (isEnabled()) {
            CrossServerManager crossServer = plugin.getCrossServerManager();
            crossServer.tellServers(CrossServerManager.TYPE_CHAT,
                    format(new Line(sender, crossServer.serverId(), ComponentSerializer.toString(line))));
        }
    }

    void receive(String argument) {
        if (!isEnabled() || plugin.getChatManager().isGlobalChatMuted()) {
            return;
        }
        Line line = parse(argument);
        if (line == null) {
            return;
        }
        BaseComponent[] message;
        try {
            message = ComponentSerializer.parse(line.json());
        } catch (RuntimeException malformed) {
            plugin.getLogger().warning("Ignored an unreadable chat line from another server.");
            return;
        }
        TextComponent shown = ColorUtils.toBaseComponent(config()
                .getString("CHAT.NETWORK-CHAT.PREFIX", "&8[&7%server%&8] ")
                .replace("%server%", plugin.getNetworkStatusManager().resolveDisplayName(line.serverId())));
        for (BaseComponent part : message) {
            shown.addExtra(part);
        }
        plugin.getSpigotScheduler().forEachOnlinePlayer(player -> {
            if (PlayerSettingUtils.notificationEnabled(
                    plugin, player, PlayerSettingUtils.NotificationChannel.PUBLIC_CHAT)
                    && !plugin.getIgnoreManager().isIgnoring(player.getUniqueId(), line.sender())) {
                player.spigot().sendMessage(shown);
            }
        });
    }

    private boolean isEnabled() {
        return plugin.getCrossServerManager().isActive() && config().getBoolean("CHAT.NETWORK-CHAT.ENABLED", false);
    }

    private FileConfiguration config() {
        return plugin.getConfigManager().getConfig();
    }

    static String format(Line line) {
        return line.sender() + "," + NetworkRoster.encode(line.serverId()) + "," + NetworkRoster.encode(line.json());
    }

    static Line parse(String argument) {
        String[] parts = argument.split(",", 3);
        try {
            return new Line(UUID.fromString(parts[0]), NetworkRoster.decode(parts[1]), NetworkRoster.decode(parts[2]));
        } catch (RuntimeException malformed) {
            return null;
        }
    }
}
