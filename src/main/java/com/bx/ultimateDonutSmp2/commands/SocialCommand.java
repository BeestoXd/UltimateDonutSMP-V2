package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.menus.MediaMenu;
import com.bx.ultimateDonutSmp2.utils.CommandLabelUtils;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

public class SocialCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public SocialCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Player only."); return true; }
        if (!plugin.getConfigManager().isCommandEnabled("SOCIAL")) {
            player.sendMessage(ColorUtils.toComponent("&cSocial commands are currently disabled."));
            return true;
        }

        String normalizedLabel = CommandLabelUtils.normalizeLabel(label, cmd);
        if (normalizedLabel.equals("media")) {
            new MediaMenu(plugin).open(player);
            return true;
        }

        String key = switch (normalizedLabel) {
            case "discord" -> "SOCIAL.DISCORD";
            case "twitter" -> "SOCIAL.TWITTER";
            case "store"   -> "SOCIAL.STORE";
            case "website" -> "SOCIAL.WEBSITE";
            default        -> null;
        };

        if (key != null) {
            List<String> lines = plugin.getConfigManager().getMessages().getStringList(key);
            if ((normalizedLabel.equals("store") || normalizedLabel.equals("website"))
                    && plugin.getDialogManager() != null
                    && plugin.getDialogManager().openLink(player, lines)) {
                return true;
            }
            for (String line : lines) player.sendMessage(ColorUtils.toComponent(line));
            if (PlayerSettingUtils.answersInHotbar(plugin)) {
                PlayerSettingUtils.sendActionBar(plugin, player, plugin.getConfigManager().getMessageOrDefault(
                        "SOCIAL.IN_CHAT", "&fThe address is in your chat"));
            }
        } else {
            // /social - show all
            for (String section : List.of("SOCIAL.DISCORD", "SOCIAL.TWITTER", "SOCIAL.STORE", "SOCIAL.WEBSITE")) {
                List<String> lines = plugin.getConfigManager().getMessages().getStringList(section);
                for (String line : lines) player.sendMessage(ColorUtils.toComponent(line));
            }
        }
        return true;
    }
}
