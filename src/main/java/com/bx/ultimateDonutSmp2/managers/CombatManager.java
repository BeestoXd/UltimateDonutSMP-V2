package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.CommandLabelUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CombatManager {

    private final UltimateDonutSmp2 plugin;
    /** UUID → expiry time in millis */
    private final Map<UUID, Long> combatMap = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> tasks = new ConcurrentHashMap<>();

    public CombatManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public void tag(Player player) {
        if (!isEnabled()) return;
        long cooldownMillis = getCooldownSeconds() * 1000L;
        combatMap.put(player.getUniqueId(), System.currentTimeMillis() + cooldownMillis);
        startCountdown(player);

        if (plugin.getTeleportManager() != null && plugin.getTeleportManager().hasPending(player.getUniqueId())) {
            plugin.getTeleportManager().cancel(player.getUniqueId());
            PlayerSettingUtils.clearActionBar(player);
            String cancelMsg = plugin.getConfigManager().getMessageOrDefault("TELEPORT.CANCELED", "&cTeleport cancelled.");
            player.sendMessage(ColorUtils.toComponent(cancelMsg));
            SoundUtils.play(player, plugin.getConfigManager().getSound("TELEPORT.CANCELLED"));
        }
        if (plugin.getRtpManager() != null && plugin.getRtpManager().hasActiveRtpFlow(player.getUniqueId())) {
            plugin.getRtpManager().clearSearch(player.getUniqueId());
            plugin.getRtpManager().removeFromQueue(player.getUniqueId());
        }
        if (plugin.getRtpQueueManager() != null && plugin.getRtpQueueManager().isInQueue(player.getUniqueId())) {
            plugin.getRtpQueueManager().leave(player);
        }

        if (player.getAllowFlight()
                && player.getGameMode() != org.bukkit.GameMode.CREATIVE
                && player.getGameMode() != org.bukkit.GameMode.SPECTATOR) {
            if (plugin.getConfigManager().getConfig().getBoolean("FLY-SYSTEM.AUTO-DISABLE-OUTSIDE", true)) {
                if (!PermissionUtils.has(player, "ultimatedonutsmp2.staff.fly")) {
                    player.setFlying(false);
                    player.setAllowFlight(false);
                    String msg = plugin.getConfigManager().getMessageOrDefault(
                            "FLY.PLAYER_DISABLED",
                            "&c✗ &7Flight deactivated because you left the allowed area or entered combat."
                    );
                    player.sendMessage(ColorUtils.toComponent(msg));
                }
            }
        }
    }

    private void startCountdown(Player player) {
        UUID uuid = player.getUniqueId();
        BukkitTask old = tasks.remove(uuid);
        if (old != null) old.cancel();

        if (plugin.getSpigotScheduler() == null) {
            return;
        }

        BukkitTask task = plugin.getSpigotScheduler().runEntityTimer(player, () -> {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !isInCombat(uuid)) {
                BukkitTask t = tasks.remove(uuid);
                if (t != null) t.cancel();
                return;
            }
            if (!showsCombatTimer(profileOf(p))) {
                return;
            }
            long remaining = getRemainingSeconds(uuid);
            String format = LanguageManager.translateBuiltInText(plugin.getConfigManager().getConfig()
                    .getString("COMBAT-TAG.ACTIONBAR-TEXT", "&fIn combat, &b${time}s &fleft"))
                    .replace("${time}", String.valueOf(remaining))
                    .replace("{time}", String.valueOf(remaining));
            PlayerSettingUtils.sendActionBar(plugin, p, ColorUtils.toComponent(format));
        }, 0L, 20L);
        if (task != null) {
            tasks.put(uuid, task);
        }
    }

    /**
     * Whether the countdown should be drawn for this player.
     *
     * <p>The tag itself is unaffected: a player who hides the timer is still in combat, still has
     * their commands blocked, and still dies on logout where the server turns that on. A player the
     * plugin has no profile for keeps seeing it, so the timer never goes missing by accident.</p>
     */
    static boolean showsCombatTimer(PlayerData data) {
        return data == null || data.isCombatTimerEnabled();
    }

    private PlayerData profileOf(Player player) {
        return plugin.getPlayerDataManager() == null ? null : plugin.getPlayerDataManager().get(player);
    }

    public void clearTag(UUID uuid) {
        combatMap.remove(uuid);
        BukkitTask task = tasks.remove(uuid);
        if (task != null) task.cancel();
        Player p = Bukkit.getPlayer(uuid);
        if (p != null) PlayerSettingUtils.clearActionBar(p);
    }

    public boolean isInCombat(UUID uuid) {
        Long expiry = combatMap.get(uuid);
        if (expiry == null) return false;
        if (System.currentTimeMillis() >= expiry) {
            clearTag(uuid);
            return false;
        }
        return true;
    }

    public long getRemainingSeconds(UUID uuid) {
        Long expiry = combatMap.get(uuid);
        if (expiry == null) return 0;
        return remainingSeconds(expiry, System.currentTimeMillis());
    }

    /**
     * Rounds the leftover millis up, so a tag with 19.95 seconds on it still reads 20. The action
     * bar draws its first frame a tick after the expiry is stamped, so truncating here opened a
     * twenty second tag on 19 and finished on a second of 0 while the player was still tagged.
     */
    static long remainingSeconds(long expiryMillis, long nowMillis) {
        long remainingMillis = expiryMillis - nowMillis;
        return remainingMillis <= 0L ? 0L : (remainingMillis + 999L) / 1000L;
    }

    public boolean isEnabled() {
        return plugin.getFeatureManager().isEnabled(FeatureManager.Feature.COMBAT)
                && plugin.getConfigManager().getConfig()
                .getBoolean("COMBAT-TAG.ENABLED", true);
    }

    public int getCooldownSeconds() {
        return plugin.getConfigManager().getConfig()
                .getInt("COMBAT-TAG.SECONDS", 16);
    }

    public boolean isKillOnLogoutEnabled() {
        return plugin.getConfigManager().getConfig()
                .getBoolean("COMBAT-TAG.KILL-ON-LOGOUT", false);
    }

    /** Shown to a player who comes back after dying for logging out in combat. */
    public String getLogoutTitle() {
        return LanguageManager.translateBuiltInText(plugin.getConfigManager().getConfig()
                .getString("COMBAT-TAG.LOGOUT-TITLE", "&cYou died"));
    }

    public String getLogoutSubtitle() {
        return LanguageManager.translateBuiltInText(plugin.getConfigManager().getConfig()
                .getString("COMBAT-TAG.LOGOUT-SUBTITLE", "&fYou logged out in combat"));
    }

    public boolean isMobCombatEnabled() {
        return plugin.getConfigManager().getConfig()
                .getBoolean("COMBAT-TAG.TAG-FROM-MOBS", false);
    }

    public boolean isEnderCrystalCombatEnabled() {
        return plugin.getConfigManager().getConfig()
                .getBoolean("COMBAT-TAG.TAG-FROM-CRYSTAL", true);
    }

    public boolean isEnderPearlCombatEnabled() {
        return plugin.getConfigManager().getConfig()
                .getBoolean("COMBAT-TAG.TAG-FROM-PEARL", true);
    }

    public boolean isRespawnAnchorCombatEnabled() {
        return plugin.getConfigManager().getConfig()
                .getBoolean("COMBAT-TAG.TAG-FROM-ANCHOR", true);
    }

    public boolean isBlockedCommand(String command) {
        return isBlockedCommand(command, plugin.getConfigManager().getConfig()
                .getStringList("COMBAT-TAG.BLOCKED-COMMANDS"));
    }

    /**
     * Matches a preprocess token against the combat block list.
     *
     * <p>Bukkit keeps a {@code plugin:} prefix on the token when the player types
     * {@code /plugin:tpa}. The list is written as {@code /tpa}, so that prefix is removed
     * before comparing. Arguments after the first space stay attached, which is how a
     * listed subcommand such as {@code /tpa accept} stays narrower than {@code /tpa}.</p>
     */
    static boolean isBlockedCommand(String command, List<String> blockedCommands) {
        if (command == null || blockedCommands == null) {
            return false;
        }
        String typed = withoutPluginNamespace(command);
        for (String blocked : blockedCommands) {
            if (blocked == null) {
                continue;
            }
            String normalized = withoutPluginNamespace(blocked);
            if (typed.equals(normalized) || typed.startsWith(normalized + " ")) {
                return true;
            }
        }
        return false;
    }

    private static String withoutPluginNamespace(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        int space = value.indexOf(' ');
        String token = space < 0 ? value : value.substring(0, space);
        String rest = space < 0 ? "" : value.substring(space);

        boolean slash = token.startsWith("/");
        String body = slash ? token.substring(1) : token;
        if (body.isEmpty()) {
            return value;
        }
        String label = CommandLabelUtils.normalizeLabel(body);
        if (label.isEmpty()) {
            return value;
        }
        return (slash ? "/" : "") + label + rest;
    }

    public boolean isExcludedWorld(String worldName) {
        return plugin.getConfigManager().getConfig()
                .getStringList("COMBAT-TAG.SKIPPED-WORLDS")
                .contains(worldName);
    }

    public String getBlockMessage() {
        return plugin.getConfigManager().getConfig()
                .getString("COMBAT-TAG.DENY-MESSAGE",
                        "&cThat command has to wait until you are out of combat.");
    }
}
