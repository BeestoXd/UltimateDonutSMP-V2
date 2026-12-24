package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Tells a player where they are, for bug reports and for asking friends to come over. */
public class WhereAmICommand implements CommandExecutor {

    private final UltimateDonutSmp2 plugin;

    public WhereAmICommand(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player only.");
            return true;
        }

        Location location = player.getLocation();
        PlayerData data = plugin.getPlayerDataManager().get(player);
        // With randomized coordinates the client shows made-up ones, so the real ones stay secret here too.
        String message = plugin.getConfigManager().getMessage(
                data != null && data.isRandomizedCoords() ? "WHEREAMI.HIDDEN" : "WHEREAMI.POSITION",
                "{world}", player.getWorld().getName(),
                "{x}", String.valueOf(location.getBlockX()),
                "{y}", String.valueOf(location.getBlockY()),
                "{z}", String.valueOf(location.getBlockZ()));
        if (plugin.getCrossServerManager() != null && plugin.getCrossServerManager().isActive()) {
            message += plugin.getConfigManager().getMessage("WHEREAMI.SERVER",
                    "{server}", plugin.getNetworkStatusManager().resolveDisplayName(plugin.getConfigManager()
                            .getNetwork().getString("NETWORK.LOCAL_SERVER_ID", "local")));
        }
        player.sendMessage(ColorUtils.toComponent(message));
        return true;
    }
}
