package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.menus.ConfirmKillMenu;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class KillCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public KillCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // The plugin owns the name, so "kill @e[type=item]" from the console, a command block or an
        // operator ends up here as well and belongs to the command of the game.
        if (!(sender instanceof Player player) || args.length > 0 && sender.hasPermission("minecraft.command.kill")) {
            Bukkit.dispatchCommand(sender, ("minecraft:kill " + String.join(" ", args)).trim());
            return true;
        }

        if (plugin.getCombatManager().isInCombat(player.getUniqueId())) {
            player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getConfig()
                    .getString("COMBAT-TAG.DENY-MESSAGE", "&cThat command has to wait until you are out of combat.")));
            return true;
        }

        new ConfirmKillMenu(plugin).open(player);
        return true;
    }
}
