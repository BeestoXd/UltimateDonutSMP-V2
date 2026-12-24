package com.bx.ultimateDonutSmp2.listeners;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.FeatureManager;
import com.bx.ultimateDonutSmp2.managers.ShardManager;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.ThreeChoice;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.UUID;

public class PlayerDeathListener implements Listener {

    private final UltimateDonutSmp2 plugin;

    public PlayerDeathListener(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        PlayerData victimData = plugin.getPlayerDataManager().get(victim);
        // Folia: none of this may be allowed to throw, otherwise the duel death below never runs
        // and the player stays locked in the duel (every command blocked).
        try {
            if (plugin.getHideManager() != null) {
                plugin.getHideManager().clearNametag(victim.getUniqueId());
            }
            if (plugin.getTPAManager() != null) {
                plugin.getTPAManager().disableTpautoOnDeath(victim);
            }

            if (victimData != null) {
                if (victimData.isDestroyPearlOnDeath()) {
                    for (org.bukkit.World world : org.bukkit.Bukkit.getWorlds()) {
                        for (org.bukkit.entity.EnderPearl pearl : world.getEntitiesByClass(org.bukkit.entity.EnderPearl.class)) {
                            if (victim.equals(pearl.getShooter())) {
                                pearl.remove();
                            }
                        }
                    }
                } else if (plugin.getEnderPearlManager() != null) {
                    plugin.getEnderPearlManager().handlePlayerDeath(victim);
                }
            }
        } catch (RuntimeException exception) {
            plugin.getLogger().warning("Death pre-processing failed for " + victim.getName() + ": " + exception);
        }

        if (plugin.getDuelManager() != null && plugin.getDuelManager().handleDuelDeath(event)) {
            return;
        }

        boolean ffaHandled = plugin.getFfaManager() != null && plugin.getFfaManager().handleDeath(event);
        plugin.getStaffModeManager().handleDeath(event);
        String deathMsg = buildDeathMessage(event, victim, killer);
        if (ffaHandled) {
            event.setDeathMessage(deathMsg);
            return;
        }

        if (victimData != null) {
            victimData.addDeath();
            victimData.resetKillStreak();
        }

        String locationStr = String.format("%s (%d, %d, %d)",
                victim.getWorld().getName(),
                victim.getLocation().getBlockX(),
                victim.getLocation().getBlockY(),
                victim.getLocation().getBlockZ());
        String cleanDeathMsg = deathMsg != null ? ColorUtils.strip(deathMsg) : "";

        if (killer != null && !killer.equals(victim)) {
            PlayerData killerData = plugin.getPlayerDataManager().get(killer);
            if (killerData != null) {
                killerData.addKill();
                killerData.addKillStreak();
                if (plugin.getFeatureManager().isEnabled(FeatureManager.Feature.SHARDS)) {
                    if (plugin.getShardManager().tryClaimKillReward(killer.getUniqueId(), victim.getUniqueId())) {
                        long multiplier = plugin.getShardManager().getKillMultiplier(killer.getUniqueId());
                        long shardsPerKill = ShardManager.applyMultiplier(
                                plugin.getShardManager().rollKillReward(), multiplier);
                        plugin.getShardManager().giveShards(killer, shardsPerKill, false);
                        plugin.getShardManager().sendKillRewardFeedback(killer, shardsPerKill, multiplier);
                    } else {
                        plugin.getShardManager().sendKillRewardCooldownFeedback(killer, victim.getUniqueId());
                    }
                }
            }

            plugin.getPlayerLogsManager().log(
                    victim.getUniqueId(),
                    victim.getName(),
                    "deaths",
                    "PVP_DEATH",
                    "Killed by " + killer.getName() + " at " + locationStr + (cleanDeathMsg.isEmpty() ? "" : " | " + cleanDeathMsg)
            );

            plugin.getPlayerLogsManager().log(
                    killer.getUniqueId(),
                    killer.getName(),
                    "deaths",
                    "PVP_KILL",
                    "Killed " + victim.getName() + " at " + locationStr + (cleanDeathMsg.isEmpty() ? "" : " | " + cleanDeathMsg)
            );

            if (plugin.getFeatureManager().isEnabled(FeatureManager.Feature.BOUNTY)
                    && plugin.getBountyManager().hasBounty(victim.getUniqueId()) && !plugin.getBountyManager()
                    .isExcludedWorld(victim.getWorld().getName())) {
                double amount = plugin.getBountyManager().claimBounty(killer, victim.getUniqueId());
                if (amount > 0) {
                    String msg = plugin.getConfigManager().getMessage("BOUNTY.COLLECTED",
                            "{amount}", NumberUtils.format(amount),
                            "{amount_formatted}", plugin.getCurrencyManager().formatMoney(amount),
                            "{player}", plugin.getHideManager().publicName(victim));
                    killer.sendMessage(ColorUtils.toComponent(msg));
                }
            }
        } else {
            EntityDamageEvent damageCause = victim.getLastDamageCause();
            String causeName = damageCause != null ? damageCause.getCause().name() : "UNKNOWN";
            plugin.getPlayerLogsManager().log(
                    victim.getUniqueId(),
                    victim.getName(),
                    "deaths",
                    "DEATH",
                    "Died from " + causeName + " at " + locationStr + (cleanDeathMsg.isEmpty() ? "" : " | " + cleanDeathMsg)
            );
        }

        event.setDeathMessage(null);
        if (plugin.getConfigManager().getDeathMessages()
                .getBoolean("MESSAGES.ENABLED", true)) {
            final String finalDeathMsg = deathMsg;
            UUID victimId = victim.getUniqueId();
            UUID killerId = killer == null ? victimId : killer.getUniqueId();
            plugin.getSpigotScheduler().forEachOnlinePlayer(p -> {
                PlayerData receiverData = plugin.getPlayerDataManager().get(p);
                ThreeChoice choice = receiverData == null ? null : receiverData.getDeathMessagesChoice();
                if (PlayerSettingUtils.showsMessageAbout(plugin, choice, p.getUniqueId(), victimId)
                        || PlayerSettingUtils.showsMessageAbout(plugin, choice, p.getUniqueId(), killerId)) {
                    p.sendMessage(ColorUtils.toComponent(finalDeathMsg));
                }
            });
            // Clearing the vanilla message above also takes the death out of the server log, which
            // is where an owner looks when nobody was online to read the chat line.
            org.bukkit.Bukkit.getConsoleSender().sendMessage(finalDeathMsg);
        }

        plugin.getCombatManager().clearTag(victim.getUniqueId());
        plugin.getRtpZoneManager().clearState(victim);
    }

    private String buildDeathMessage(PlayerDeathEvent event, Player victim, Player killer) {
        if (killer != null && !killer.equals(victim)) {
            return buildPlayerKillMessage(victim, killer);
        }

        FileConfiguration cfg = plugin.getConfigManager().getDeathMessages();
        String prefix = cfg.getString("MESSAGES.PREFIX", "&c\u2620 ");
        EntityDamageEvent damageCause = event.getEntity().getLastDamageCause();
        String cause = damageCause != null
                ? damageCause.getCause().name()
                : "DEFAULT";
        String killerName = resolveNonPlayerKillerName(damageCause, victim);
        boolean hasNonPlayerKiller = killerName != null;

        String template = switch (cause) {
            case "BLOCK_EXPLOSION" -> cfg.getString("MESSAGES.BLOCK-EXPLOSION", "{player} did not outrun the explosion");
            case "CONTACT" -> cfg.getString("MESSAGES.CONTACT", "{player} was pricked");
            case "DROWNING" -> hasNonPlayerKiller
                    ? cfg.getString("MESSAGES.DROWNING.BY-PLAYER", "{player} drowned escaping {killer}")
                    : cfg.getString("MESSAGES.DROWNING.ALONE", "{player} ran out of air");
            case "ENTITY_ATTACK" -> cfg.getString("MESSAGES.ENTITY-ATTACK", "{player} lost a fight against {killer}");
            case "FALL" -> hasNonPlayerKiller
                    ? cfg.getString("MESSAGES.FALL.BY-PLAYER", "{player} was sent over the edge by {killer}")
                    : cfg.getString("MESSAGES.FALL.ALONE", "{player} misjudged the drop");
            case "FALLING_BLOCK" -> cfg.getString("MESSAGES.FALLING-BLOCK", "{player} was squashed");
            case "FIRE" -> hasNonPlayerKiller
                    ? cfg.getString("MESSAGES.FIRE.BY-PLAYER", "{player} backed into the flames in front of {killer}")
                    : cfg.getString("MESSAGES.FIRE.ALONE", "{player} stepped into the flames");
            case "FIRE_TICK" -> hasNonPlayerKiller
                    ? cfg.getString("MESSAGES.FIRE-TICK.BY-PLAYER", "{player} burned while fighting {killer}")
                    : cfg.getString("MESSAGES.FIRE-TICK.ALONE", "{player} could not put out the fire");
            case "LAVA" -> hasNonPlayerKiller
                    ? cfg.getString("MESSAGES.LAVA.BY-PLAYER", "{player} tried to swim in lava escaping {killer}")
                    : cfg.getString("MESSAGES.LAVA.ALONE", "{player} went for a dip in lava");
            case "LIGHTNING" -> cfg.getString("MESSAGES.LIGHTNING", "{player} got struck by lightning");
            case "POISON" -> cfg.getString("MESSAGES.POISON", "{player} did not survive the poison");
            case "PROJECTILE" -> hasNonPlayerKiller
                    ? cfg.getString("MESSAGES.PROJECTILE.BY-PLAYER", "{player} was hit from a distance by {killer}")
                    : cfg.getString("MESSAGES.PROJECTILE.ALONE", "{player} was hit from a distance");
            case "STARVATION" -> cfg.getString("MESSAGES.STARVATION", "{player} forgot to eat");
            case "SUFFOCATION" -> cfg.getString("MESSAGES.SUFFOCATION", "{player} had no room left to breathe");
            case "SUICIDE" -> cfg.getString("MESSAGES.SUICIDE", "{player} took their own life");
            case "THORNS" -> cfg.getString("MESSAGES.THORNS", "{player} found out what thorns do");
            case "VOID" -> hasNonPlayerKiller
                    ? cfg.getString("MESSAGES.VOID.BY-PLAYER", "{killer} showed {player} the way into the void")
                    : cfg.getString("MESSAGES.VOID.ALONE", "{player} left the world through the bottom");
            case "WITHER" -> cfg.getString("MESSAGES.WITHER", "{player} crumbled to dust");
            case "ENTITY_EXPLOSION" -> hasNonPlayerKiller
                    ? cfg.getString("MESSAGES.ENTITY-EXPLOSION.BY-PLAYER", "{player} did not outrun the explosion of {killer}")
                    : cfg.getString("MESSAGES.ENTITY-EXPLOSION.ALONE", "{player} did not outrun the explosion");
            default -> cfg.getString("MESSAGES.DEFAULT", "{player} did not make it");
        };

        String msg = template
                .replace("{player}", plugin.getHideManager().publicName(victim))
                .replace("{killer}", killerName != null ? killerName : "unknown");

        return ColorUtils.colorize(prefix + msg);
    }

    private String resolveNonPlayerKillerName(EntityDamageEvent damageCause, Player victim) {
        if (!(damageCause instanceof EntityDamageByEntityEvent entityDamage)) {
            return null;
        }

        Entity damager = entityDamage.getDamager();
        if (damager instanceof Player) {
            return null;
        }

        if (damager instanceof Projectile projectile) {
            if (projectile.getShooter() instanceof Entity shooter
                    && !(shooter instanceof Player)
                    && !shooter.equals(victim)) {
                return safeEntityName(shooter);
            }
            return null;
        }

        if (!damager.equals(victim)) {
            return safeEntityName(damager);
        }

        return null;
    }

    private String safeEntityName(Entity entity) {
        if (entity == null) {
            return "unknown";
        }

        String name = entity.getName();
        return name == null || name.isBlank() ? entity.getType().name() : name;
    }

    private String buildPlayerKillMessage(Player victim, Player killer) {
        String victimName = victim == null ? "unknown" : plugin.getHideManager().publicName(victim);
        String killerName = killer == null ? "unknown" : plugin.getHideManager().publicName(killer);
        return ColorUtils.colorize("&c\u2620 " + victimName + " lost a fight against " + killerName);
    }
}
