package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PingCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public PingCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 1) {
            sender.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn("&cUsage: /{1} [player]", label)));
            return true;
        }

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn("&cUsage: /{1} <player>", label)));
                return true;
            }

            PlayerSettingUtils.answer(plugin, player, plugin.getConfigManager().getMessageOrDefault(
                    "PING.SELF",
                    "&7Ping: &b%ping%ms",
                    "%ping%",
                    String.valueOf(plugin.getPingManager().getPing(player))
            ));
            return true;
        }

        Player target = plugin.getHideManager().findOnlinePlayer(sender, args[0]);
        if (target == null) {
            sender.sendMessage(ColorUtils.toComponent("&cThat player is offline."));
            return true;
        }

        sender.sendMessage(ColorUtils.toComponent(
                plugin.getConfigManager().getMessageOrDefault(
                        "PING.OTHER",
                        "&7Ping of &e%player%&7: &b%ping%ms",
                        "%player%",
                        plugin.getHideManager().publicName(target),
                        "%ping%",
                        String.valueOf(plugin.getPingManager().getPing(target))
                )
        ));
        return true;
    }

}
