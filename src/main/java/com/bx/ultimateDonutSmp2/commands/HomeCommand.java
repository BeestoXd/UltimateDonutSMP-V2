package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.models.Home;
import com.bx.ultimateDonutSmp2.utils.CommandLabelUtils;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;

public class HomeCommand implements CommandExecutor {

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
            String name = args.length > 0
                    ? String.join(" ", args)
                    : plugin.getHomeManager().nextHomeName(player.getUniqueId());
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
            Home named = plugin.getHomeManager().findHome(player.getUniqueId(), String.join(" ", args));
            boolean removed = named != null
                    && plugin.getHomeManager().deleteHome(player.getUniqueId(), named.getName());
            player.sendMessage(ColorUtils.toComponent(removed
                    ? plugin.getConfigManager().getMessage("HOME.DELETED")
                    : "&cYou have no home with that name."));
            return true;
        }

        if (sub.equals("renamehome")) {
            if (args.length < 2) { player.sendMessage(ColorUtils.toComponent("&cUsage: /renamehome <old> <new>")); return true; }
            // Both names can have spaces, so the old one ends where a home is found.
            String newName = null;
            for (int split = args.length - 1; split >= 1 && newName == null; split--) {
                Home old = plugin.getHomeManager().findHome(player.getUniqueId(),
                        String.join(" ", Arrays.copyOf(args, split)));
                String wanted = String.join(" ", Arrays.copyOfRange(args, split, args.length));
                if (old != null && plugin.getHomeManager()
                        .renameHome(player.getUniqueId(), old.getName(), wanted)) {
                    newName = wanted;
                }
            }
            player.sendMessage(ColorUtils.toComponent(newName != null
                    ? plugin.getConfigManager().getMessage("HOME.NAME-CHANGED", "{name}", newName)
                    : "&cFailed to rename home."));
            return true;
        }

        // /home [name]. Without one it shows the list, except to players whose home is called "home",
        // the name /sethome used to give it.
        String homeName = args.length > 0 ? String.join(" ", args) : "home";
        Home home = plugin.getHomeManager().findHome(player.getUniqueId(), homeName);
        if (home == null) {
            if (args.length == 0 || plugin.getHomeManager().getHomeCount(player.getUniqueId()) == 0) {
                openHomesUi(player);
            } else {
                player.sendMessage(ColorUtils.toComponent(LanguageManager.filledIn("&cHome '&e{1}&c' not found.", homeName)));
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
        plugin.getChestDialogs().openHomes(player);
    }
}
