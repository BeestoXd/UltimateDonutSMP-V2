package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingDefaults;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerDataManager {

    private final UltimateDonutSmp2 plugin;
    private final Map<UUID, PlayerData> cache = new HashMap<>();

    public PlayerDataManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public PlayerData loadOrCreate(Player player) {
        return loadOrCreate(player, null);
    }

    public PlayerData loadOrCreate(Player player, JoinSessionPreloader.Snapshot snapshot) {
        UUID uuid = player.getUniqueId();
        PlayerData data = cache.get(uuid);
        if (data != null) {
            data.setUsername(player.getName());
            data.setSessionStartMillis(System.currentTimeMillis());
            return data;
        }

        data = snapshot != null ? snapshot.playerData() : plugin.getDatabaseManager().loadPlayer(uuid);
        if (data == null) {
            data = new PlayerData(uuid, player.getName());
            PlayerSettingDefaults.applyDefaults(plugin, data);
            double startMoney = plugin.getConfigManager().getConfig()
                    .getDouble("SETTINGS.MONEY-PER-DEFAULT", 1000.0);
            data.setMoney(startMoney);
            plugin.getDatabaseManager().savePlayerAsync(data);
        } else {
            data.setUsername(player.getName());
        }
        PlayerSettingDefaults.applyDisabledOptions(plugin, data);
        data.setSessionStartMillis(System.currentTimeMillis());
        cache.put(uuid, data);
        if (plugin.getCrossServerManager() != null) {
            plugin.getCrossServerManager().markHeld(uuid);
        }
        return data;
    }

    public void unload(UUID uuid) {
        PlayerData data = cache.get(uuid);
        if (data != null) {
            data.commitSession();
            save(data);
            cache.remove(uuid);
        }
        // Only now, with the quit save written, may another server load this player.
        if (plugin.getCrossServerManager() != null) {
            plugin.getCrossServerManager().release(uuid);
        }
    }

    public void saveAll() {
        for (PlayerData data : cache.values()) {
            data.commitSession();
            save(data);
        }
    }

    /**
     * Saves a player, or only their balance while the server they switched from has not saved
     * them yet. Writing the whole row then would put back what that server is about to overwrite.
     */
    private void save(PlayerData data) {
        if (isWaitingForHandoff(data)) {
            plugin.getDatabaseManager().savePlayerBalances(data);
        } else {
            plugin.getDatabaseManager().savePlayer(data);
        }
    }

    private boolean isWaitingForHandoff(PlayerData data) {
        CrossServerManager crossServer = plugin.getCrossServerManager();
        return crossServer != null && crossServer.savesPaused(data.getUuid());
    }

    public PlayerData get(UUID uuid) {
        return cache.get(uuid);
    }

    public PlayerData get(Player player) {
        return cache.get(player.getUniqueId());
    }

    public Collection<PlayerData> getAll() {
        return cache.values();
    }

    /**
     * Drops one player's cached copy without saving it. A restore has just rewritten their row, so
     * writing the in-memory totals back would undo it before they have even noticed.
     */
    public void discardWithoutSaving(UUID uuid) {
        cache.remove(uuid);
    }

    public void discardAllForServerWipe() {
        cache.clear();
    }

    public boolean isLoaded(UUID uuid) {
        return cache.containsKey(uuid);
    }

    /** Re-pins options removed with ENABLED: false after menus.yml was reloaded. */
    public void refreshRemovedSettingOptions() {
        for (PlayerData data : cache.values()) {
            PlayerSettingDefaults.applyDisabledOptions(plugin, data);
        }
    }

    /** Periodic dirty-save without committing sessions */
    public void autoSaveDirty() {
        if (plugin.getStatsWipeManager() != null && plugin.getStatsWipeManager().isWipeInProgress()) {
            return;
        }
        for (PlayerData data : cache.values()) {
            if (data.isDirty()) {
                if (isWaitingForHandoff(data)) {
                    plugin.getDatabaseManager().savePlayerBalancesAsync(data);
                } else {
                    plugin.getDatabaseManager().savePlayerAsync(data);
                }
            }
        }
    }
}
