package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.NetworkRoster;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class ReportCommand implements TabExecutor {

    private static final String PERMISSION = "ultimatedonutsmp2.report";

    private final UltimateDonutSmp2 plugin;

    public ReportCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player reporter)) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                    "REPORT.PLAYER_ONLY",
                    "&cOnly players can use report."
            )));
            return true;
        }

        if (!PermissionUtils.has(reporter, PERMISSION)) {
            Viewer.run(reporter, () -> reporter.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                    "REPORT.NO_PERMISSION",
                    "&cYou do not have permission to report players."
            ))));
            return true;
        }

        if (args.length < 2) {
            Viewer.run(reporter, () -> reporter.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                    "REPORT.USAGE",
                    "&cUsage: /report <player> <reason>"
            ))));
            return true;
        }

        Player reported = plugin.getHideManager().findOnlinePlayer(reporter, args[0]);

        NetworkRoster.RemotePlayer remote = reported != null || plugin.getCrossServerManager() == null
                ? null
                : plugin.getCrossServerManager().findRemotePlayer(reporter, args[0]);
        if (remote != null) {
            plugin.getNetworkStaffAlertManager().sendReport(reporter, remote.uuid(), remote.name(), joinArgs(args, 1));
            return true;
        }
        if (reported == null) {
            Viewer.run(reporter, () -> reporter.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                    "REPORT.PLAYER_NOT_FOUND",
                    "&cNo player with that name was found."
            ))));
            return true;
        }

        plugin.getNetworkStaffAlertManager().sendReport(reporter, reported, joinArgs(args, 1));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !PermissionUtils.has(sender, PERMISSION)) {
            return List.of();
        }

        String input = args[0].toLowerCase();
        List<String> suggestions = new ArrayList<>();
        for (String name : plugin.getHideManager().onlineNames(sender)) {
            Player player = plugin.getHideManager().findOnlinePlayer(sender, name);
            if (player == null
                    || sender instanceof Player reporter && reporter.getUniqueId().equals(player.getUniqueId())) {
                continue;
            }
            if (name.toLowerCase().startsWith(input)) {
                suggestions.add(name);
            }
        }
        if (plugin.getCrossServerManager() != null) {
            for (String name : plugin.getCrossServerManager().remoteNames(sender)) {
                if (name.toLowerCase().startsWith(input)) {
                    suggestions.add(name);
                }
            }
        }
        return suggestions;
    }

    private String joinArgs(String[] args, int startIndex) {
        StringBuilder builder = new StringBuilder();
        for (int i = startIndex; i < args.length; i++) {
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(args[i]);
        }
        return builder.toString();
    }
}
