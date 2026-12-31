package com.bx.ultimateDonutSmp2.listeners;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Folia never calls {@link PlayerRespawnEvent}. This listener watches everybody who died and, once
 * they are alive again, runs what the plugin does on a respawn: the way back to spawn, the inventory
 * after an FFA match, leaving a ranked arena, staff mode, freeze, night vision (#435) and
 * the title after a combat logout.
 *
 * <p>Only the handlers of this plugin are called. Other plugins on Folia know that the event doesn't
 * exist there.</p>
 */
public final class FoliaRespawnListener implements Listener {

    private static final long CHECK_INTERVAL_TICKS = 2L;

    private final UltimateDonutSmp2 plugin;
    private final PlayerRespawnListener respawns;
    private final PvpListener pvp;
    private final PlayerJoinQuitListener joinQuit;
    private final FreezeListener freeze;
    private final CombatListener combat;
    /** Who is dead, with the world they died in. */
    private final Map<UUID, String> dead = new ConcurrentHashMap<>();

    public FoliaRespawnListener(
            UltimateDonutSmp2 plugin,
            PlayerRespawnListener respawns,
            PvpListener pvp,
            PlayerJoinQuitListener joinQuit,
            FreezeListener freeze,
            CombatListener combat
    ) {
        this.plugin = plugin;
        this.respawns = respawns;
        this.pvp = pvp;
        this.joinQuit = joinQuit;
        this.freeze = freeze;
        this.combat = combat;
        plugin.getSpigotScheduler().runGlobalTimer(
                this::checkDeadPlayers, CHECK_INTERVAL_TICKS, CHECK_INTERVAL_TICKS);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        watch(event.getEntity());
    }

    /** Somebody who left on the death screen is still dead when they come back. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (event.getPlayer().isDead()) {
            watch(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        dead.remove(event.getPlayer().getUniqueId());
    }

    private void watch(Player player) {
        dead.put(player.getUniqueId(), player.getWorld().getName());
    }

    private void checkDeadPlayers() {
        for (UUID playerId : dead.keySet()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player == null) {
                dead.remove(playerId);
                continue;
            }
            plugin.getSpigotScheduler().runEntity(player, () -> {
                if (player.isOnline() && !player.isDead()) {
                    String deathWorldName = dead.remove(playerId);
                    if (deathWorldName != null) {
                        respawned(player, deathWorldName);
                    }
                }
            });
        }
    }

    private void respawned(Player player, String deathWorldName) {
        Location arrivedAt = player.getLocation();
        PlayerRespawnEvent event = new PlayerRespawnEvent(player, arrivedAt, false, false);
        // In the order the server would call them.
        respawns.onRespawn(event, deathWorldName);
        pvp.onRespawn(event);
        joinQuit.onRespawn(event);
        freeze.onRespawn(event);
        combat.onRespawn(event);

        Location destination = event.getRespawnLocation();
        if (!destination.equals(arrivedAt)) {
            plugin.getSpigotScheduler().teleport(player, destination);
        }
    }
}
