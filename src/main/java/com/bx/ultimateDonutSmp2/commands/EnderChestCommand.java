package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class EnderChestCommand implements CommandExecutor {

    private static final String ADMIN_PERMISSION = "ultimatedonutsmp2.admin.enderchest";

    private final UltimateDonutSmp2 plugin;

    public EnderChestCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!PermissionUtils.has(sender, ADMIN_PERMISSION)) {
                sender.sendMessage(ColorUtils.toComponent(
                        plugin.getEnderChestManager().getMessage("NO-PERMISSION", "&cYou are not allowed to do that.")
                ));
                return true;
            }

            plugin.getConfigManager().reloadEnderChest();
            plugin.getEnderChestManager().reload();
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getEnderChestManager().getMessage("RELOAD-SUCCESS", "&aEnder chest config reloaded.")
            ));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player only.");
            return true;
        }

        if (!plugin.getEnderChestManager().isEnabled()) {
            player.sendMessage(ColorUtils.toComponent(
                    plugin.getEnderChestManager().getMessage(
                            "FEATURE-DISABLED",
                            "&cThe ender chest 6 rows system is disabled."
                    )
            ));
            return true;
        }

        if (!plugin.getEnderChestManager().isCommandAllowed()) {
            player.sendMessage(ColorUtils.toComponent(
                    plugin.getEnderChestManager().getMessage(
                            "COMMAND-DISABLED",
                            "&cThe /enderchest command is disabled."
                    )
            ));
            return true;
        }

        if (plugin.getEnderChestManager().commandRequiresPermission()
                && !PermissionUtils.has(player, plugin.getEnderChestManager().getCommandPermission())) {
            player.sendMessage(ColorUtils.toComponent(
                    plugin.getEnderChestManager().getMessage("NO-PERMISSION", "&cYou are not allowed to do that.")
            ));
            return true;
        }

        plugin.getEnderChestManager().open(player);
        return true;
    }
}
