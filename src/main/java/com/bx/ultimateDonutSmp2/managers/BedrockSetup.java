package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Notices when Bedrock players come through a proxy whose Floodgate this server knows nothing about.
 * Nothing breaks loudly then: their menus open, but forms are missing and linked accounts look like Java.
 */
public final class BedrockSetup implements Listener {

    private static final String FIX = "Put Floodgate on this server too, set send-floodgate-data: true in "
            + "Floodgate's config on the proxy, and copy its key.pem to plugins/floodgate here.";

    private final UltimateDonutSmp2 plugin;
    private volatile String unknownPlayer;

    public BedrockSetup(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (unknownPlayer != null
                || !BedrockPlayers.hasFloodgateId(player.getUniqueId())
                || BedrockPlayers.isKnownToFloodgate(player)) {
            return;
        }
        unknownPlayer = player.getName();
        plugin.getLogger().warning("Bedrock player " + unknownPlayer + " joined, but Floodgate here doesn't "
                + "know them. They get chest menus and questions in chat instead of Bedrock forms, and players "
                + "with a linked Java account aren't recognised at all. " + FIX);
    }

    /** False once a Bedrock player came through that Floodgate on this server doesn't know. */
    public boolean isComplete() {
        return unknownPlayer == null;
    }

    public String describe() {
        if (unknownPlayer != null) {
            return "Floodgate here doesn't know " + unknownPlayer + ". " + FIX;
        }
        return Bukkit.getPluginManager().isPluginEnabled("floodgate")
                ? "Floodgate found, Bedrock players get forms"
                : "no Floodgate, only needed for Bedrock players";
    }
}
