package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.AttributeUtils;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Bukkit;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public class HealCommand implements CommandExecutor {

    private static final String PERMISSION = "ultimatedonutsmp2.staff.heal";

    private final UltimateDonutSmp2 plugin;

    public HealCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player player && !PermissionUtils.has(player, PERMISSION)) {
            player.sendMessage(ColorUtils.toComponent("&cYou are not allowed to do that."));
            return true;
        }

        if (args.length > 1) {
            sender.sendMessage(ColorUtils.toComponent("&cUsage: /" + label + " [player]"));
            return true;
        }

        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ColorUtils.toComponent("&cUsage: /" + label + " <player>"));
                return true;
            }
            target = player;
        } else {
            target = findOnlinePlayer(args[0]);
            if (target == null) {
                sender.sendMessage(ColorUtils.toComponent("&cThat player is offline."));
                return true;
            }
        }

        heal(target);
        if (sender instanceof Player player && player.getUniqueId().equals(target.getUniqueId())) {
            player.sendMessage(ColorUtils.toComponent(
                    plugin.getConfigManager().getMessageOrDefault("HEAL.SELF", "&a♡ &7You are at full health again.")
            ));
            return true;
        }

        String senderName = sender instanceof Player player ? player.getName() : sender.getName();
        sender.sendMessage(ColorUtils.toComponent(
                plugin.getConfigManager().getMessageOrDefault("HEAL.OTHER", "&7You healed &e%player%", "%player%", target.getName())
        ));
        Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent(
                plugin.getConfigManager().getMessageOrDefault("HEAL.NOTIFY", "&7Patched up by &e%sender%", "%sender%", senderName)
        )));
        return true;
    }

    private void heal(Player target) {
        AttributeInstance maxHealth = AttributeUtils.getMaxHealthAttribute(target);
        target.setHealth(maxHealth == null ? 20D : maxHealth.getValue());
        target.setFireTicks(0);
        target.setFallDistance(0F);
    }

    private Player findOnlinePlayer(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }

        Player exact = Bukkit.getPlayerExact(input);
        if (exact != null) {
            return exact;
        }

        String expected = input.toLowerCase(Locale.ROOT);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().toLowerCase(Locale.ROOT).equals(expected)) {
                return player;
            }
        }
        return null;
    }
}
