package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.LazyLocation;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import com.bx.ultimateDonutSmp2.utils.RtpChunkPreloadPolicy;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class TeleportManager {

    private final UltimateDonutSmp2 plugin;
    private final Map<UUID, BukkitTask> pendingTasks = new ConcurrentHashMap<>();
    private final Map<UUID, String> pendingTypes = new ConcurrentHashMap<>();
    private final Map<UUID, Location> startLocations = new ConcurrentHashMap<>();
    private final Map<UUID, PlayerDistanceState> rtpDistanceStates = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> rtpDistanceRestoreTasks = new ConcurrentHashMap<>();

    private record PlayerDistanceState(
            Integer viewDistance,
            Integer simulationDistance,
            Integer noTickViewDistance,
            Integer sendViewDistance
    ) {
    }

    public TeleportManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public boolean hasPendingWarmup(UUID uuid) {
        return uuid != null && pendingTasks.containsKey(uuid);
    }

    public void queue(Player player, Location destination, String type,
                      Consumer<Player> onSuccess) {
        if (player == null) {
            return;
        }

        UUID uuid = player.getUniqueId();
        if (plugin.getDuelManager() != null && (plugin.getDuelManager().isInDuel(uuid) || plugin.getDuelManager().isTransitioning(uuid))) {
            if (!plugin.getDuelManager().isInternalTeleport(uuid)) {
                player.sendMessage(ColorUtils.toComponent(plugin.getDuelManager().getCommandBlockedMessage()));
                return;
            }
        }

        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(uuid)) {
            player.sendMessage(ColorUtils.toComponent(plugin.getCombatManager().getBlockMessage()));
            return;
        }

        // The command is blocked by then, but somebody else can still accept an older /tpa.
        if (plugin.getFreezeManager() != null && plugin.getFreezeManager().isFrozen(uuid)) {
            plugin.getFreezeManager().sendBlockedCommandMessage(player);
            return;
        }
        if (plugin.getFfaManager() != null && plugin.getFfaManager().blocksCommands(player)) {
            plugin.getFfaManager().sendCommandBlocked(player);
            return;
        }

        String normalizedType = normalizeType(type);
        int cooldownSecs = effectiveWarmupSeconds(
                plugin.getConfigManager().getConfig(),
                plugin.getConfigManager().getRtp(),
                normalizedType
        );
        boolean quietSpawn = "SPAWN".equals(normalizedType)
                && PlayerSettingUtils.quietSpawnEnabled(plugin, player);
        cancel(player.getUniqueId());

        if (cooldownSecs <= 0) {
            teleportNow(player, destination, normalizedType, onSuccess);
            return;
        }

        startLocations.put(player.getUniqueId(), player.getLocation().clone());

        if (!quietSpawn) {
            sendCountdownFeedback(player, cooldownSecs);
        }
        if (!quietSpawn) {
            sendMovementWarning(player, cooldownSecs);
        }

        final int[] remaining = {cooldownSecs};
        BukkitTask task = plugin.getSpigotScheduler().runEntityTimer(player, () -> {
            remaining[0]--;

            if (!player.isOnline()) {
                cancel(player.getUniqueId());
                return;
            }

            if (remaining[0] <= 0) {
                cancel(player.getUniqueId());
                PlayerSettingUtils.clearActionBar(player);
                teleportNow(player, destination, normalizedType, onSuccess);
            } else {
                if (!quietSpawn) {
                    sendCountdownFeedback(player, remaining[0]);
                }
            }
        }, 20L, 20L);

        if (task != null) {
            pendingTasks.put(player.getUniqueId(), task);
        }
        pendingTypes.put(player.getUniqueId(), normalizedType);
    }

    private void sendActionBar(Player player, int seconds) {
        String template = plugin.getConfigManager().getMessage("TELEPORT.COUNTDOWN",
                "{seconds}", String.valueOf(seconds));
        PlayerSettingUtils.sendActionBar(plugin, player, ColorUtils.toComponent(template));
    }

    private void sendCountdownFeedback(Player player, int seconds) {
        sendActionBar(player, seconds);
        SoundUtils.play(player, plugin.getConfigManager().getSound("TELEPORT.COUNTDOWN"));
    }

    private void sendMovementWarning(Player player, int seconds) {
        String warning = plugin.getConfigManager().getMessage(
                "TELEPORT.WARNING",
                "{seconds}", String.valueOf(seconds)
        );
        if (warning == null || warning.isBlank()) {
            return;
        }
        player.sendMessage(ColorUtils.toComponent(warning));
    }

    /**
     * "Teleport failed" on its own gives server owners nothing to go on (#288). The server answers
     * false when a PlayerTeleportEvent listener cancels the move, when the destination world is not
     * loaded, or when the player carries passengers, so log the context needed to tell these apart.
     */
    private void logTeleportFailure(Player player, Location destination, String type, Throwable throwable) {
        String world = destination == null || destination.getWorld() == null
                ? "<unloaded world>"
                : destination.getWorld().getName();
        String target = destination == null
                ? "<none>"
                : world + " " + destination.getBlockX() + "," + destination.getBlockY() + "," + destination.getBlockZ();
        StringBuilder message = new StringBuilder("Teleport (")
                .append(type == null ? "UNKNOWN" : type)
                .append(") of ").append(player.getName())
                .append(" from ").append(player.getWorld().getName())
                .append(" to ").append(target)
                .append(" failed");
        if (throwable != null) {
            message.append(": ").append(throwable);
        } else {
            message.append(": the server refused it. Usually another plugin cancelled the PlayerTeleportEvent"
                    + " (world guards, combat, region or world-permission plugins), the destination world"
                    + " is disabled/unloaded, or the player has entities riding them.");
        }
        if (!player.getPassengers().isEmpty()) {
            message.append(" Player has ").append(player.getPassengers().size()).append(" passenger(s).");
        }
        plugin.getLogger().warning(message.toString());
    }

    private void teleportNow(Player player, Location destination, String normalizedType, Consumer<Player> onSuccess) {
        CrossServerManager crossServer = plugin.getCrossServerManager();
        String remoteServer = crossServer == null ? null : crossServer.remoteServerFor(destination);
        if (remoteServer != null) {
            // A home, warp or team home saved on another server: the proxy takes the player there
            // and that server finishes the teleport when they arrive.
            crossServer.transferAndTeleport(player, destination, remoteServer);
            return;
        }
        String savedOn = LazyLocation.serverIdOf(destination);
        String thisServer = plugin.getDatabaseManager() == null ? null : plugin.getDatabaseManager().getServerScope();
        if (savedOn != null && thisServer != null && !savedOn.equalsIgnoreCase(thisServer)) {
            // Saved on another server, and Redis is not there to hand the player over. A world with
            // the same name here would put them at the right coordinates on the wrong map.
            plugin.getLogger().warning("Cannot send " + player.getName() + " to a " + normalizedType
                    + " on server '" + savedOn + "': cross-server mode is not active, so the transfer is unavailable.");
            player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                    "TELEPORT.FAILED", "&cTeleport failed. Please try again.")));
            return;
        }
        boolean rtpThrottleActive = "RTP".equals(normalizedType) && applyRtpChunkThrottle(player);
        boolean fastRtp = isFastRtp(normalizedType);
        boolean quietSpawn = "SPAWN".equals(normalizedType)
                && PlayerSettingUtils.quietSpawnEnabled(plugin, player);
        plugin.getSpigotScheduler().teleport(player, destination).whenComplete((success, throwable) ->
                plugin.getSpigotScheduler().runEntity(player, () -> {
                    if (!player.isOnline()) {
                        if (rtpThrottleActive) {
                            restoreRtpChunkThrottle(player.getUniqueId());
                        }
                        return;
                    }
                    if (throwable != null || !Boolean.TRUE.equals(success)) {
                        if (rtpThrottleActive) {
                            restoreRtpChunkThrottle(player.getUniqueId());
                        }
                        logTeleportFailure(player, destination, normalizedType, throwable);
                        String failed = plugin.getConfigManager().getMessageOrDefault(
                                "TELEPORT.FAILED",
                                "&cTeleport failed. Please try again."
                        );
                        player.sendMessage(ColorUtils.toComponent(failed));
                        return;
                    }

                    if (!quietSpawn) {
                        if (!fastRtp) {
                            String msg = plugin.getConfigManager().getMessage("TELEPORT.SUCCESS");
                            player.sendMessage(ColorUtils.toComponent(msg));
                        }
                        SoundUtils.play(player, plugin.getConfigManager().getSound("TELEPORT.SUCCESS"));
                    }
                    if ("RTP".equals(normalizedType)) {
                        scheduleRtpChunkRefresh(player, destination);
                    }
                    if (rtpThrottleActive) {
                        scheduleRtpChunkThrottleRestore(player);
                    }
                    if (onSuccess != null) {
                        onSuccess.accept(player);
                    }
                    if ("RTP".equals(normalizedType) && plugin.getRtpManager() != null) {
                        plugin.getRtpManager().processNextInQueue();
                    }
                }));
    }

    public void cancel(UUID uuid) {
        BukkitTask task = pendingTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
        String pendingType = pendingTypes.remove(uuid);
        startLocations.remove(uuid);
        restoreRtpChunkThrottle(uuid);
        if ("RTP".equals(pendingType) && plugin.getRtpManager() != null) {
            plugin.getRtpManager().processNextInQueue();
        }
    }

    public boolean hasPending(UUID uuid) {
        return pendingTasks.containsKey(uuid);
    }

    public boolean hasPendingType(UUID uuid, String type) {
        String pendingType = pendingTypes.get(uuid);
        return pendingType != null && pendingType.equals(normalizeType(type));
    }

    public int countPendingByType(String type) {
        String normalizedType = normalizeType(type);
        int count = 0;
        for (String pendingType : pendingTypes.values()) {
            if (normalizedType.equals(pendingType)) {
                count++;
            }
        }
        return count;
    }

    public void checkMovement(Player player) {
        Location start = startLocations.get(player.getUniqueId());
        if (start == null) {
            return;
        }

        Location now = player.getLocation();
        if (movedEnoughToCancel(start.getX(), start.getZ(), now.getX(), now.getZ())) {
            cancel(player.getUniqueId());
            PlayerSettingUtils.clearActionBar(player);
            String msg = plugin.getConfigManager().getMessage("TELEPORT.CANCELED");
            player.sendMessage(ColorUtils.toComponent(msg));
            SoundUtils.play(player, plugin.getConfigManager().getSound("TELEPORT.CANCELLED"));
        }
    }

    /**
     * Seconds to wait before landing. Read from {@code TELEPORT-WARMUP.<TYPE>}.
     * Defaults to 0 for HOME and RTP, 5 for others. Moving cancels the teleport.
     */
    static int warmupSeconds(org.bukkit.configuration.ConfigurationSection config, String type) {
        String normalized = normalizeType(type);
        if (config == null) {
            return ("RTP".equals(normalized) || "HOME".equals(normalized)) ? 0 : 5;
        }
        if ("TPAHERE".equals(normalized) && !config.contains("TELEPORT-WARMUP.TPAHERE")) {
            return Math.max(0, config.getInt("TELEPORT-WARMUP.TPA", 5));
        }
        int defaultCooldown = ("RTP".equals(normalized) || "HOME".equals(normalized)) ? 0 : 5;
        return Math.max(0, config.getInt("TELEPORT-WARMUP." + normalized, defaultCooldown));
    }

    static int effectiveWarmupSeconds(
            org.bukkit.configuration.ConfigurationSection config,
            org.bukkit.configuration.ConfigurationSection rtpConfig,
            String type
    ) {
        String normalized = normalizeType(type);
        if ("RTP".equals(normalized) && RTPManager.isFastRtpEnabled(rtpConfig)) {
            return 0;
        }
        return warmupSeconds(config, normalized);
    }

    private boolean isFastRtp(String normalizedType) {
        return "RTP".equals(normalizedType)
                && plugin != null
                && plugin.getConfigManager() != null
                && RTPManager.isFastRtpEnabled(plugin.getConfigManager().getRtp());
    }

    static boolean movedEnoughToCancel(double fromX, double fromZ, double toX, double toZ) {
        return Math.abs(toX - fromX) > 0.5 || Math.abs(toZ - fromZ) > 0.5;
    }

    private static String normalizeType(String type) {
        return type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
    }

    public void restoreAllRtpChunkThrottles() {
        for (UUID uuid : rtpDistanceStates.keySet().toArray(UUID[]::new)) {
            restoreRtpChunkThrottle(uuid);
        }
    }

    private boolean applyRtpChunkThrottle(Player player) {
        if (!plugin.getConfigManager().getRtp().getBoolean("SETTINGS.POST-TELEPORT-CHUNK-THROTTLE", true)) {
            return false;
        }

        UUID uuid = player.getUniqueId();
        BukkitTask restoreTask = rtpDistanceRestoreTasks.remove(uuid);
        if (restoreTask != null) {
            restoreTask.cancel();
        }

        int targetViewDistance = getRtpThrottleDistance("SETTINGS.POST-TELEPORT-VIEW-DISTANCE", 4);
        int targetSimulationDistance = getRtpThrottleDistance("SETTINGS.POST-TELEPORT-SIMULATION-DISTANCE", 4);
        Integer currentViewDistance = invokeDistanceGetter(player, "getViewDistance");
        Integer currentSimulationDistance = invokeDistanceGetter(player, "getSimulationDistance");
        Integer currentNoTickViewDistance = invokeDistanceGetter(player, "getNoTickViewDistance");
        Integer currentSendViewDistance = invokeDistanceGetter(player, "getSendViewDistance");
        PlayerDistanceState existingState = rtpDistanceStates.get(uuid);

        boolean shouldChangeView = currentViewDistance != null && currentViewDistance > targetViewDistance;
        boolean shouldChangeSimulation = currentSimulationDistance != null
                && currentSimulationDistance > targetSimulationDistance;
        boolean shouldChangeNoTick = currentNoTickViewDistance != null && currentNoTickViewDistance > targetViewDistance;
        boolean shouldChangeSend = currentSendViewDistance != null && currentSendViewDistance > targetViewDistance;
        if (existingState == null
                && !shouldChangeView
                && !shouldChangeSimulation
                && !shouldChangeNoTick
                && !shouldChangeSend) {
            return false;
        }

        rtpDistanceStates.putIfAbsent(uuid, new PlayerDistanceState(
                currentViewDistance,
                currentSimulationDistance,
                currentNoTickViewDistance,
                currentSendViewDistance
        ));
        if (shouldChangeSend) {
            invokeDistanceSetter(player, "setSendViewDistance", targetViewDistance);
        }
        if (shouldChangeNoTick) {
            invokeDistanceSetter(player, "setNoTickViewDistance", targetViewDistance);
        }
        if (shouldChangeView) {
            invokeDistanceSetter(player, "setViewDistance", targetViewDistance);
        }
        if (shouldChangeSimulation) {
            invokeDistanceSetter(player, "setSimulationDistance", targetSimulationDistance);
        }
        return true;
    }

    private void scheduleRtpChunkThrottleRestore(Player player) {
        UUID uuid = player.getUniqueId();
        int delayTicks = Math.max(20, plugin.getConfigManager().getRtp()
                .getInt("SETTINGS.POST-TELEPORT-THROTTLE-TICKS", 80));
        BukkitTask existingTask = rtpDistanceRestoreTasks.remove(uuid);
        if (existingTask != null) {
            existingTask.cancel();
        }
        BukkitTask task = plugin.getSpigotScheduler().runEntityLater(
                player,
                () -> restoreRtpChunkThrottleStep(uuid),
                delayTicks
        );
        if (task != null) {
            rtpDistanceRestoreTasks.put(uuid, task);
        } else {
            restoreRtpChunkThrottle(uuid);
        }
    }

    private void restoreRtpChunkThrottle(UUID uuid) {
        BukkitTask restoreTask = rtpDistanceRestoreTasks.remove(uuid);
        if (restoreTask != null) {
            restoreTask.cancel();
        }

        PlayerDistanceState state = rtpDistanceStates.remove(uuid);
        if (state == null) {
            return;
        }

        Player player = plugin.getServer().getPlayer(uuid);
        if (player == null || !player.isOnline()) {
            return;
        }
        if (state.viewDistance() != null) {
            invokeDistanceSetter(player, "setViewDistance", state.viewDistance());
        }
        if (state.simulationDistance() != null) {
            invokeDistanceSetter(player, "setSimulationDistance", state.simulationDistance());
        }
        if (state.noTickViewDistance() != null) {
            invokeDistanceSetter(player, "setNoTickViewDistance", state.noTickViewDistance());
        }
        if (state.sendViewDistance() != null) {
            invokeDistanceSetter(player, "setSendViewDistance", state.sendViewDistance());
        }
    }

    private void restoreRtpChunkThrottleStep(UUID uuid) {
        rtpDistanceRestoreTasks.remove(uuid);
        PlayerDistanceState state = rtpDistanceStates.get(uuid);
        if (state == null) {
            return;
        }

        Player player = plugin.getServer().getPlayer(uuid);
        if (player == null || !player.isOnline()) {
            rtpDistanceStates.remove(uuid);
            return;
        }

        boolean viewDone = restoreDistanceStep(player, "getViewDistance", "setViewDistance", state.viewDistance());
        boolean simulationDone = restoreDistanceStep(
                player,
                "getSimulationDistance",
                "setSimulationDistance",
                state.simulationDistance()
        );
        boolean noTickDone = restoreDistanceStep(
                player,
                "getNoTickViewDistance",
                "setNoTickViewDistance",
                state.noTickViewDistance()
        );
        boolean sendDone = restoreDistanceStep(
                player,
                "getSendViewDistance",
                "setSendViewDistance",
                state.sendViewDistance()
        );
        if (viewDone && simulationDone && noTickDone && sendDone) {
            rtpDistanceStates.remove(uuid);
            return;
        }

        BukkitTask task = plugin.getSpigotScheduler().runEntityLater(
                player,
                () -> restoreRtpChunkThrottleStep(uuid),
                20L
        );
        if (task != null) {
            rtpDistanceRestoreTasks.put(uuid, task);
        } else {
            restoreRtpChunkThrottle(uuid);
        }
    }

    private boolean restoreDistanceStep(Player player, String getterName, String setterName, Integer originalDistance) {
        if (originalDistance == null) {
            return true;
        }

        Integer currentDistance = invokeDistanceGetter(player, getterName);
        if (currentDistance == null) {
            invokeDistanceSetter(player, setterName, originalDistance);
            return true;
        }
        if (currentDistance >= originalDistance) {
            if (currentDistance > originalDistance) {
                invokeDistanceSetter(player, setterName, originalDistance);
            }
            return true;
        }

        int nextDistance = Math.min(originalDistance, currentDistance + 2);
        invokeDistanceSetter(player, setterName, nextDistance);
        return nextDistance >= originalDistance;
    }

    private int getRtpThrottleDistance(String path, int fallback) {
        return Math.max(2, plugin.getConfigManager().getRtp().getInt(path, fallback));
    }

    private void scheduleRtpChunkRefresh(Player player, Location destination) {
        if (destination == null || destination.getWorld() == null) {
            return;
        }

        World world = destination.getWorld();
        int centerChunkX = destination.getBlockX() >> 4;
        int centerChunkZ = destination.getBlockZ() >> 4;
        List<int[]> chunks = buildRtpChunkOrder(centerChunkX, centerChunkZ, getRtpChunkStabilizationRadius());
        if (chunks.isEmpty()) {
            return;
        }

        int chunksPerTick = getRtpChunkStabilizationChunksPerTick();
        final int[] nextIndex = {0};
        final BukkitTask[] taskRef = new BukkitTask[1];
        taskRef[0] = plugin.getSpigotScheduler().runEntityTimer(player, () -> {
            if (!player.isOnline()) {
                if (taskRef[0] != null) {
                    taskRef[0].cancel();
                }
                return;
            }

            int scheduled = 0;
            while (scheduled < chunksPerTick && nextIndex[0] < chunks.size()) {
                int[] chunk = chunks.get(nextIndex[0]++);
                scheduled++;
                plugin.getSpigotScheduler().runRegion(world, chunk[0], chunk[1], () ->
                        refreshLoadedChunk(world, chunk[0], chunk[1]));
            }

            if (nextIndex[0] >= chunks.size() && taskRef[0] != null) {
                taskRef[0].cancel();
            }
        }, 2L, 1L);
    }

    private List<int[]> buildRtpChunkOrder(int centerChunkX, int centerChunkZ, int radius) {
        return RtpChunkPreloadPolicy.chunkOrder(centerChunkX, centerChunkZ, radius);
    }

    private int getRtpChunkStabilizationRadius() {
        return RtpChunkPreloadPolicy.radius(plugin.getConfigManager().getRtp());
    }

    private int getRtpChunkStabilizationChunksPerTick() {
        return RtpChunkPreloadPolicy.chunksPerTick(plugin.getConfigManager().getRtp());
    }

    private void refreshLoadedChunk(World world, int chunkX, int chunkZ) {
        if (!world.isChunkLoaded(chunkX, chunkZ)) {
            return;
        }
        try {
            Method method = world.getClass().getMethod("refreshChunk", int.class, int.class);
            method.invoke(world, chunkX, chunkZ);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }

    private Integer invokeDistanceGetter(Player player, String methodName) {
        try {
            Method method = player.getClass().getMethod(methodName);
            Object value = method.invoke(player);
            return value instanceof Number number ? number.intValue() : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private void invokeDistanceSetter(Player player, String methodName, int value) {
        try {
            Method method = player.getClass().getMethod(methodName, int.class);
            method.invoke(player, value);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }
}
