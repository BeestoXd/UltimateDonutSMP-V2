package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.menus.PayConfirmMenu;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.PaymentUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ShardPayCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public ShardPayCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        // Only claim the whole shards feature is off when it is. COMMAND-TOGGLES.SHARDPAY ships false while
        // shards themselves stay on, and the old message said "the shards feature" was disabled (#316).
        if (plugin.getFeatureManager() != null
                && !plugin.getFeatureManager().isEnabled(com.bx.ultimateDonutSmp2.managers.FeatureManager.Feature.SHARDS)) {
            plugin.getFeatureManager().sendDisabledMessage(sender, com.bx.ultimateDonutSmp2.managers.FeatureManager.Feature.SHARDS, label);
            return true;
        }
        if (!plugin.getConfigManager().isCommandEnabled("SHARDPAY")) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                    "SHARDS.SHARDPAY-DISABLED", "&cThe /shardpay command is currently disabled.")));
            return true;
        }
        if (!(sender instanceof Player player)) { sender.sendMessage("Player only."); return true; }
        if (args.length < 2) { player.sendMessage(ColorUtils.toComponent("&cUsage: /shardpay <player> <amount>")); return true; }

        if (args[0].equalsIgnoreCase(player.getName())) {
            player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("SHARD_PAY.SELF-PAY-BLOCKED")));
            return true;
        }
        long amount;
        try { amount = NumberUtils.parseLong(args[1]); }
        catch (NumberFormatException e) {
            player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("SHARD_PAY.BAD-AMOUNT")));
            return true;
        }
        if (amount <= 0) {
            player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("SHARD_PAY.AMOUNT-TOO-LOW")));
            return true;
        }
        if (!PaymentUtils.canFindRecipient(plugin, player, args[0])) {
            player.sendMessage(ColorUtils.toComponent("&cThat player is offline."));
            return true;
        }
        PlayerData senderData = plugin.getPlayerDataManager().get(player);
        if (senderData != null && senderData.isPayConfirmMenuEnabled()) {
            new PayConfirmMenu(plugin, args[0], amount).open(player);
            return true;
        }

        PaymentUtils.transferShards(plugin, player, args[0], amount);
        return true;
    }
}
