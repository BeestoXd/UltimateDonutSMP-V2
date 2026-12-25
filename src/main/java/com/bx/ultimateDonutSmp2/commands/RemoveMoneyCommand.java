package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.models.EconomyReason;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class RemoveMoneyCommand implements CommandExecutor {

    private static final String PERMISSION = "ultimatedonutsmp2.admin.removemoney";

    private final UltimateDonutSmp2 plugin;

    public RemoveMoneyCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!PermissionUtils.has(sender, PERMISSION)) {
            sender.sendMessage(ColorUtils.toComponent("&cNo permission."));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ColorUtils.toComponent("&cUsage: /removemoney <player> <amount>"));
            return true;
        }

        double amount;
        try {
            amount = NumberUtils.parse(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("BALANCE.ADMIN.BAD-AMOUNT")));
            return true;
        }

        if (amount <= 0D) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("BALANCE.ADMIN.AMOUNT-TOO-LOW")));
            return true;
        }

        var account = plugin.getEconomyManager().resolveAccount(args[0]);
        if (account == null) {
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("BALANCE.ADMIN.PLAYER-NOT-FOUND")));
            return true;
        }

        var result = plugin.getEconomyManager().withdraw(account, amount, EconomyReason.ADMIN_REMOVE);
        if (!result.success()) {
            String key = result.insufficientFunds()
                    ? "BALANCE.ADMIN.TARGET-NOT-ENOUGH-MONEY"
                    : "BALANCE.ADMIN.PLAYER-NOT-FOUND";
            sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage(
                    key,
                    "{player}", result.displayName(),
                    "{balance}", compactAmount(result.beforeBalance()),
                    "{balance_full}", fullAmount(result.beforeBalance()),
                    "{balance_money}", plugin.getCurrencyManager().formatMoneyCompact(result.beforeBalance()),
                    "{balance_money_full}", fullMoney(result.beforeBalance())
            )));
            return true;
        }

        sender.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage(
                "BALANCE.ADMIN.REMOVE-MONEY-SUCCESS",
                "{player}", result.displayName(),
                "{amount}", compactAmount(result.amount()),
                "{amount_full}", fullAmount(result.amount()),
                "{money}", plugin.getCurrencyManager().formatMoneyCompact(result.amount()),
                "{money_full}", fullMoney(result.amount()),
                "{balance}", compactAmount(result.afterBalance()),
                "{balance_full}", fullAmount(result.afterBalance()),
                "{balance_money}", plugin.getCurrencyManager().formatMoneyCompact(result.afterBalance()),
                "{balance_money_full}", fullMoney(result.afterBalance())
        )));

        Player targetPlayer = Bukkit.getPlayer(result.targetUuid());
        if (targetPlayer != null && !targetPlayer.equals(sender)) {
            Viewer.run(targetPlayer, () -> targetPlayer.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage(
                    "BALANCE.ADMIN.REMOVE-MONEY-RECEIVED",
                    "{admin}", sender.getName(),
                    "{amount}", compactAmount(result.amount()),
                    "{amount_full}", fullAmount(result.amount()),
                    "{money}", plugin.getCurrencyManager().formatMoneyCompact(result.amount()),
                    "{money_full}", fullMoney(result.amount()),
                    "{balance}", compactAmount(result.afterBalance()),
                    "{balance_full}", fullAmount(result.afterBalance()),
                    "{balance_money}", plugin.getCurrencyManager().formatMoneyCompact(result.afterBalance()),
                    "{balance_money_full}", fullMoney(result.afterBalance())
            ))));
        }

        return true;
    }

    private String compactAmount(double amount) {
        return plugin.getCurrencyManager().formatCompactAmount(CurrencyManager.CurrencyType.MONEY, amount);
    }

    private String fullAmount(double amount) {
        return plugin.getCurrencyManager().formatAmount(CurrencyManager.CurrencyType.MONEY, amount);
    }

    private String fullMoney(double amount) {
        return plugin.getCurrencyManager().format(CurrencyManager.CurrencyType.MONEY, amount, false);
    }
}
