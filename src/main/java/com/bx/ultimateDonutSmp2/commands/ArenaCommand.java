package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.DuelArena;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ArenaCommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public ArenaCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!PermissionUtils.has(sender, "ultimatedonutsmp2.admin.duels")) {
            sender.sendMessage(ColorUtils.toComponent("&cyou do not have permission to manage duel arenas."));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(ColorUtils.toComponent("&e/arena create <id>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena delete <id>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena setpos1 <id>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena setpos2 <id>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena setspawn1 <id>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena setspawn2 <id>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena setreturn <id>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena setdisplay <id> <name>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena enable <id>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena disable <id>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena queue <id> <true|false>"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena list"));
            sender.sendMessage(ColorUtils.toComponent("&e/arena reload"));
            return true;
        }

        String subcommand = args[0].toLowerCase();
        if (subcommand.equals("list")) {
            if (plugin.getDuelManager().getArenas().isEmpty()) {
                sender.sendMessage(ColorUtils.toComponent("&cno duel arenas configured."));
                return true;
            }
            sender.sendMessage(ColorUtils.toComponent("&eduel arenas:"));
            for (DuelArena arena : plugin.getDuelManager().getArenas()) {
                sender.sendMessage(ColorUtils.toComponent(
                        "&7- &f" + arena.getId()
                                + " &8(" + arena.getDisplayName() + "&8)"
                                + " &7ready=&f" + arena.isReady()
                                + " &7rollback=&f" + arena.hasRollbackRegion()
                                + " &7pos1=&f" + (arena.getSpawn1() != null)
                                + " &7pos2=&f" + (arena.getSpawn2() != null)
                                + " &7return=&f" + (arena.getReturnLocation() != null)
                                + " &7enabled=&f" + arena.isEnabled()
                                + " &7queue=&f" + arena.isQueueEnabled()
                ));
            }
            return true;
        }
        if (subcommand.equals("reload")) {
            plugin.getConfigManager().reloadDuels();
            plugin.getDuelManager().reload();
            sender.sendMessage(ColorUtils.toComponent("&areloaded duel arenas and config."));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ColorUtils.toComponent("&cyou must specify an arena id."));
            return true;
        }

        String id = args[1];
        if (subcommand.equals("create")) {
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getDuelManager().createArena(id)
                            ? "&acreated duel arena &f" + id + "&a."
                            : "&ccould not create that duel arena."
            ));
            return true;
        }
        if (subcommand.equals("delete")) {
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getDuelManager().deleteArena(id)
                            ? "&adeleted duel arena &f" + id + "&a."
                            : "&ccould not delete that duel arena."
            ));
            return true;
        }
        if (subcommand.equals("enable")) {
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getDuelManager().setArenaEnabled(id, true)
                            ? "&aenabled duel arena &f" + id + "&a."
                            : "&ccould not enable that duel arena."
            ));
            return true;
        }
        if (subcommand.equals("disable")) {
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getDuelManager().setArenaEnabled(id, false)
                            ? "&edisabled duel arena &f" + id + "&e."
                            : "&ccould not disable that duel arena."
            ));
            return true;
        }
        if (subcommand.equals("queue")) {
            if (args.length < 3) {
                sender.sendMessage(ColorUtils.toComponent("&cusage: /arena queue <id> <true|false>"));
                return true;
            }
            boolean enabled = Boolean.parseBoolean(args[2]);
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getDuelManager().setArenaQueueEnabled(id, enabled)
                            ? "&aupdated queue status for &f" + id + "&a."
                            : "&ccould not update queue status for that arena."
            ));
            return true;
        }
        if (subcommand.equals("setdisplay")) {
            if (args.length < 3) {
                sender.sendMessage(ColorUtils.toComponent("&cusage: /arena setdisplay <id> <name>"));
                return true;
            }
            StringBuilder builder = new StringBuilder();
            for (int i = 2; i < args.length; i++) {
                if (i > 2) {
                    builder.append(' ');
                }
                builder.append(args[i]);
            }
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getDuelManager().setArenaDisplayName(id, builder.toString())
                            ? "&aupdated display name for arena &f" + id + "&a."
                            : "&ccould not update that arena display name."
            ));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.toComponent("&cthis subcommand requires a player sender."));
            return true;
        }
        if (subcommand.equals("setpos1")) {
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getDuelManager().setArenaRegionPos(id, 1, player.getLocation())
                            ? "&aset pos 1 for arena &f" + id + "&a. this is a rollback region corner; the player spawn is only set from it if none exists (use /arena setspawn1)."
                            : "&ccould not set pos 1 for that arena."
            ));
            return true;
        }
        if (subcommand.equals("setpos2")) {
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getDuelManager().setArenaRegionPos(id, 2, player.getLocation())
                            ? "&aset pos 2 for arena &f" + id + "&a. this is a rollback region corner; the player spawn is only set from it if none exists (use /arena setspawn2)."
                            : "&ccould not set pos 2 for that arena."
            ));
            return true;
        }
        if (subcommand.equals("setspawn1") || subcommand.equals("setspawn2")) {
            int index = subcommand.equals("setspawn1") ? 1 : 2;
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getDuelManager().setArenaSpawn(id, index, player.getLocation())
                            ? "&aset spawn " + index + " for arena &f" + id + "&a."
                            : "&ccould not set spawn " + index + " for that arena."
            ));
            return true;
        }
        if (subcommand.equals("setreturn")) {
            sender.sendMessage(ColorUtils.toComponent(
                    plugin.getDuelManager().setArenaReturn(id, player.getLocation())
                            ? "&aset return location for arena &f" + id + "&a."
                            : "&ccould not set return location for that arena."
            ));
            return true;
        }

        sender.sendMessage(ColorUtils.toComponent("&cunknown arena subcommand."));
        return true;
    }
}
