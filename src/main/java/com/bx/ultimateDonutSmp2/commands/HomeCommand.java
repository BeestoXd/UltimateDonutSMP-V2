package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.Home;
import com.bx.ultimateDonutSmp2.utils.CommandLabelUtils;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class HomeCommand implements CommandExecutor {

    private static final String UNAVAILABLE_FALLBACK =
            "&cHomes needs a Paper server running 1.21.6 or newer.";

    private final UltimateDonutSmp2 plugin;

    public HomeCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Player only."); return true; }

        if (plugin.getCombatManager().isInCombat(player.getUniqueId())) {
            player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getConfig()
                    .getString("COMBAT-TAG.DENY-MESSAGE", "&cYou can't use this in combat.")));
            return true;
        }

        String sub = CommandLabelUtils.normalizeLabel(label, command);

        if (sub.equals("homes")) {
            openHomesUi(player);
            return true;
        }

        if (sub.equals("sethome")) {
            if (plugin.getDuelManager() != null && (plugin.getDuelManager().isInDuel(player.getUniqueId())
                    || plugin.getDuelManager().isTransitioning(player.getUniqueId())
                    || plugin.getDuelManager().isLocationInDuelArena(player.getLocation()))) {
                player.sendMessage(ColorUtils.toComponent("&cYou cannot set a home inside a duel arena or duel world."));
                return true;
            }
            if (plugin.getFfaManager() != null && (plugin.getFfaManager().isInSession(player.getUniqueId())
                    || plugin.getFfaManager().isInFfaLocation(player.getLocation()))) {
                player.sendMessage(ColorUtils.toComponent("&cYou cannot set a home inside an FFA arena."));
                return true;
            }
            String blockedWorld = plugin.getHomeManager().getSetHomeBlockedMessage(player);
            if (blockedWorld != null) {
                player.sendMessage(ColorUtils.toComponent(blockedWorld));
                return true;
            }
            String name = args.length > 0 ? args[0] : "home";
            boolean success = plugin.getHomeManager().setHome(player, name);
            if (success) {
                player.sendMessage(ColorUtils.toComponent(
                        plugin.getConfigManager().getMessage("HOME.SET")));
            } else {
                player.sendMessage(ColorUtils.toComponent(
                        "&cYou've reached your home limit or the home already exists at this name."));
            }
            return true;
        }

        if (sub.equals("delhome")) {
            if (args.length == 0) {
                if (plugin.getHomeBedrockManager() != null && plugin.getHomeBedrockManager().isBedrockPlayer(player)) {
                    plugin.getHomeBedrockManager().openDeleteSelect(player);
                } else {
                    player.sendMessage(ColorUtils.toComponent("&cUsage: /delhome <name>"));
                }
                return true;
            }
            boolean removed = plugin.getHomeManager().deleteHome(player.getUniqueId(), args[0]);
            player.sendMessage(ColorUtils.toComponent(removed
                    ? plugin.getConfigManager().getMessage("HOME.DELETED")
                    : "&cYou have no home with that name."));
            return true;
        }

        if (sub.equals("renamehome")) {
            if (args.length < 2) { player.sendMessage(ColorUtils.toComponent("&cUsage: /renamehome <old> <new>")); return true; }
            boolean ok = plugin.getHomeManager().renameHome(player.getUniqueId(), args[0], args[1]);
            player.sendMessage(ColorUtils.toComponent(ok
                    ? plugin.getConfigManager().getMessage("HOME.NAME-CHANGED", "{name}", args[1])
                    : "&cFailed to rename home."));
            return true;
        }

        // /home [name]
        String homeName = args.length > 0 ? args[0] : "home";
        Home home = plugin.getHomeManager().getHome(player.getUniqueId(), homeName);
        if (home == null) {
            if (plugin.getHomeManager().getHomeCount(player.getUniqueId()) == 0) {
                openHomesUi(player);
            } else {
                player.sendMessage(ColorUtils.toComponent("&cHome '&e" + homeName + "&c' not found."));
            }
            return true;
        }

        plugin.getTeleportManager().queue(player, home.getLocation(), "HOME", null);
        return true;
    }

    private void openHomesUi(Player player) {
        if (plugin.getHomeBedrockManager() != null && plugin.getHomeBedrockManager().openMain(player)) {
            return;
        }
        if (plugin.getDialogManager() != null && plugin.getDialogManager().openHomes(player)) {
            return;
        }
        player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                "HOME.UNAVAILABLE", UNAVAILABLE_FALLBACK), player));
    }
}
