package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class BalanceCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public BalanceCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Player only."); return true; }

        if (args.length == 0) {
            double balance = plugin.getEconomyManager().getBalance(player);
            String msg = plugin.getConfigManager().getMessage("BALANCE.OWN-MONEY",
                    "{amount}", compactAmount(balance),
                    "{amount_full}", fullAmount(balance),
                    "{money}", plugin.getCurrencyManager().formatMoneyCompact(balance),
                    "{money_full}", fullMoney(balance));
            PlayerSettingUtils.answer(plugin, player, msg);
        } else {
            var account = plugin.getEconomyManager().resolveAccount(args[0]);
            if (account == null) {
                player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("BALANCE.ADMIN.PLAYER-NOT-FOUND")));
                return true;
            }
            double balance = plugin.getEconomyManager().getBalance(account.uuid());
            String msg = plugin.getConfigManager().getMessage("BALANCE.TARGET-MONEY",
                    "{player}", account.displayName(),
                    "{amount}", compactAmount(balance),
                    "{amount_full}", fullAmount(balance),
                    "{money}", plugin.getCurrencyManager().formatMoneyCompact(balance),
                    "{money_full}", fullMoney(balance));
            PlayerSettingUtils.answer(plugin, player, msg);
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
