package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.menus.StatsMenu;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class StatsCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public StatsCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length > 1) {
            sender.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn("&cUsage: /{1} [player]", label)));
            return true;
        }

        UUID targetUuid;
        String targetName;

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn("&cUsage: /{1} <player>", label)));
                return true;
            }
            if (plugin.getDialogManager() == null || !plugin.getDialogManager().openStats(player)) {
                plugin.getChestDialogs().openStats(player);
            }
            return true;
        } else {
            Player online = plugin.getHideManager().findOnlinePlayer(sender, args[0]);
            if (online != null) {
                targetUuid = online.getUniqueId();
                targetName = plugin.getHideManager().publicName(online);
            } else {
                targetUuid = plugin.getHideManager().findKnownPlayerUuid(sender, args[0]);
                if (targetUuid == null) {
                    sender.sendMessage(ColorUtils.toComponent("&cNo player with that name was found."));
                    return true;
                }
                OfflinePlayer offline = Bukkit.getOfflinePlayer(targetUuid);
                String lastKnown = plugin.getDatabaseManager().getLastKnownUsername(targetUuid);
                String fallback = lastKnown == null || lastKnown.isBlank()
                        ? (offline.getName() == null ? args[0] : offline.getName())
                        : lastKnown;
                targetName = plugin.getHideManager().publicName(targetUuid, fallback);
            }
        }

        if (sender instanceof Player player) {
            if (plugin.getDialogManager() != null && plugin.getDialogManager().openStats(player, targetName)) {
                return true;
            }
            new StatsMenu(plugin, targetUuid, targetName).open(player);
        } else {
            PlayerData data = plugin.getPlayerDataManager().get(targetUuid);
            if (data == null) data = plugin.getDatabaseManager().loadPlayer(targetUuid);
            if (data == null) {
                sender.sendMessage(ColorUtils.toComponent("&cNo player with that name was found."));
                return true;
            }
            sender.sendMessage(ColorUtils.toComponent("&7&m------------------"));
            sender.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn("&b{1}&7's Stats:", targetName)));
            sender.sendMessage(ColorUtils.toComponent("Money: " + plugin.getCurrencyManager().formatMoneyCompact(data.getMoney())));
            sender.sendMessage(ColorUtils.toComponent("Shards: " + plugin.getCurrencyManager().formatShardsCompact(data.getShards())));
            sender.sendMessage(ColorUtils.toComponent("Kills: " + data.getKills()));
            sender.sendMessage(ColorUtils.toComponent("Deaths: " + data.getDeaths()));
            sender.sendMessage(ColorUtils.toComponent("&7&m------------------"));
        }

        return true;
    }
}
