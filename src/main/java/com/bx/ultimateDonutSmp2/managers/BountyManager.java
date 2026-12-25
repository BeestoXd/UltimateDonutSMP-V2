package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.Bounty;
import com.bx.ultimateDonutSmp2.models.EconomyReason;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class BountyManager {

    public enum PlacementResult {
        NEW,
        INCREASED,
        FAILED_SELF,
        FAILED_FUNDS
    }

    private final UltimateDonutSmp2 plugin;
    // Read off the main thread by the async leaderboard refresh, so it must stay concurrent.
    private final Map<UUID, Bounty> bounties = new ConcurrentHashMap<>();

    public BountyManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        bounties.clear();
        for (Bounty bounty : plugin.getDatabaseManager().loadAllBounties()) {
            bounties.put(bounty.getTargetUuid(), bounty);
        }
        preloadBountySkins();
    }

    private void preloadBountySkins() {
        if (plugin.getPlayerSkinManager() == null) {
            return;
        }
        for (Bounty bounty : bounties.values()) {
            UUID targetUuid = bounty.getTargetUuid();
            String name = getDisplayName(targetUuid);
            TablistManager.SkinTexture texture = plugin.getPlayerSkinManager().resolveSkinTexture(targetUuid, name);
            if (texture == null) {
                plugin.getPlayerSkinManager().resolveSkinTextureAsync(targetUuid, name, null);
            }
        }
    }

    public Bounty getBounty(UUID targetUuid) {
        return targetUuid == null ? null : bounties.get(targetUuid);
    }

    public boolean hasBounty(UUID targetUuid) {
        return targetUuid != null && bounties.containsKey(targetUuid);
    }

    public Collection<Bounty> getAllBounties() {
        return bounties.values();
    }

    public UUID resolvePlayerUuid(CommandSender viewer, String input) {
        if (input == null || input.isBlank()) {
            return null;
        }

        Player online = plugin.getHideManager().findOnlinePlayer(viewer, input);
        if (online != null) {
            return online.getUniqueId();
        }
        var hiddenState = plugin.getHideManager().findState(input);
        if (hiddenState != null
                && (hiddenState.alias().equalsIgnoreCase(input)
                || plugin.getHideManager().canSeeRealIdentity(viewer))) {
            return hiddenState.playerUuid();
        }

        UUID storedUuid = plugin.getDatabaseManager().findPlayerUuidByUsername(input);
        if (storedUuid != null) {
            if (plugin.getHideManager().isHidden(storedUuid)
                    && !plugin.getHideManager().canSeeRealIdentity(viewer)) {
                return null;
            }
            return storedUuid;
        }

        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(input);
        if (offlinePlayer.isOnline() || offlinePlayer.hasPlayedBefore()) {
            return offlinePlayer.getUniqueId();
        }

        return null;
    }

    public String getDisplayName(UUID playerUuid) {
        if (playerUuid == null) {
            return "unknown";
        }

        if (plugin.getHideManager() != null) {
            return plugin.getHideManager().publicName(playerUuid);
        }

        Player online = Bukkit.getPlayer(playerUuid);
        if (online != null) {
            return online.getName();
        }

        String storedName = plugin.getDatabaseManager().getLastKnownUsername(playerUuid);
        if (storedName != null && !storedName.isBlank()) {
            return storedName;
        }

        return "unknown";
    }

    public PlacementResult placeBounty(Player placer, UUID targetUuid, double amount) {
        if (placer.getUniqueId().equals(targetUuid)) {
            return PlacementResult.FAILED_SELF;
        }

        PlayerData placerData = plugin.getPlayerDataManager().get(placer);
        if (placerData == null || !plugin.getEconomyManager().has(placer, amount)) {
            return PlacementResult.FAILED_FUNDS;
        }

        var withdrawResult = plugin.getEconomyManager().withdraw(placer, amount, EconomyReason.BOUNTY_PLACE);
        if (!withdrawResult.success()) {
            return PlacementResult.FAILED_FUNDS;
        }

        // Added in the database rather than from this server's copy, so a bounty another server
        // raised a moment ago is not overwritten.
        double total = plugin.getDatabaseManager().addToBounty(targetUuid, amount, placer.getUniqueId());
        if (total < 0D) {
            plugin.getEconomyManager().deposit(placer, amount, EconomyReason.BOUNTY_REFUND);
            return PlacementResult.FAILED_FUNDS;
        }
        PlacementResult result = total > amount + 1e-6 ? PlacementResult.INCREASED : PlacementResult.NEW;
        Bounty existing = bounties.get(targetUuid);
        if (existing != null) {
            existing.addAmount(total - existing.getAmount());
            existing.setPlacerUuid(placer.getUniqueId());
        } else {
            bounties.put(targetUuid, new Bounty(targetUuid, total, placer.getUniqueId()));
        }
        announce(targetUuid);

        if (plugin.getPlayerSkinManager() != null) {
            String name = getDisplayName(targetUuid);
            TablistManager.SkinTexture texture = plugin.getPlayerSkinManager().resolveSkinTexture(targetUuid, name);
            if (texture == null) {
                plugin.getPlayerSkinManager().resolveSkinTextureAsync(targetUuid, name, null);
            }
        }

        notifyTarget(placer, targetUuid, amount);
        broadcastPlacement(targetUuid, amount, result);
        return result;
    }

    private void notifyTarget(Player placer, UUID targetUuid, double amount) {
        Player target = Bukkit.getPlayer(targetUuid);
        if (target == null) {
            return;
        }

        PlayerData targetData = plugin.getPlayerDataManager().get(target);
        if (targetData == null || targetData.isBountyAlertsEnabled()) {
            Viewer.tell(target, () -> plugin.getConfigManager().getMessage("BOUNTY.ALERT",
                    "{who}", plugin.getHideManager().publicName(placer),
                    "{price}", NumberUtils.format(amount),
                    "{price_formatted}", plugin.getCurrencyManager().formatMoney(amount)));
        }
    }

    private void broadcastPlacement(UUID targetUuid, double amount, PlacementResult result) {
        String messageKey = result == PlacementResult.NEW ? "BOUNTY.NEW" : "BOUNTY.INCREASED";
        Supplier<String> message = () -> plugin.getConfigManager().getMessage(messageKey,
                "{player}", getDisplayName(targetUuid),
                "{price}", NumberUtils.format(amount),
                "{price_formatted}", plugin.getCurrencyManager().formatMoney(amount));

        for (Player online : Bukkit.getOnlinePlayers()) {
            PlayerData data = plugin.getPlayerDataManager().get(online);
            if (data == null || data.isBountyAlertsEnabled()) {
                Viewer.tell(online, message);
            }
        }
    }

    public double claimBounty(Player killer, UUID targetUuid) {
        Bounty bounty = bounties.get(targetUuid);
        if (bounty == null) {
            return 0;
        }

        // Taken from the database first: whatever it holds now is the reward, and no other server
        // can pay the same bounty out a second time.
        double amount = plugin.getDatabaseManager().takeBounty(targetUuid);
        bounties.remove(targetUuid);
        announce(targetUuid);
        if (amount <= 0D) {
            return 0;
        }

        var depositResult = plugin.getEconomyManager().deposit(killer, amount, EconomyReason.BOUNTY_REWARD);
        if (!depositResult.success()) {
            double restored = plugin.getDatabaseManager().addToBounty(targetUuid, amount, bounty.getPlacerUuid());
            if (restored > 0D) {
                bounties.put(targetUuid, new Bounty(targetUuid, restored, bounty.getPlacerUuid()));
            }
            announce(targetUuid);
            return 0;
        }
        return amount;
    }

    public void removeBounty(UUID targetUuid) {
        bounties.remove(targetUuid);
        plugin.getDatabaseManager().deleteBounty(targetUuid);
        announce(targetUuid);
    }

    /** Takes another server's change to one bounty from the database. */
    public void reloadBounty(UUID targetUuid) {
        if (targetUuid == null) {
            return;
        }
        Bounty stored = plugin.getDatabaseManager().loadBounty(targetUuid);
        if (stored == null) {
            bounties.remove(targetUuid);
        } else {
            bounties.put(targetUuid, stored);
        }
    }

    private void announce(UUID targetUuid) {
        if (plugin.getCrossServerManager() != null) {
            plugin.getCrossServerManager().announceBountyChanged(targetUuid);
        }
    }

    public boolean isExcludedWorld(String worldName) {
        return plugin.getConfigManager().getConfig()
                .getStringList("BOUNTY.SKIPPED-WORLDS")
                .contains(worldName);
    }

    public void clearAll() {
        bounties.clear();
    }
}
