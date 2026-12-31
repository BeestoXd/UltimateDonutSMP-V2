package com.bx.ultimateDonutSmp2.listeners;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.Team;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.TitleUtils;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.projectiles.ProjectileSource;

import java.util.UUID;

public class CombatListener implements Listener {

    enum DamageSource {
        PLAYER,
        MOB,
        ENDER_CRYSTAL,
        OTHER
    }

    /** Long enough for the world to be on the screen again. */
    private static final long LOGOUT_TITLE_DELAY_TICKS = 10L;

    private final UltimateDonutSmp2 plugin;

    public CombatListener(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!plugin.getCombatManager().isEnabled()) return;
        if (!(event.getEntity() instanceof Player victim)) return;

        DamageSource source = resolveDamageSource(event.getDamager());
        if (!shouldTagVictim(
                source,
                plugin.getCombatManager().isMobCombatEnabled(),
                plugin.getCombatManager().isEnderCrystalCombatEnabled()
        )) return;

        Player attacker = resolvePlayerAttacker(event.getDamager());
        if (shouldBypassGlobalCombat(attacker, victim)) return;

        if (plugin.getCombatManager().isExcludedWorld(victim.getWorld().getName())) return;

        if (attacker != null && !attacker.getUniqueId().equals(victim.getUniqueId())
                && plugin.getTeamManager().areTeammates(attacker.getUniqueId(), victim.getUniqueId())) {
            Team team = plugin.getTeamManager().getTeam(attacker);
            if (team != null && !team.isFriendlyFireEnabled()) {
                event.setCancelled(true);
                return;
            }
        }

        plugin.getCombatManager().tag(victim);
        if (attacker != null) plugin.getCombatManager().tag(attacker);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRespawnAnchorDamage(EntityDamageByBlockEvent event) {
        if (!plugin.getCombatManager().isEnabled()
                || !plugin.getCombatManager().isRespawnAnchorCombatEnabled()
                || !(event.getEntity() instanceof Player victim)
                || !isRespawnAnchorDamage(event)
                || shouldBypassGlobalCombat(null, victim)
                || plugin.getCombatManager().isExcludedWorld(victim.getWorld().getName())) {
            return;
        }

        plugin.getCombatManager().tag(victim);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnderPearlTeleport(PlayerTeleportEvent event) {
        if (!plugin.getCombatManager().isEnabled()
                || !plugin.getCombatManager().isEnderPearlCombatEnabled()
                || event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) {
            return;
        }

        Player player = event.getPlayer();
        if (shouldBypassGlobalCombat(null, player)
                || plugin.getCombatManager().isExcludedWorld(player.getWorld().getName())) {
            return;
        }

        plugin.getCombatManager().tag(player);
    }

    static boolean shouldTagVictim(DamageSource source, boolean mobsEnabled, boolean enderCrystalsEnabled) {
        return switch (source) {
            case PLAYER -> true;
            case MOB -> mobsEnabled;
            case ENDER_CRYSTAL -> enderCrystalsEnabled;
            case OTHER -> false;
        };
    }

    private DamageSource resolveDamageSource(Entity damager) {
        if (damager instanceof EnderCrystal) {
            return DamageSource.ENDER_CRYSTAL;
        }
        if (damager instanceof EnderPearl) {
            return plugin.getCombatManager().isEnderPearlCombatEnabled() ? DamageSource.PLAYER : DamageSource.OTHER;
        }
        if (resolvePlayerAttacker(damager) != null) {
            return DamageSource.PLAYER;
        }
        if (damager instanceof LivingEntity) {
            return DamageSource.MOB;
        }
        if (damager instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();
            if (shooter instanceof LivingEntity) {
                return DamageSource.MOB;
            }
        }
        return DamageSource.OTHER;
    }

    private Player resolvePlayerAttacker(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile && !(damager instanceof EnderPearl) && projectile.getShooter() instanceof Player player) {
            return player;
        }
        return null;
    }

    private boolean isRespawnAnchorDamage(EntityDamageByBlockEvent event) {
        Block damager = event.getDamager();
        if (damager != null && damager.getType() == Material.RESPAWN_ANCHOR) {
            return true;
        }
        BlockState state = event.getDamagerBlockState();
        return state != null && state.getType() == Material.RESPAWN_ANCHOR;
    }

    private boolean shouldBypassGlobalCombat(Player attacker, Player victim) {
        if (plugin.getDuelManager() != null && plugin.getDuelManager().shouldBypassGlobalCombat(attacker, victim)) {
            return true;
        }
        return plugin.getFfaManager() != null && plugin.getFfaManager().shouldBypassGlobalCombat(attacker, victim);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!plugin.getCombatManager().isEnabled()) return;
        Player player = event.getPlayer();
        if (!plugin.getCombatManager().isInCombat(player.getUniqueId())) return;
        if (plugin.getCombatManager().isExcludedWorld(player.getWorld().getName())) return;

        String cmd = event.getMessage().split(" ")[0].toLowerCase();
        if (plugin.getCombatManager().isBlockedCommand(cmd)) {
            event.setCancelled(true);
            String msg = plugin.getConfigManager().getConfig()
                    .getString("COMBAT-TAG.DENY-MESSAGE",
                            "&cThat command has to wait until you are out of combat.");
            player.sendMessage(ColorUtils.toComponent(msg));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getCombatManager().isEnabled()) return;
        if (!plugin.getCombatManager().isKillOnLogoutEnabled()) return;
        if (player.isDead()) return;
        if (plugin.getCombatManager().isExcludedWorld(player.getWorld().getName())) return;
        if (!plugin.getCombatManager().isInCombat(player.getUniqueId())) return;
        if (isHandledBySpecialCombatSession(player)) return;

        player.setHealth(0.0D);
        if (player.isDead()) {
            // Kept with the player's own data, so the title still comes after a restart.
            player.getPersistentDataContainer().set(diedOnLogout(), PersistentDataType.BYTE, (byte) 1);
        }
    }

    /** Somebody another plugin respawned on joining never sees the death screen. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (!event.getPlayer().isDead()) {
            explainLogoutDeath(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        explainLogoutDeath(event.getPlayer());
    }

    /** Tells a player who died for logging out in combat why they died, once they can see it. */
    private void explainLogoutDeath(Player player) {
        if (!player.getPersistentDataContainer().has(diedOnLogout(), PersistentDataType.BYTE)) {
            return;
        }
        plugin.getSpigotScheduler().runEntityLater(player, () -> {
            if (!player.isOnline() || player.isDead()) {
                return;
            }
            player.getPersistentDataContainer().remove(diedOnLogout());
            String title = plugin.getCombatManager().getLogoutTitle();
            String subtitle = plugin.getCombatManager().getLogoutSubtitle();
            if (!title.isBlank() || !subtitle.isBlank()) {
                TitleUtils.sendTitle(player, title, subtitle);
            }
        }, LOGOUT_TITLE_DELAY_TICKS);
    }

    private NamespacedKey diedOnLogout() {
        return new NamespacedKey(plugin, "died_on_combat_logout");
    }

    private boolean isHandledBySpecialCombatSession(Player player) {
        UUID uuid = player.getUniqueId();
        if (plugin.getDuelManager() != null
                && (plugin.getDuelManager().isInQueue(uuid)
                || plugin.getDuelManager().isInDuel(uuid)
                || plugin.getDuelManager().isTransitioning(uuid))) {
            return true;
        }

        return plugin.getFfaManager() != null && plugin.getFfaManager().isInSession(uuid);
    }
}
