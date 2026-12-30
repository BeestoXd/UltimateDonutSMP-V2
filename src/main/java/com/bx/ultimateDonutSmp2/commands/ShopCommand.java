package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.ShopManager;
import com.bx.ultimateDonutSmp2.menus.QuickBuyMenu;
import com.bx.ultimateDonutSmp2.menus.QuickBuySounds;
import com.bx.ultimateDonutSmp2.menus.ShardShopMenu;
import com.bx.ultimateDonutSmp2.menus.ShopMenu;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PermissionUtils;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class ShopCommand implements CommandExecutor {

    private static final String ADMIN_PERMISSION = "ultimatedonutsmp2.admin.shop";

    private final UltimateDonutSmp2 plugin;

    public ShopCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && command.getName().equalsIgnoreCase("shop")) {
            String sub = args[0].toLowerCase(java.util.Locale.ROOT);
            switch (sub) {
                case "reload" -> {
                    return reload(sender);
                }
                case "additem", "addhand" -> {
                    return handleAddItem(sender, args);
                }
                case "addpage", "addcategory" -> {
                    return handleAddPage(sender, args);
                }
                case "setsize" -> {
                    return handleSetSize(sender, args);
                }
                case "addcommand", "addcmd" -> {
                    return handleAddCommand(sender, args);
                }
                default -> {
                    // Fall through to player-only commands below.
                }
            }
        } else if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            return reload(sender);
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.colorize(text(
                    "SHOP-GUI.MESSAGES.PLAYER-ONLY",
                    "&cOnly players can use this command."
            )));
            return true;
        }

        if (command.getName().equalsIgnoreCase("shardshop")) {
            ShardShopMenu.openShop(plugin, player);
            return true;
        }

        if (command.getName().equalsIgnoreCase("quickbuy")) {
            QuickBuySounds.play(player, plugin, QuickBuySounds.OPEN);
            new QuickBuyMenu(plugin).open(player);
            return true;
        }

        if (args.length == 0) {
            boolean quickBuyEnabled = plugin.getConfigManager().getShop().getBoolean("QUICK-BUY.ENABLED", true);
            if (quickBuyEnabled) {
                QuickBuySounds.play(player, plugin, QuickBuySounds.OPEN);
                new QuickBuyMenu(plugin).open(player);
            } else {
                new ShopMenu(plugin).open(player);
            }
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("legacy")) {
            new ShopMenu(plugin).open(player);
            return true;
        }

        if (PermissionUtils.has(sender, ADMIN_PERMISSION)) {
            player.sendMessage(ColorUtils.toComponent(
                    "&cUsage: /shop [legacy|reload|additem|addpage|setsize|addcommand]"
            ));
        } else {
            player.sendMessage(ColorUtils.toComponent(text(
                    "SHOP-GUI.MESSAGES.USAGE",
                    "&cUsage: /shop [legacy]"
            )));
        }
        return true;
    }

    private boolean handleAddItem(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) {
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.colorize(text(
                    "SHOP-GUI.MESSAGES.PLAYER-ONLY",
                    "&cOnly players can use this command."
            )));
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage(ColorUtils.toComponent(
                    "&cUsage: /shop additem <category> <price> [slot|auto] [page] [MONEY|SHARD]"
            ));
            return true;
        }

        String category = args[1];
        double price;
        try {
            price = Double.parseDouble(args[2]);
        } catch (NumberFormatException ignored) {
            sender.sendMessage(ColorUtils.toComponent("&cPrice must be a valid number."));
            return true;
        }

        Integer slot = null;
        Integer page = null;
        ShopManager.Currency currency = null;

        for (int index = 3; index < args.length; index++) {
            String token = args[index];
            if (token.equalsIgnoreCase("MONEY")) {
                currency = ShopManager.Currency.MONEY;
            } else if (token.equalsIgnoreCase("SHARD") || token.equalsIgnoreCase("SHARDS")) {
                currency = ShopManager.Currency.SHARD;
            } else if (token.equalsIgnoreCase("auto") && slot == null) {
                // Leave slot null for automatic slot selection.
            } else {
                Integer parsed = parseInt(token);
                if (parsed == null) {
                    sender.sendMessage(ColorUtils.toComponent(
                            "&cUnknown argument &f" + token + "&c. Usage: /shop additem <category> <price> [slot|auto] [page] [MONEY|SHARD]"
                    ));
                    return true;
                }
                if (slot == null && index == 3) {
                    slot = parsed;
                } else if (page == null) {
                    page = parsed;
                } else {
                    sender.sendMessage(ColorUtils.toComponent(
                            "&cToo many numeric arguments. Usage: /shop additem <category> <price> [slot|auto] [page] [MONEY|SHARD]"
                    ));
                    return true;
                }
            }
        }

        if (page != null && page < 1) {
            sender.sendMessage(ColorUtils.toComponent("&cPage must be 1 or higher."));
            return true;
        }

        ShopManager.ShopEditResult result = plugin.getShopManager()
                .addHandItemToShop(player, category, price, slot, page, currency);
        sender.sendMessage(ColorUtils.toComponent(result.message()));
        return true;
    }

    private boolean handleAddPage(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) {
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ColorUtils.toComponent(
                    "&cUsage: /shop addpage <name> [size] [slot] [hubPage]"
            ));
            return true;
        }

        String name = args[1];
        int size = 27;
        Integer slot = null;
        Integer hubPage = null;

        if (args.length >= 3) {
            Integer parsedSize = parseInt(args[2]);
            if (parsedSize == null) {
                sender.sendMessage(ColorUtils.toComponent("&cGUI size must be 9, 18, 27, 36, 45, or 54."));
                return true;
            }
            size = parsedSize;
        }
        if (args.length >= 4 && !args[3].equalsIgnoreCase("auto")) {
            slot = parseInt(args[3]);
            if (slot == null) {
                sender.sendMessage(ColorUtils.toComponent("&cSlot must be a whole number or 'auto'."));
                return true;
            }
        }
        if (args.length >= 5) {
            hubPage = parseInt(args[4]);
            if (hubPage == null || hubPage < 1) {
                sender.sendMessage(ColorUtils.toComponent("&cPage must be 1 or higher."));
                return true;
            }
        }

        Material iconMaterial = Material.CHEST;
        String iconName = null;
        if (sender instanceof Player player) {
            ItemStack held = player.getInventory().getItemInMainHand();
            if (held != null && !held.getType().isAir()) {
                iconMaterial = held.getType();
                ItemMeta meta = held.getItemMeta();
                if (meta != null && meta.hasDisplayName()) {
                    iconName = meta.getDisplayName();
                }
            }
        }

        ShopManager.ShopEditResult result = plugin.getShopManager()
                .addShopPage(name, size, slot, hubPage, iconMaterial, iconName);
        sender.sendMessage(ColorUtils.toComponent(result.message()));
        return true;
    }

    private boolean handleSetSize(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) {
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage(ColorUtils.toComponent(
                    "&cUsage: /shop setsize <hub|category> <9|18|27|36|45|54>"
            ));
            return true;
        }
        Integer size = parseInt(args[2]);
        if (size == null) {
            sender.sendMessage(ColorUtils.toComponent("&cGUI size must be 9, 18, 27, 36, 45, or 54."));
            return true;
        }
        ShopManager.ShopEditResult result = plugin.getShopManager().setShopGuiSize(args[1], size);
        sender.sendMessage(ColorUtils.toComponent(result.message()));
        return true;
    }

    private boolean handleAddCommand(CommandSender sender, String[] args) {
        if (!requireAdmin(sender)) {
            return true;
        }
        if (args.length < 4) {
            sender.sendMessage(ColorUtils.toComponent(
                    "&cUsage: /shop addcommand <category> <itemKey> <command...>"
            ));
            return true;
        }
        String rawCommand = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        ShopManager.ShopEditResult result = plugin.getShopManager().addCommandToItem(args[1], args[2], rawCommand);
        sender.sendMessage(ColorUtils.toComponent(result.message()));
        return true;
    }

    private boolean reload(CommandSender sender) {
        if (!requireAdmin(sender)) {
            return true;
        }

        plugin.getConfigManager().reloadShop();
        plugin.getConfigManager().reloadMenus();
        plugin.getConfigManager().reloadSounds();
        plugin.getShopManager().reload();
        sender.sendMessage(ColorUtils.colorize(text(
                "SHOP-GUI.MESSAGES.RELOADED",
                "&aShop configuration reloaded."
        )));
        return true;
    }

    private boolean requireAdmin(CommandSender sender) {
        if (PermissionUtils.has(sender, ADMIN_PERMISSION)) {
            return true;
        }
        sender.sendMessage(ColorUtils.colorize(text(
                "SHOP-GUI.MESSAGES.NO-RELOAD-PERMISSION",
                "&cYou do not have permission to manage shop settings."
        )));
        return false;
    }

    private static Integer parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String text(String path, String fallback) {
        return plugin.getConfigManager().getShop().getString(path, fallback);
    }
}
