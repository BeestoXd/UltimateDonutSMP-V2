package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Manages /tpa and /tpahere requests.
 * tpaHere = false -> requester teleports to target.
 * tpaHere = true -> target teleports to requester.
 */
public class TPAManager {

    private static final long REQUEST_EXPIRY_TICKS = 15 * 60 * 20L;
    private static final long REQUEST_EXPIRY_MILLIS = REQUEST_EXPIRY_TICKS * 50L;

    public record TpaRequest(UUID requester, UUID target, boolean tpaHere, boolean resumeWhenRequestsEnabled) {}
    public record QueuedTpaRequest(UUID requester, UUID target, boolean tpaHere, long queuedAtMillis, long expiresAtMillis) {
        public TpaRequest toRequest() {
            return new TpaRequest(requester, target, tpaHere, false);
        }
    }
    public record TpaQueueEntry(UUID requester, UUID target, boolean tpaHere, int position, long queuedAtMillis, long expiresAtMillis) {}

    private final UltimateDonutSmp2 plugin;
    private final Map<UUID, List<TpaRequest>> pendingRequests = new ConcurrentHashMap<>();
    private final Map<UUID, Deque<TpaRequest>> autoTpaQueues = new ConcurrentHashMap<>();
    private final Map<UUID, Deque<TpaRequest>> autoTpaHereQueues = new ConcurrentHashMap<>();
    private final Map<UUID, Deque<QueuedTpaRequest>> manualTpaQueues = new ConcurrentHashMap<>();
    private final Map<UUID, Deque<QueuedTpaRequest>> manualTpaHereQueues = new ConcurrentHashMap<>();
    private final Set<UUID> autoTpaWorkers = ConcurrentHashMap.newKeySet();
    private final Set<UUID> autoTpaHereWorkers = ConcurrentHashMap.newKeySet();
    /** Requests that are announced and about to be accepted. */
    private final Set<TpaRequest> autoAccepting = ConcurrentHashMap.newKeySet();
    private final Set<UUID> tpautoReminderVisible = ConcurrentHashMap.newKeySet();
    private BukkitTask tpautoReminderTask;

    public TPAManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public boolean sendTPA(Player requester, Player target) {
        if (!target.isOnline()) {
            return false;
        }

        if (isBlockedByDuel(requester) || isBlockedByDuel(target)) {
            if (requester != null) {
                Viewer.run(requester, () -> requester.sendMessage(ColorUtils.toComponent("&cyou cannot use TPA during a duel.")));
            }
            return false;
        }

        return storePendingRequest(new TpaRequest(requester.getUniqueId(), target.getUniqueId(), false, false));
    }

    public boolean sendTPAHere(Player requester, Player target) {
        if (!target.isOnline()) {
            return false;
        }

        if (isBlockedByDuel(requester) || isBlockedByDuel(target)) {
            if (requester != null) {
                Viewer.run(requester, () -> requester.sendMessage(ColorUtils.toComponent("&cyou cannot use TPA during a duel.")));
            }
            return false;
        }

        return storePendingRequest(new TpaRequest(requester.getUniqueId(), target.getUniqueId(), true, false));
    }

    public int queueAutoTPA(Player requester, Player target, boolean resumeWhenRequestsEnabled) {
        if (!target.isOnline()) {
            return -1;
        }

        UUID targetUuid = target.getUniqueId();
        UUID requesterUuid = requester.getUniqueId();
        if (hasMatchingRequest(requesterUuid, targetUuid, false)) {
            return 0;
        }

        boolean workerActive = autoTpaWorkers.contains(targetUuid);
        Deque<TpaRequest> queue = autoTpaQueues.computeIfAbsent(targetUuid, ignored -> new ArrayDeque<>());
        queue.offerLast(new TpaRequest(requesterUuid, targetUuid, false, resumeWhenRequestsEnabled));
        int position = queue.size() + (workerActive ? 1 : 0);

        if (autoTpaWorkers.add(targetUuid)) {
            processNextAutoTpa(targetUuid);
        }

        return Math.max(position, 1);
    }

    public int queueAutoTPAHere(Player requester, Player target, boolean resumeWhenRequestsEnabled) {
        if (!target.isOnline()) {
            return -1;
        }

        UUID targetUuid = target.getUniqueId();
        UUID requesterUuid = requester.getUniqueId();
        if (hasMatchingRequest(requesterUuid, targetUuid, true)) {
            return 0;
        }

        boolean workerActive = autoTpaHereWorkers.contains(targetUuid);
        Deque<TpaRequest> queue = autoTpaHereQueues.computeIfAbsent(targetUuid, ignored -> new ArrayDeque<>());
        queue.offerLast(new TpaRequest(requesterUuid, targetUuid, true, resumeWhenRequestsEnabled));

        int position = queue.size() + (workerActive ? 1 : 0);
        if (autoTpaHereWorkers.add(targetUuid)) {
            processNextAutoTpaHere(targetUuid);
        }

        return Math.max(position, 1);
    }

    public int queueManualTPA(Player requester, Player target) {
        return queueManualRequest(requester, target, false);
    }

    public int queueManualTPAHere(Player requester, Player target) {
        return queueManualRequest(requester, target, true);
    }

    public void processQueuedAutoRequests(UUID targetUuid) {
        tryAutoAcceptPendingRequest(targetUuid, false);
        tryAutoAcceptPendingRequest(targetUuid, true);
        if (autoTpaWorkers.add(targetUuid)) {
            processNextAutoTpa(targetUuid);
        }
        if (autoTpaHereWorkers.add(targetUuid)) {
            processNextAutoTpaHere(targetUuid);
        }
    }

    public TpaRequest getRequest(UUID targetUuid) {
        return selectPending(pendingList(targetUuid), null, null);
    }

    public boolean hasRequest(UUID targetUuid) {
        List<TpaRequest> pending = pendingList(targetUuid);
        return pending != null && !pending.isEmpty();
    }

    public boolean hasPending(UUID targetUuid, UUID requesterUuid, boolean tpaHere) {
        return selectPending(pendingList(targetUuid), requesterUuid, tpaHere) != null;
    }

    public boolean hasPendingFrom(UUID targetUuid, UUID requesterUuid) {
        return selectPending(pendingList(targetUuid), requesterUuid, null) != null;
    }

    public void removeRequest(UUID targetUuid) {
        pendingRequests.remove(targetUuid);
    }

    /**
     * Drops the newest incoming request and tells the caller which one it was.
     * Used by {@code /tpadeny} when no player is named.
     */
    public TpaRequest removeNewestPending(UUID targetUuid) {
        return takeFromTarget(targetUuid, null, null);
    }

    /**
     * Drops the newest incoming request from one player, whichever direction it was.
     * Used by {@code /tpadeny <player>}.
     */
    public TpaRequest removePendingFrom(UUID targetUuid, UUID requesterUuid) {
        return takeFromTarget(targetUuid, requesterUuid, null);
    }

    public boolean acceptPendingRequest(Player target) {
        return acceptSelected(target, null, null);
    }

    public boolean acceptPendingRequest(Player target, UUID requesterUuid, boolean tpaHere) {
        return acceptSelected(target, requesterUuid, tpaHere);
    }

    /** Accepts the newest request from {@code requesterUuid}, {@code /tpa} or {@code /tpahere}. */
    public boolean acceptPendingFrom(Player target, UUID requesterUuid) {
        return acceptSelected(target, requesterUuid, null);
    }

    private boolean acceptSelected(Player target, UUID requesterUuid, Boolean tpaHere) {
        if (target == null || !target.isOnline()) {
            return false;
        }

        TpaRequest request = takeFromTarget(target.getUniqueId(), requesterUuid, tpaHere);
        if (request == null) {
            return false;
        }

        return acceptRequest(target, request);
    }

    public boolean acceptQueuedRequest(Player target, UUID requesterUuid, boolean tpaHere) {
        if (target == null || requesterUuid == null || !target.isOnline()) {
            return false;
        }

        UUID targetUuid = target.getUniqueId();
        cleanupExpiredManualQueue(targetUuid, tpaHere);

        Deque<QueuedTpaRequest> queue = manualQueueMap(tpaHere).get(targetUuid);
        if (queue == null || queue.isEmpty()) {
            return false;
        }

        QueuedTpaRequest selected = null;
        for (QueuedTpaRequest request : queue) {
            if (request.requester().equals(requesterUuid)) {
                selected = request;
                break;
            }
        }

        if (selected == null) {
            return false;
        }

        queue.remove(selected);
        if (queue.isEmpty()) {
            manualQueueMap(tpaHere).remove(targetUuid);
        }

        if (isExpired(selected)) {
            return false;
        }

        return acceptRequest(target, selected.toRequest());
    }

    public boolean acceptRandomQueuedRequest(Player target, boolean tpaHere) {
        if (target == null || !target.isOnline()) {
            return false;
        }

        UUID targetUuid = target.getUniqueId();
        cleanupExpiredManualQueue(targetUuid, tpaHere);

        Deque<QueuedTpaRequest> queue = manualQueueMap(tpaHere).get(targetUuid);
        if (queue == null || queue.isEmpty()) {
            return false;
        }

        queue.removeIf(request -> Bukkit.getPlayer(request.requester()) == null);
        if (queue.isEmpty()) {
            manualQueueMap(tpaHere).remove(targetUuid);
            return false;
        }

        List<QueuedTpaRequest> candidates = new ArrayList<>(queue);
        QueuedTpaRequest selected = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        queue.remove(selected);
        if (queue.isEmpty()) {
            manualQueueMap(tpaHere).remove(targetUuid);
        }

        return acceptRequest(target, selected.toRequest());
    }

    public List<TpaQueueEntry> getQueuedRequests(UUID targetUuid, boolean tpaHere) {
        if (targetUuid == null) {
            return List.of();
        }

        cleanupExpiredManualQueue(targetUuid, tpaHere);
        Deque<QueuedTpaRequest> queue = manualQueueMap(tpaHere).get(targetUuid);
        if (queue == null || queue.isEmpty()) {
            return List.of();
        }

        List<TpaQueueEntry> entries = new ArrayList<>();
        int position = 1;
        for (QueuedTpaRequest request : queue) {
            entries.add(new TpaQueueEntry(
                    request.requester(),
                    request.target(),
                    request.tpaHere(),
                    position++,
                    request.queuedAtMillis(),
                    request.expiresAtMillis()
            ));
        }
        return entries;
    }

    public void cancelRequestsByRequester(UUID requesterUuid) {
        autoAccepting.removeIf(request -> request.requester().equals(requesterUuid));
        pendingRequests.entrySet().removeIf(entry -> {
            entry.getValue().removeIf(request -> request.requester().equals(requesterUuid));
            return entry.getValue().isEmpty();
        });
        autoTpaQueues.entrySet().removeIf(entry -> {
            entry.getValue().removeIf(request -> request.requester().equals(requesterUuid));
            return entry.getValue().isEmpty();
        });
        autoTpaHereQueues.entrySet().removeIf(entry -> {
            entry.getValue().removeIf(request -> request.requester().equals(requesterUuid));
            return entry.getValue().isEmpty();
        });
        manualTpaQueues.entrySet().removeIf(entry -> {
            entry.getValue().removeIf(request -> request.requester().equals(requesterUuid));
            return entry.getValue().isEmpty();
        });
        manualTpaHereQueues.entrySet().removeIf(entry -> {
            entry.getValue().removeIf(request -> request.requester().equals(requesterUuid));
            return entry.getValue().isEmpty();
        });
    }

    public void clearQueuedRequestsForTarget(UUID targetUuid) {
        if (targetUuid == null) {
            return;
        }

        autoAccepting.removeIf(request -> request.target().equals(targetUuid));
        autoTpaQueues.remove(targetUuid);
        autoTpaHereQueues.remove(targetUuid);
        manualTpaQueues.remove(targetUuid);
        manualTpaHereQueues.remove(targetUuid);
        autoTpaWorkers.remove(targetUuid);
        autoTpaHereWorkers.remove(targetUuid);
    }

    public void clearAutoTpaHereQueue(UUID targetUuid) {
        clearAutoTpaHereQueue(targetUuid, "&ctpahere auto-accept&7 was disabled.");
    }

    public void clearIncomingRequests(UUID targetUuid, boolean tpaHere, String reason) {
        List<TpaRequest> cleared = new ArrayList<>();
        pendingRequests.compute(targetUuid, (uuid, list) -> {
            if (list == null) {
                return null;
            }
            list.removeIf(request -> {
                if (request.tpaHere() != tpaHere) {
                    return false;
                }
                cleared.add(request);
                return true;
            });
            return list.isEmpty() ? null : list;
        });
        for (TpaRequest request : cleared) {
            notifyRequesterCleared(request, reason);
        }

        if (tpaHere) {
            clearAutoTpaHereQueue(targetUuid, reason);
        }
        clearManualQueue(targetUuid, tpaHere, reason);
    }

    private int queueManualRequest(Player requester, Player target, boolean tpaHere) {
        if (requester == null || target == null || !target.isOnline()) {
            return -1;
        }

        UUID targetUuid = target.getUniqueId();
        UUID requesterUuid = requester.getUniqueId();
        cleanupExpiredManualQueue(targetUuid, tpaHere);
        if (hasMatchingRequest(requesterUuid, targetUuid, tpaHere)) {
            return 0;
        }

        long now = System.currentTimeMillis();
        QueuedTpaRequest request = new QueuedTpaRequest(
                requesterUuid,
                targetUuid,
                tpaHere,
                now,
                now + REQUEST_EXPIRY_MILLIS
        );

        Deque<QueuedTpaRequest> queue = manualQueueMap(tpaHere).computeIfAbsent(targetUuid, ignored -> new ArrayDeque<>());
        queue.offerLast(request);
        scheduleManualExpiry(request);
        return queue.size();
    }

    private boolean storePendingRequest(TpaRequest request) {
        if (hasMatchingRequest(request.requester(), request.target(), request.tpaHere())) {
            return false;
        }

        return rememberPending(request);
    }

    private boolean rememberPending(TpaRequest request) {
        boolean[] added = {false};
        pendingRequests.compute(request.target(), (uuid, list) -> {
            List<TpaRequest> pending = list == null ? new CopyOnWriteArrayList<>() : list;
            added[0] = addPending(pending, request);
            return pending.isEmpty() ? null : pending;
        });
        if (added[0]) {
            scheduleExpiry(request);
        }
        return added[0];
    }

    private List<TpaRequest> pendingList(UUID targetUuid) {
        return targetUuid == null ? null : pendingRequests.get(targetUuid);
    }

    private boolean hasPending(UUID targetUuid, boolean tpaHere) {
        return selectPending(pendingList(targetUuid), null, tpaHere) != null;
    }

    private TpaRequest takeFromTarget(UUID targetUuid, UUID requesterUuid, Boolean tpaHere) {
        if (targetUuid == null) {
            return null;
        }

        TpaRequest[] taken = new TpaRequest[1];
        pendingRequests.compute(targetUuid, (uuid, list) -> {
            if (list == null) {
                return null;
            }
            taken[0] = takePending(list, requesterUuid, tpaHere);
            return list.isEmpty() ? null : list;
        });
        return taken[0];
    }

    /**
     * Keeps a request beside any others already waiting on the same target.
     * A second player must not replace the first. The same player and direction is still a duplicate.
     */
    static boolean addPending(List<TpaRequest> pending, TpaRequest request) {
        if (pending == null || request == null) {
            return false;
        }
        if (selectPending(pending, request.requester(), request.tpaHere()) != null) {
            return false;
        }
        pending.add(request);
        return true;
    }

    /**
     * Newest match wins. A null requester means any player, and a null direction means either
     * {@code /tpa} or {@code /tpahere}.
     */
    static TpaRequest selectPending(List<TpaRequest> pending, UUID requester, Boolean tpaHere) {
        if (pending == null || pending.isEmpty()) {
            return null;
        }

        TpaRequest found = null;
        for (TpaRequest current : pending) {
            if (requester != null && !current.requester().equals(requester)) {
                continue;
            }
            if (tpaHere != null && current.tpaHere() != tpaHere) {
                continue;
            }
            found = current;
        }
        return found;
    }

    /** Same match as {@link #selectPending}, then removes it so it cannot be accepted twice. */
    static TpaRequest takePending(List<TpaRequest> pending, UUID requester, Boolean tpaHere) {
        if (pending == null || pending.isEmpty()) {
            return null;
        }

        for (int index = pending.size() - 1; index >= 0; index--) {
            TpaRequest current = pending.get(index);
            if (requester != null && !current.requester().equals(requester)) {
                continue;
            }
            if (tpaHere != null && current.tpaHere() != tpaHere) {
                continue;
            }
            return pending.remove(index);
        }
        return null;
    }

    private boolean hasMatchingRequest(UUID requesterUuid, UUID targetUuid, boolean tpaHere) {
        if (selectPending(pendingList(targetUuid), requesterUuid, tpaHere) != null) {
            return true;
        }

        if (containsMatchingRequest(autoTpaQueues.get(targetUuid), requesterUuid, tpaHere)) {
            return true;
        }
        if (containsMatchingRequest(autoTpaHereQueues.get(targetUuid), requesterUuid, tpaHere)) {
            return true;
        }
        if (containsMatchingQueuedRequest(manualTpaQueues.get(targetUuid), requesterUuid, tpaHere)) {
            return true;
        }
        return containsMatchingQueuedRequest(manualTpaHereQueues.get(targetUuid), requesterUuid, tpaHere);
    }

    private boolean containsMatchingRequest(Deque<TpaRequest> queue, UUID requesterUuid, boolean tpaHere) {
        if (queue == null) {
            return false;
        }

        for (TpaRequest request : queue) {
            if (request.requester().equals(requesterUuid) && request.tpaHere() == tpaHere) {
                return true;
            }
        }
        return false;
    }

    private boolean containsMatchingQueuedRequest(Deque<QueuedTpaRequest> queue, UUID requesterUuid, boolean tpaHere) {
        if (queue == null) {
            return false;
        }

        for (QueuedTpaRequest request : queue) {
            if (request.requester().equals(requesterUuid) && request.tpaHere() == tpaHere && !isExpired(request)) {
                return true;
            }
        }
        return false;
    }

    private void processNextAutoTpa(UUID targetUuid) {
        Deque<TpaRequest> queue = autoTpaQueues.get(targetUuid);
        if (queue == null || queue.isEmpty()) {
            cleanupAutoTpa(targetUuid);
            return;
        }

        Player target = Bukkit.getPlayer(targetUuid);
        if (target == null || !target.isOnline()) {
            cleanupAutoTpa(targetUuid);
            return;
        }

        PlayerData targetData = plugin.getPlayerDataManager().get(target);
        TpaRequest nextRequest = queue.peekFirst();
        boolean canResumeFromRequestsToggle = nextRequest != null && nextRequest.resumeWhenRequestsEnabled();
        if (targetData == null || !targetData.isTpaRequestsEnabled()
                || (!targetData.isTpauto() && !canResumeFromRequestsToggle)) {
            autoTpaWorkers.remove(targetUuid);
            return;
        }

        if (hasPending(targetUuid, false)) {
            long delayTicks = tryAutoAcceptPendingRequest(targetUuid, false)
                    ? Math.max(20L, getTpaCooldownTicks() + 20L)
                    : 20L;
            plugin.getSpigotScheduler().runEntityLater(target, () -> processNextAutoTpa(targetUuid), delayTicks);
            return;
        }

        TpaRequest request = queue.pollFirst();
        if (queue.isEmpty()) {
            autoTpaQueues.remove(targetUuid);
        }
        if (request == null) {
            cleanupAutoTpa(targetUuid);
            return;
        }

        Player requester = Bukkit.getPlayer(request.requester());
        if (requester == null || !requester.isOnline()) {
            plugin.getSpigotScheduler().runEntity(target, () -> processNextAutoTpa(targetUuid));
            return;
        }

        rememberPending(request);
        autoAccept(target, requester, request);

        long delayTicks = Math.max(20L, getTpaCooldownTicks() + 20L);
        plugin.getSpigotScheduler().runEntityLater(target, () -> processNextAutoTpa(targetUuid), delayTicks);
    }

    private void processNextAutoTpaHere(UUID targetUuid) {
        Deque<TpaRequest> queue = autoTpaHereQueues.get(targetUuid);
        if (queue == null || queue.isEmpty()) {
            cleanupAutoTpaHere(targetUuid);
            return;
        }

        Player target = Bukkit.getPlayer(targetUuid);
        if (target == null || !target.isOnline()) {
            cleanupAutoTpaHere(targetUuid);
            return;
        }

        PlayerData targetData = plugin.getPlayerDataManager().get(target);
        TpaRequest nextRequest = queue.peekFirst();
        boolean canResumeFromRequestsToggle = nextRequest != null && nextRequest.resumeWhenRequestsEnabled();
        if (targetData == null || !targetData.isTpaHereRequestsEnabled()
                || (!targetData.isAutoTpaHereEnabled() && !canResumeFromRequestsToggle)) {
            autoTpaHereWorkers.remove(targetUuid);
            return;
        }

        if (hasPending(targetUuid, true)) {
            long delayTicks = tryAutoAcceptPendingRequest(targetUuid, true)
                    ? Math.max(20L, getTpaCooldownTicks() + 20L)
                    : 20L;
            plugin.getSpigotScheduler().runEntityLater(target, () -> processNextAutoTpaHere(targetUuid), delayTicks);
            return;
        }

        TpaRequest request = queue.pollFirst();
        if (queue.isEmpty()) {
            autoTpaHereQueues.remove(targetUuid);
        }
        if (request == null) {
            cleanupAutoTpaHere(targetUuid);
            return;
        }

        Player requester = Bukkit.getPlayer(request.requester());
        if (requester == null || !requester.isOnline()) {
            plugin.getSpigotScheduler().runEntity(target, () -> processNextAutoTpaHere(targetUuid));
            return;
        }

        rememberPending(request);
        autoAccept(target, requester, request);

        long delayTicks = Math.max(20L, getTpaCooldownTicks() + 20L);
        plugin.getSpigotScheduler().runEntityLater(target, () -> processNextAutoTpaHere(targetUuid), delayTicks);
    }

    private void cleanupAutoTpaHere(UUID targetUuid) {
        autoTpaHereQueues.remove(targetUuid);
        autoTpaHereWorkers.remove(targetUuid);
    }

    private void cleanupAutoTpa(UUID targetUuid) {
        autoTpaQueues.remove(targetUuid);
        autoTpaWorkers.remove(targetUuid);
    }

    private void clearAutoTpaHereQueue(UUID targetUuid, String reason) {
        Deque<TpaRequest> queue = autoTpaHereQueues.remove(targetUuid);
        autoTpaHereWorkers.remove(targetUuid);
        if (queue == null || queue.isEmpty()) {
            return;
        }

        for (TpaRequest request : queue) {
            notifyRequesterCleared(request, reason);
        }
    }

    private void clearManualQueue(UUID targetUuid, boolean tpaHere, String reason) {
        Deque<QueuedTpaRequest> queue = manualQueueMap(tpaHere).remove(targetUuid);
        if (queue == null || queue.isEmpty()) {
            return;
        }

        for (QueuedTpaRequest request : queue) {
            notifyRequesterCleared(request.toRequest(), reason);
        }
    }

    private void notifyRequesterCleared(TpaRequest request, String reason) {
        Player requester = Bukkit.getPlayer(request.requester());
        if (requester == null) {
            return;
        }

        Player target = Bukkit.getPlayer(request.target());
        String targetName = target != null ? publicName(target) : "this player";
        String requestType = request.tpaHere() ? "/tpahere" : "/tpa";
        Viewer.run(requester, () -> requester.sendMessage(ColorUtils.toComponent(
                "&7Your &b" + requestType + "&7 request to &f" + targetName + "&7 was cleared because " + reason
        )));
    }

    private boolean tryAutoAcceptPendingRequest(UUID targetUuid, boolean tpaHere) {
        TpaRequest request = selectPending(pendingList(targetUuid), null, tpaHere);
        if (request == null) {
            return false;
        }

        Player target = Bukkit.getPlayer(targetUuid);
        if (target == null || !target.isOnline()) {
            return false;
        }

        Player requester = Bukkit.getPlayer(request.requester());
        if (requester == null || !requester.isOnline()) {
            return false;
        }

        PlayerData targetData = plugin.getPlayerDataManager().get(target);
        if (!canAutoAcceptRequest(targetData, tpaHere)) {
            return false;
        }

        autoAccept(target, requester, request);
        return true;
    }

    /**
     * Tells both sides and accepts a moment later. A request that was just taken from the queue is pending
     * too, and whoever finds it there must not announce it a second time (#395).
     */
    private void autoAccept(Player target, Player requester, TpaRequest request) {
        if (!autoAccepting.add(request)) {
            return;
        }
        String requestType = request.tpaHere() ? "/tpahere" : "/tpa";
        Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent(
                LanguageManager.filledIn(
                        "&7Auto-accepting &b{1}&7 request from &f{2}&7.",
                        requestType, publicName(requester))
        )));
        Viewer.run(requester, () -> requester.sendMessage(ColorUtils.toComponent(
                LanguageManager.filledIn(
                        "&7{1} accepts &b{2}&7 requests automatically. Your request is being processed.",
                        publicName(target), requestType)
        )));

        plugin.getSpigotScheduler().runEntity(target, () -> {
            autoAccepting.remove(request);
            if (isBlockedByCombat(target)) {
                target.sendMessage(ColorUtils.toComponent(plugin.getCombatManager().getBlockMessage()));
                return;
            }
            acceptPendingRequest(target, request.requester(), request.tpaHere());
        });
    }

    private boolean isBlockedByDuel(Player player) {
        if (player == null) {
            return false;
        }
        UUID uuid = player.getUniqueId();
        return plugin.getDuelManager() != null && (plugin.getDuelManager().isInDuel(uuid) || plugin.getDuelManager().isTransitioning(uuid));
    }

    private boolean isBlockedByCombat(Player player) {
        if (player == null || plugin.getCombatManager() == null) {
            return false;
        }
        return plugin.getCombatManager().isInCombat(player.getUniqueId());
    }

    private boolean acceptRequest(Player target, TpaRequest request) {
        if (target == null || request == null || !target.isOnline()
                || !target.getUniqueId().equals(request.target())) {
            return false;
        }

        Player requester = Bukkit.getPlayer(request.requester());
        if (requester == null || !requester.isOnline()) {
            Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent("&cRequester is no longer online.")));
            return false;
        }

        if (isBlockedByDuel(target) || isBlockedByDuel(requester)) {
            Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent("&cyou cannot use TPA during a duel.")));
            Viewer.run(requester, () -> requester.sendMessage(ColorUtils.toComponent("&cyou cannot use TPA during a duel.")));
            return false;
        }

        boolean targetCombat = isBlockedByCombat(target);
        boolean requesterCombat = isBlockedByCombat(requester);
        if (targetCombat || requesterCombat) {
            Supplier<String> blockMsg = () -> plugin.getCombatManager() != null
                    ? plugin.getCombatManager().getBlockMessage()
                    : "&cThat command has to wait until you are out of combat.";
            if (targetCombat) {
                Viewer.tell(target, blockMsg);
            } else {
                Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent("&cThat player is in a fight right now.")));
            }
            if (requesterCombat) {
                Viewer.tell(requester, blockMsg);
            } else {
                Viewer.run(requester, () -> requester.sendMessage(ColorUtils.toComponent("&cThat player is in a fight right now.")));
            }
            return false;
        }

        if (request.tpaHere()) {
            plugin.getTeleportManager().queue(target, requester.getLocation(), "TPAHERE", null);
            Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("TPA.HERE-ACCEPTED",
                    "{player}", publicName(requester)))));
            Viewer.run(requester, () -> requester.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("TPA.TARGET-SAID-YES-HERE",
                    "{player}", publicName(target)))));
        } else {
            plugin.getTeleportManager().queue(requester, target.getLocation(), "TPA", null);
            Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("TPA.ACCEPTED",
                    "{player}", publicName(requester)))));
            Viewer.run(requester, () -> requester.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage("TPA.TARGET-SAID-YES",
                    "{player}", publicName(target)))));
        }

        SoundUtils.play(plugin, target, plugin.getConfigManager().getSound("TPA.CONFIRM"),
                PlayerSettingUtils.SoundChannel.NOTIFICATION);
        SoundUtils.play(plugin, requester, plugin.getConfigManager().getSound("TPA.CONFIRM"),
                PlayerSettingUtils.SoundChannel.NOTIFICATION);
        return true;
    }

    private boolean canAutoAcceptRequest(PlayerData data, boolean tpaHere) {
        if (data == null) {
            return false;
        }

        if (tpaHere) {
            return data.isAutoTpaHereEnabled() && data.isTpaHereRequestsEnabled();
        }
        return data.isTpauto() && data.isTpaRequestsEnabled();
    }

    private void scheduleExpiry(TpaRequest request) {
        Player target = Bukkit.getPlayer(request.target());
        Runnable expire = () -> pendingRequests.compute(request.target(), (uuid, list) -> {
            if (list == null) {
                return null;
            }
            list.remove(request);
            return list.isEmpty() ? null : list;
        });
        if (target != null && target.isOnline()) {
            plugin.getSpigotScheduler().runEntityLater(target, expire, REQUEST_EXPIRY_TICKS);
        } else {
            plugin.getSpigotScheduler().runGlobalLater(expire, REQUEST_EXPIRY_TICKS);
        }
    }

    private void scheduleManualExpiry(QueuedTpaRequest request) {
        Player target = Bukkit.getPlayer(request.target());
        Runnable expire = () -> removeQueuedRequest(request);
        if (target != null && target.isOnline()) {
            plugin.getSpigotScheduler().runEntityLater(target, expire, REQUEST_EXPIRY_TICKS);
        } else {
            plugin.getSpigotScheduler().runGlobalLater(expire, REQUEST_EXPIRY_TICKS);
        }
    }

    private void removeQueuedRequest(QueuedTpaRequest request) {
        Deque<QueuedTpaRequest> queue = manualQueueMap(request.tpaHere()).get(request.target());
        if (queue == null) {
            return;
        }

        queue.remove(request);
        if (queue.isEmpty()) {
            manualQueueMap(request.tpaHere()).remove(request.target());
        }
    }

    private void cleanupExpiredManualQueue(UUID targetUuid, boolean tpaHere) {
        Deque<QueuedTpaRequest> queue = manualQueueMap(tpaHere).get(targetUuid);
        if (queue == null) {
            return;
        }

        queue.removeIf(this::isExpired);
        if (queue.isEmpty()) {
            manualQueueMap(tpaHere).remove(targetUuid);
        }
    }

    public void startTpautoReminder() {
        if (tpautoReminderTask != null) {
            return;
        }
        tpautoReminderTask = plugin.getSpigotScheduler().runGlobalTimer(this::refreshTpautoReminders, 20L, 20L);
    }

    public void stopTpautoReminder() {
        if (tpautoReminderTask != null) {
            tpautoReminderTask.cancel();
            tpautoReminderTask = null;
        }
        tpautoReminderVisible.clear();
    }

    /**
     * Death turns auto-accept off. The chat line is the same one {@code /tpauto} sends when
     * you toggle it off, so a death does not look like a different command.
     */
    public void disableTpautoOnDeath(Player player) {
        if (player == null || plugin.getPlayerDataManager() == null) {
            return;
        }
        PlayerData data = plugin.getPlayerDataManager().get(player);
        if (!disableTpauto(data)) {
            return;
        }
        tpautoReminderVisible.remove(player.getUniqueId());
        PlayerSettingUtils.clearActionBar(player);
        String message = plugin.getConfigManager().getMessage("TPAUTO.DISABLED");
        if (message != null && !message.isBlank() && !message.startsWith("&cMissing message:")) {
            player.sendMessage(ColorUtils.toComponent(message));
        }
    }

    static boolean disableTpauto(PlayerData data) {
        if (data == null || !data.isTpauto()) {
            return false;
        }
        data.setTpauto(false);
        return true;
    }

    static boolean showTpautoReminder(boolean enabled, boolean actionBarBusy) {
        return enabled && !actionBarBusy;
    }

    private void refreshTpautoReminders() {
        if (plugin.getFeatureManager() != null
                && !plugin.getFeatureManager().isEnabled(FeatureManager.Feature.TPA_AUTO)) {
            return;
        }
        plugin.getSpigotScheduler().forEachOnlinePlayer(this::refreshTpautoReminder);
    }

    private void refreshTpautoReminder(Player player) {
        UUID playerId = player.getUniqueId();
        PlayerData data = plugin.getPlayerDataManager() == null
                ? null
                : plugin.getPlayerDataManager().get(player);
        boolean enabled = data != null && data.isTpauto();
        if (!showTpautoReminder(enabled, actionBarBusy(player))) {
            if (!enabled && tpautoReminderVisible.remove(playerId)) {
                PlayerSettingUtils.clearActionBar(player);
            }
            return;
        }
        String text = plugin.getConfigManager().getMessage("TPAUTO.ACTIONBAR-TEXT");
        if (text == null || text.isBlank() || text.startsWith("&cMissing message:")) {
            text = "&fYou have tpauto on.";
        }
        PlayerSettingUtils.sendActionBar(plugin, player, text);
        tpautoReminderVisible.add(playerId);
    }

    private boolean actionBarBusy(Player player) {
        UUID playerId = player.getUniqueId();
        if (plugin.getCombatManager() != null && plugin.getCombatManager().isInCombat(playerId)) {
            return true;
        }
        if (plugin.getTeleportManager() != null && plugin.getTeleportManager().hasPendingWarmup(playerId)) {
            return true;
        }
        return plugin.getRtpQueueManager() != null && plugin.getRtpQueueManager().isInQueue(playerId);
    }

    private boolean isExpired(QueuedTpaRequest request) {
        return request.expiresAtMillis() <= System.currentTimeMillis();
    }

    private Map<UUID, Deque<QueuedTpaRequest>> manualQueueMap(boolean tpaHere) {
        return tpaHere ? manualTpaHereQueues : manualTpaQueues;
    }

    private long getTpaCooldownTicks() {
        int seconds = plugin.getConfigManager().getConfig().getInt("TELEPORT-WARMUP.TPA", 5);
        return seconds * 20L;
    }

    private String publicName(Player player) {
        return plugin.getHideManager() == null ? player.getName() : plugin.getHideManager().publicName(player);
    }
}
