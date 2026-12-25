package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.menus.SellAllConfirmMenu;
import com.bx.ultimateDonutSmp2.menus.SellHistoryMenu;
import com.bx.ultimateDonutSmp2.menus.SellMenu;
import com.bx.ultimateDonutSmp2.menus.SellProgressMenu;
import com.bx.ultimateDonutSmp2.menus.SellShulkersConfirmMenu;
import com.bx.ultimateDonutSmp2.menus.SellStatsAdminMenu;
import com.bx.ultimateDonutSmp2.models.SellCategory;
import com.bx.ultimateDonutSmp2.utils.CommandLabelUtils;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SellCommand implements CommandExecutor, TabCompleter {

    private final UltimateDonutSmp2 plugin;

    public SellCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Player only."); return true; }

        String sub = CommandLabelUtils.normalizeLabel(label, command);

        if (sub.equals("topsell") || sub.equals("sellstats")) {
            return new SellStatsCommand(plugin).onCommand(sender, command, label, args);
        }

        if (args.length > 0 && (args[0].equalsIgnoreCase("admin") || args[0].equalsIgnoreCase("stats") || args[0].equalsIgnoreCase("top"))) {
            return new SellStatsCommand(plugin).onCommand(sender, command, label, args);
        }

        switch (sub) {
            case "sell" -> new SellMenu(plugin).open(player);
            case "sellmulti", "sellmultiplier", "sellprogress" -> {
                if (!plugin.getShopManager().isSellMultiplierEnabled()) {
                    player.sendMessage(ColorUtils.toComponent("&cSell multipliers are currently disabled."));
                    return true;
                }
                SellCategory category = SellCategory.CROPS;
                if (args.length > 0) {
                    category = SellCategory.fromConfigKey(args[0]).orElse(SellCategory.CROPS);
                }
                new SellProgressMenu(plugin, category).open(player);
            }
            case "sellhand"    -> {
                int amount = Integer.MAX_VALUE;
                if (args.length > 0) {
                    try {
                        amount = Math.toIntExact(NumberUtils.parseLong(args[0]));
                    } catch (NumberFormatException | ArithmeticException invalid) {
                        amount = 0;
                    }
                    if (amount <= 0) {
                        player.sendMessage(ColorUtils.toComponent("&cUsage: /sellhand [amount]"));
                        return true;
                    }
                }
                List<ItemStack> boxes = plugin.getShopManager().heldShulkersToAskAbout(player);
                if (!boxes.isEmpty()) {
                    new SellShulkersConfirmMenu(plugin, boxes).open(player);
                    return true;
                }
                double total = plugin.getShopManager().sellHand(player, amount);
                if (total <= 0) player.sendMessage(ColorUtils.toComponent(
                        plugin.getConfigManager().getMessage("WORTH.NOTHING-TO-SELL")));
            }
            case "sellall"     -> new SellAllConfirmMenu(plugin).open(player);
            case "sellhistory" -> {
                if (args.length > 0 && args[0].equalsIgnoreCase("admin")) {
                    new SellStatsAdminMenu(plugin).open(player);
                } else {
                    new SellHistoryMenu(plugin).open(player);
                }
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && (alias.equalsIgnoreCase("sellmulti") || alias.equalsIgnoreCase("sellmultiplier") || alias.equalsIgnoreCase("sellprogress"))) {
            List<String> completions = new ArrayList<>();
            String input = args[0].toLowerCase();
            for (SellCategory category : SellCategory.values()) {
                if (category.name().toLowerCase().startsWith(input) || category.getConfigKey().toLowerCase().startsWith(input)) {
                    completions.add(category.getConfigKey().toLowerCase());
                }
            }
            return completions;
        }
        return Collections.emptyList();
    }
}

