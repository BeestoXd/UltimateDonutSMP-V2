package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.managers.LeaderboardManager;
import com.bx.ultimateDonutSmp2.menus.LeaderboardMenu;
import com.bx.ultimateDonutSmp2.menus.LeaderboardTypeMenu;
import com.bx.ultimateDonutSmp2.utils.CommandLabelUtils;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.stream.Collectors;

public class LeaderboardCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public LeaderboardCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Player only."); return true; }
        if (!plugin.getConfigManager().isCommandEnabled("LEADERBOARDS")) {
            player.sendMessage(ColorUtils.toComponent("&cLeaderboards are currently disabled."));
            return true;
        }

        if (args.length == 0 && CommandLabelUtils.normalizeLabel(label, cmd).equals("baltop")) {
            if (plugin.getDialogManager() != null && plugin.getDialogManager().openRichestPlayers(player)) {
                return true;
            }
            new LeaderboardTypeMenu(plugin, LeaderboardManager.LeaderboardType.MONEY).open(player);
            return true;
        }

        if (args.length == 0) {
            if (plugin.getDialogManager() != null && plugin.getDialogManager().openLeaderboards(player)) {
                return true;
            }
            new LeaderboardMenu(plugin).open(player);
            return true;
        }

        var type = plugin.getLeaderboardManager().parseType(args[0]).orElse(null);
        if (type == null) {
            String available = plugin.getLeaderboardManager().getTypes().stream()
                    .map(leaderboardType -> leaderboardType.getConfigKey())
                    .collect(Collectors.joining(", "));
            player.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn(
                    "&cInvalid leaderboard type. &7Available: &f{1}",
                    available)));
            return true;
        }

        new LeaderboardTypeMenu(plugin, type).open(player);
        return true;
    }
}
