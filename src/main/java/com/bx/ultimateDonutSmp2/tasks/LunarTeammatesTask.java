package com.bx.ultimateDonutSmp2.tasks;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.FeatureManager;
import com.bx.ultimateDonutSmp2.managers.OptimizationManager;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.Team;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.UUID;

public class LunarTeammatesTask implements Runnable {

    private static final double MAX_DISTANCE = 96.0;
    private static final double MAX_DISTANCE_SQUARED = MAX_DISTANCE * MAX_DISTANCE;

    private final UltimateDonutSmp2 plugin;

    public LunarTeammatesTask(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        if (!plugin.getFeatureManager().isEnabled(FeatureManager.Feature.LUNAR_TEAM_VIEW)) {
            return;
        }
        if (plugin.getOptimizationManager() != null
                && !plugin.getOptimizationManager().shouldRun(OptimizationManager.OptimizedTask.LUNAR_TEAMMATES)) {
            return;
        }
        if (!plugin.getConfigManager().getConfig().getBoolean("LUNAR.TEAMMATES.ENABLED", true)) {
            return;
        }

        plugin.getSpigotScheduler().forEachOnlinePlayer(this::tickViewer);
    }

    private void tickViewer(Player viewer) {
        if (!isParticleTargetValid(viewer)) {
            return;
        }

        PlayerData viewerData = plugin.getPlayerDataManager().get(viewer);
        if (viewerData == null || !viewerData.isLunarTeammatesEnabled()) {
            return;
        }

        Team team = plugin.getTeamManager().getTeam(viewer);
        if (team == null || team.getMemberCount() <= 1) {
            return;
        }

        for (UUID teammateUuid : team.getMemberUuids()) {
            if (teammateUuid.equals(viewer.getUniqueId())) {
                continue;
            }

            Player teammate = Bukkit.getPlayer(teammateUuid);
            if (!isParticleTargetValid(teammate)) {
                continue;
            }
            if (!viewer.getWorld().equals(teammate.getWorld())) {
                continue;
            }
            if (viewer.getLocation().distanceSquared(teammate.getLocation()) > MAX_DISTANCE_SQUARED) {
                continue;
            }

            Location marker = teammate.getLocation().clone().add(0, teammate.getHeight() + 0.4, 0);
            viewer.spawnParticle(Particle.GLOW, marker, 3, 0.20, 0.30, 0.20, 0.0);
            viewer.spawnParticle(Particle.END_ROD, marker.clone().add(0, 0.18, 0), 1, 0.05, 0.05, 0.05, 0.0);
        }
    }

    private boolean isParticleTargetValid(Player player) {
        return player != null
                && player.isOnline()
                && player.isValid()
                && !player.isDead()
                && (plugin.getStaffModeManager() == null || !plugin.getStaffModeManager().isVanished(player.getUniqueId()));
    }

    public static IntervalTask create(UltimateDonutSmp2 plugin) {
        return new IntervalTask(
                () -> Math.max(10L, plugin.getConfigManager().getConfig().getLong("LUNAR.TEAMMATES.INTERVAL-TICKS", 20)),
                ticks -> plugin.getSpigotScheduler().runGlobalTimer(new LunarTeammatesTask(plugin), ticks, ticks));
    }
}
