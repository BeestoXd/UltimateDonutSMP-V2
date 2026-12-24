package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.utils.CommandLabelUtils;
import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public class TeleportCommand implements CommandExecutor {

    private static final String PERMISSION = "ultimatedonutsmp2.staff.teleport";

    private final UltimateDonutSmp2 plugin;

    public TeleportCommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    /**
     * The vanilla command line for a non-player sender, or null when the label is one of the
     * plugin's own shortcuts (tphere, tpall) that have no vanilla equivalent.
     */
    static String vanillaTeleportCommand(String normalizedLabel, String[] args) {
        if ("tphere".equals(normalizedLabel) || "tpall".equals(normalizedLabel)) {
            return null;
        }
        String joined = args == null ? "" : String.join(" ", args).trim();
        return joined.isEmpty() ? "minecraft:tp" : "minecraft:tp " + joined;
    }

    /**
     * What /tp means for a player who isn't staff: a request to somebody. Null for what only staff can
     * do, like a position or everybody at once.
     */
    static String requestCommand(String normalizedLabel, String[] args) {
        if ("tpall".equals(normalizedLabel) || args.length > 1) {
            return null;
        }
        String request = "tphere".equals(normalizedLabel) ? "tpahere" : "tpa";
        return args.length == 0 ? request : request + " " + args[0];
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            // The plugin owns the bare /tp alias, so console, RCON, command blocks, execute and
            // other plugins dispatching "tp ..." would all land here. Hand them to vanilla (#307).
            String vanilla = vanillaTeleportCommand(CommandLabelUtils.normalizeLabel(label, command), args);
            if (vanilla != null) {
                Bukkit.dispatchCommand(sender, vanilla);
                return true;
            }
            sender.sendMessage(ColorUtils.toComponent("&cOnly players can use this command."));
            return true;
        }

        String normalizedLabel = CommandLabelUtils.normalizeLabel(label, command);
        if (!PermissionUtils.has(player, PERMISSION)) {
            String request = requestCommand(normalizedLabel, args);
            if (request == null) {
                player.sendMessage(ColorUtils.toComponent("&cYou are not allowed to do that."));
            } else {
                plugin.getSpigotScheduler().dispatchPlayerCommand(player, request);
            }
            return true;
        }

        if ("tphere".equals(normalizedLabel)) {
            return handleTeleportHereAlias(player, args);
        }
        if ("tpall".equals(normalizedLabel)) {
            return handleTeleportAllAlias(player, args);
        }

        if (args.length == 0) {
            sendUsage(player, label);
            return true;
        }

        if (args.length == 1) {
            if (args[0].equalsIgnoreCase("all")) {
                teleportAll(player);
                return true;
            }
            if (args[0].equalsIgnoreCase("top")) {
                teleportTop(player);
                return true;
            }
            teleportToPlayer(player, args[0]);
            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("here")) {
            teleportHere(player, args[1]);
            return true;
        }

        if (args.length == 3 || args.length == 4) {
            teleportToPosition(player, args);
            return true;
        }

        sendUsage(player, label);
        return true;
    }

    private boolean handleTeleportHereAlias(Player player, String[] args) {
        if (args.length != 1) {
            player.sendMessage(ColorUtils.toComponent("&cUsage: /tphere <player>"));
            return true;
        }
        teleportHere(player, args[0]);
        return true;
    }

    private boolean handleTeleportAllAlias(Player player, String[] args) {
        if (args.length != 0) {
            player.sendMessage(ColorUtils.toComponent("&cUsage: /tpall"));
            return true;
        }
        teleportAll(player);
        return true;
    }

    private void teleportToPlayer(Player player, String input) {
        Player target = findOnlinePlayer(input);
        if (target == null) {
            player.sendMessage(ColorUtils.toComponent("&cThat player is offline."));
            return;
        }

        String targetName = target.getName();
        plugin.getSpigotScheduler().teleport(player, target.getLocation()).thenAccept(success ->
                plugin.getSpigotScheduler().runEntity(player, () -> {
                    if (Boolean.TRUE.equals(success) && player.isOnline()) {
                        player.sendMessage(ColorUtils.toComponent(
                                message("TELEPORT.MOVED_TO_TARGET", "&eYou are now with &7%player%")
                                        .replace("%player%", targetName),
                                player
                        ));
                    }
                }));
    }

    private void teleportHere(Player player, String input) {
        Player target = findOnlinePlayer(input);
        if (target == null) {
            player.sendMessage(ColorUtils.toComponent("&cThat player is offline."));
            return;
        }

        if (player.getUniqueId().equals(target.getUniqueId())) {
            player.sendMessage(ColorUtils.toComponent("&cPick somebody other than yourself."));
            return;
        }

        Location destination = player.getLocation();
        String targetName = target.getName();
        String senderName = player.getName();
        plugin.getSpigotScheduler().teleport(target, destination).thenAccept(success -> {
            if (!Boolean.TRUE.equals(success)) {
                return;
            }
            plugin.getSpigotScheduler().runEntity(player, () -> {
                if (player.isOnline()) {
                    player.sendMessage(ColorUtils.toComponent(
                            message("TELEPORT.HERE", "&7%player% &eis now with you")
                                    .replace("%player%", targetName),
                            player
                    ));
                }
            });
            plugin.getSpigotScheduler().runEntity(target, () -> {
                if (target.isOnline()) {
                    target.sendMessage(ColorUtils.toComponent(
                            message("TELEPORT.PULLED_NOTICE", "&7%sender% &ebrought you over")
                                    .replace("%sender%", senderName),
                            target
                    ));
                }
            });
        });
    }

    private void teleportAll(Player player) {
        int moved = 0;
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (player.getUniqueId().equals(target.getUniqueId())) {
                continue;
            }
            String senderName = player.getName();
            Location destination = player.getLocation();
            plugin.getSpigotScheduler().teleport(target, destination).thenAccept(success ->
                    plugin.getSpigotScheduler().runEntity(target, () -> {
                        if (Boolean.TRUE.equals(success) && target.isOnline()) {
                            target.sendMessage(ColorUtils.toComponent(
                                    message("TELEPORT.EVERYONE_NOTICE", "&7%sender% &ebrought you over")
                                            .replace("%sender%", senderName),
                                    target
                            ));
                        }
                    }));
            moved++;
        }

        if (moved == 0) {
            player.sendMessage(ColorUtils.toComponent("&cNo other players online."));
            return;
        }

        player.sendMessage(ColorUtils.toComponent(
                message("TELEPORT.ALL", "&7Everybody &eis now with you"),
                player
        ));
    }

    private void teleportTop(Player player) {
        Location current = player.getLocation().clone();
        int highestY = current.getWorld().getHighestBlockYAt(current) + 1;
        current.setY(highestY);
        plugin.getSpigotScheduler().teleport(player, current).thenAccept(success ->
                plugin.getSpigotScheduler().runEntity(player, () -> {
                    if (Boolean.TRUE.equals(success) && player.isOnline()) {
                        player.sendMessage(ColorUtils.toComponent(
                                message("TELEPORT.TOP", "&eYou are now on &7the highest block here"),
                                player
                        ));
                    }
                }));
    }

    private void teleportToPosition(Player player, String[] args) {
        Double x = parseCoordinate(args[0]);
        Double y = parseCoordinate(args[1]);
        Double z = parseCoordinate(args[2]);
        if (x == null || y == null || z == null) {
            player.sendMessage(ColorUtils.toComponent("&cCoordinates must be valid numbers."));
            return;
        }

        World world = player.getWorld();
        if (args.length == 4) {
            world = Bukkit.getWorld(args[3]);
            if (world == null) {
                player.sendMessage(ColorUtils.toComponent("&cWorld not found."));
                return;
            }
        }

        Location destination = new Location(world, x, y, z, player.getLocation().getYaw(), player.getLocation().getPitch());
        World destinationWorld = world;
        plugin.getSpigotScheduler().teleport(player, destination).thenAccept(success ->
                plugin.getSpigotScheduler().runEntity(player, () -> {
                    if (Boolean.TRUE.equals(success) && player.isOnline()) {
                        player.sendMessage(ColorUtils.toComponent(
                                message("TELEPORT.POSITION", "&7You are now at &e%x%, %y%, %z% &7in %world%")
                                        .replace("%x%", formatCoordinate(x))
                                        .replace("%y%", formatCoordinate(y))
                                        .replace("%z%", formatCoordinate(z))
                                        .replace("%world%", destinationWorld.getName()),
                                player
                        ));
                    }
                }));
    }

    private void sendUsage(Player player, String label) {
        player.sendMessage(ColorUtils.toComponent(
                "&cUsage: /" + label + " <player|here <player>|all|top|x y z [world]>"
        ));
    }

    private String message(String path, String fallback) {
        return plugin.getConfigManager().getMessageOrDefault(path, fallback);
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

    static Double parseCoordinate(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        try {
            double parsed = Double.parseDouble(input);
            if (!Double.isFinite(parsed)) {
                return null;
            }
            return parsed;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private String formatCoordinate(double value) {
        if (Math.rint(value) == value) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.US, "%.2f", value)
                .replaceAll("0+$", "")
                .replaceAll("\\.$", "");
    }
}
