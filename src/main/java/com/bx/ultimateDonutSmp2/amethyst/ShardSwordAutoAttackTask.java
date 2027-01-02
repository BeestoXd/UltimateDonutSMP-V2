package com.bx.ultimateDonutSmp2.amethyst;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.FeatureManager;
import com.bx.ultimateDonutSmp2.utils.PermissionUtils;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Periodically swings a held Shard Sword at nearby mobs so players can AFK at mob farms.
 * Runs silently with no chat spam on attack.
 */
public class ShardSwordAutoAttackTask implements Runnable {

    private static final long TICK_PERIOD = 5L;

    private final UltimateDonutSmp2 plugin;
    private final AmethystToolsManager manager;
    private final LongSupplier clockMs;
    private final Map<UUID, Long> lastAttackMs = new ConcurrentHashMap<>();

    ShardSwordAutoAttackTask(UltimateDonutSmp2 plugin) {
        this(plugin, plugin.getAmethystToolsManager(), System::currentTimeMillis);
    }

    ShardSwordAutoAttackTask(UltimateDonutSmp2 plugin, AmethystToolsManager manager, LongSupplier clockMs) {
        this.plugin = plugin;
        this.manager = manager;
        this.clockMs = clockMs;
    }

    public static void start(UltimateDonutSmp2 plugin) {
        plugin.getSpigotScheduler().runGlobalTimer(new ShardSwordAutoAttackTask(plugin), TICK_PERIOD, TICK_PERIOD);
    }

    @Override
    public void run() {
        if (!plugin.getFeatureManager().isEnabled(FeatureManager.Feature.AMETHYST_TOOLS)) {
            return;
        }
        plugin.getSpigotScheduler().forEachOnlinePlayer(this::tickPlayer);
    }

    void tickPlayer(Player player) {
        if (player == null || !player.isOnline() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        ItemStack held = player.getInventory().getItemInMainHand();
        if (!manager.isAmethystTool(held) || manager.getToolType(held) != AmethystToolType.SHARD_SWORD) {
            return;
        }

        if (held.getAmount() > 1) {
            if (AmethystToolsListener.shouldManageInventory(player.getGameMode())) {
                manager.sanitizeHeldItem(player, false);
            }
            return;
        }

        if (!manager.hasValidSignature(held)) {
            return;
        }

        if (manager.isExcludedWorld(player.getWorld().getName())) {
            return;
        }

        if (manager.isExpired(held)) {
            manager.expireItemInSlot(player, player.getInventory().getHeldItemSlot());
            return;
        }

        String permission = manager.getToolPermission(AmethystToolType.SHARD_SWORD);
        if (!permission.isBlank() && !PermissionUtils.has(player, permission)) {
            return;
        }

        if (!manager.isOwnedBy(player, held)) {
            return;
        }

        long intervalMs = Math.max(250L, manager.getShardSwordAttackIntervalTicks() * 50L);
        long now = clockMs.getAsLong();
        Long last = lastAttackMs.get(player.getUniqueId());
        if (last != null && now - last < intervalMs) {
            return;
        }

        double range = manager.getShardSwordRange();
        List<Entity> nearby = player.getNearbyEntities(range, range, range);
        List<Mob> targets = selectTargets(
                player,
                nearby,
                range,
                manager.getShardSwordMaxTargets(),
                manager.isShardSwordOnlyHostile(),
                manager.isShardSwordIgnoreTamed(),
                manager.isShardSwordIgnoreNamed(),
                manager.isShardSwordRequireLineOfSight(),
                manager.getShardSwordSkippedMobs()
        );
        if (targets.isEmpty()) {
            return;
        }

        lastAttackMs.put(player.getUniqueId(), now);
        manager.suppressVisualSync(player.getUniqueId(), Math.max(1500L, intervalMs * 2L));
        player.swingMainHand();
        for (Mob target : targets) {
            if (target.isValid() && !target.isDead()) {
                player.attack(target);
            }
        }
    }

    static List<Mob> selectTargets(
            Player player,
            List<Entity> nearby,
            double range,
            int maxTargets,
            boolean onlyHostile,
            boolean ignoreTamed,
            boolean ignoreNamed,
            boolean requireLineOfSight,
            Set<EntityType> skippedMobs
    ) {
        if (player == null || nearby == null || nearby.isEmpty() || maxTargets <= 0) {
            return List.of();
        }
        Location origin = player.getLocation();
        if (origin == null || origin.getWorld() == null) {
            return List.of();
        }
        double rangeSquared = range * range;
        Set<EntityType> skipped = skippedMobs == null ? Set.of() : skippedMobs;
        List<Mob> candidates = new ArrayList<>();
        for (Entity entity : nearby) {
            if (!(entity instanceof Mob mob)) {
                continue;
            }
            if (isValidTarget(player, origin, mob, rangeSquared, onlyHostile, ignoreTamed, ignoreNamed, requireLineOfSight, skipped)) {
                candidates.add(mob);
            }
        }
        if (candidates.isEmpty()) {
            return List.of();
        }
        candidates.sort(Comparator.comparingDouble(mob -> mob.getLocation().distanceSquared(origin)));
        return candidates.size() <= maxTargets ? candidates : List.copyOf(candidates.subList(0, maxTargets));
    }

    static boolean isValidTarget(
            Player player,
            Location origin,
            Mob mob,
            double rangeSquared,
            boolean onlyHostile,
            boolean ignoreTamed,
            boolean ignoreNamed,
            boolean requireLineOfSight,
            Set<EntityType> skippedMobs
    ) {
        if (mob == null || !mob.isValid() || mob.isDead() || mob.isInvulnerable()) {
            return false;
        }
        Location mobLocation = mob.getLocation();
        if (mobLocation == null || mobLocation.getWorld() == null || !mobLocation.getWorld().equals(origin.getWorld())) {
            return false;
        }
        if (mobLocation.distanceSquared(origin) > rangeSquared) {
            return false;
        }
        if (mob.getNoDamageTicks() > mob.getMaximumNoDamageTicks() / 2) {
            return false;
        }
        if (skippedMobs.contains(mob.getType())) {
            return false;
        }
        if (onlyHostile && !(mob instanceof Enemy)) {
            return false;
        }
        if (ignoreTamed && mob instanceof Tameable tameable && tameable.isTamed()) {
            return false;
        }
        if (ignoreNamed && hasCustomName(mob)) {
            return false;
        }
        if (requireLineOfSight && !player.hasLineOfSight(mob)) {
            return false;
        }
        return true;
    }

    private static boolean hasCustomName(Mob mob) {
        String customName = mob.getCustomName();
        return customName != null && !customName.isEmpty();
    }
}
