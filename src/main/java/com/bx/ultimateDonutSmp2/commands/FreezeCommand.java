package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.NetworkRoster;
import com.bx.ultimateDonutSmp2.managers.CrossServerManager;
import com.bx.ultimateDonutSmp2.managers.FreezeManager;
import com.bx.ultimateDonutSmp2.models.FreezeState;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class FreezeCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public FreezeCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        FreezeManager freezeManager = plugin.getFreezeManager();

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!freezeManager.canAdmin(sender)) {
                sender.sendMessage(ColorUtils.toComponent(
                        freezeManager.getMessage("NO-PERMISSION", "&cYou are not allowed to do that.")
                ));
                return true;
            }

            plugin.getConfigManager().reloadFreeze();
            freezeManager.reload();
            sender.sendMessage(ColorUtils.toComponent(
                    freezeManager.getMessage("RELOAD-SUCCESS", "&aFreeze config reloaded.")
            ));
            return true;
        }

        if (!freezeManager.isEnabled()) {
            sender.sendMessage(ColorUtils.toComponent(
                    freezeManager.getMessage("FEATURE-DISABLED", "&cThe freeze system is disabled.")
            ));
            return true;
        }

        if (!freezeManager.canUse(sender)) {
            sender.sendMessage(ColorUtils.toComponent(
                    freezeManager.getMessage("NO-PERMISSION", "&cYou are not allowed to do that.")
            ));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(ColorUtils.toComponent("&cUsage: /" + label + " <player>"));
            return true;
        }

        Player target = freezeManager.findOnlineTarget(args[0]);
        if (target != null) {
            if (freezeManager.hasActiveFreeze(target.getUniqueId())) {
                FreezeManager.FreezeToggleResult result = freezeManager.unfreeze(sender, target.getUniqueId());
                if (result != null) {
                    sender.sendMessage(ColorUtils.toComponent(freezeManager.buildToggleMessage(result)));
                }
                return true;
            }

            if (freezeManager.isSelfTarget(sender, target)) {
                sender.sendMessage(ColorUtils.toComponent(
                        freezeManager.getMessage("SELF-TARGET", "&cYou cannot freeze yourself.")
                ));
                return true;
            }

            if (!freezeManager.canFreeze(sender, target)) {
                sender.sendMessage(ColorUtils.toComponent(
                        freezeManager.getMessage("TARGET-EXEMPT", "&cYou cannot freeze that player.")
                ));
                return true;
            }

            FreezeManager.FreezeToggleResult result = freezeManager.freeze(sender, target);
            if (result != null) {
                sender.sendMessage(ColorUtils.toComponent(freezeManager.buildToggleMessage(result)));
            }
            return true;
        }

        FreezeState frozenState = freezeManager.findActiveState(args[0]);
        if (frozenState != null) {
            FreezeManager.FreezeToggleResult result = freezeManager.unfreeze(sender, frozenState.getTargetUuid());
            if (result != null) {
                sender.sendMessage(ColorUtils.toComponent(freezeManager.buildToggleMessage(result)));
            }
            return true;
        }

        CrossServerManager crossServer = plugin.getCrossServerManager();
        NetworkRoster.RemotePlayer remote = crossServer == null || !crossServer.isActive()
                ? null
                : crossServer.roster().byName(args[0], true);
        if (remote != null) {
            FreezeManager.FreezeToggleResult result = freezeManager.freezeRemote(sender, remote);
            sender.sendMessage(ColorUtils.toComponent(result == null
                    ? freezeManager.getMessage("TARGET-EXEMPT", "&cYou cannot freeze that player.")
                    : freezeManager.buildToggleMessage(result)));
            return true;
        }

        String path = freezeManager.hasKnownPlayer(args[0]) ? "TARGET-OFFLINE" : "PLAYER-NOT-FOUND";
        String fallback = freezeManager.hasKnownPlayer(args[0])
                ? "&cthat player must be online."
                : "&cNo player with that name was found.";
        sender.sendMessage(ColorUtils.toComponent(freezeManager.getMessage(path, fallback)));
        return true;
    }
}
