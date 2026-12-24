package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.hooks.LuckPermsRanks;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Tells players how long the rank they bought still lasts. LuckPerms knows that. */
public class SubscriptionCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public SubscriptionCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player only.");
            return true;
        }
        List<LuckPermsRanks.TemporaryRank> ranks = plugin.getServer().getPluginManager().isPluginEnabled("LuckPerms")
                ? LuckPermsRanks.of(player.getUniqueId())
                : List.of();
        if (ranks.isEmpty()) {
            PlayerSettingUtils.answer(plugin, player, plugin.getConfigManager().getMessageOrDefault(
                    "SUBSCRIPTION.NONE", "&cYou have no rank that runs out."));
            return true;
        }
        for (LuckPermsRanks.TemporaryRank rank : ranks) {
            PlayerSettingUtils.answer(plugin, player, plugin.getConfigManager().getMessageOrDefault(
                    "SUBSCRIPTION.RANK", "&7Your rank &f{rank} &7lasts another &f{time}&7.",
                    "{rank}", rank.name(),
                    "{time}", NumberUtils.formatTimeLong(
                            Math.max(0L, Duration.between(Instant.now(), rank.endsAt()).toSeconds()))));
        }
        return true;
    }
}
