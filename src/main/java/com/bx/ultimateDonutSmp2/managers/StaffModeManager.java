package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.PermissionUtils;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.ChatClickMessages;
import com.bx.ultimateDonutSmp2.menus.FrozenPlayersMenu;
import com.bx.ultimateDonutSmp2.menus.StaffListMenu;
import com.bx.ultimateDonutSmp2.models.FreezeState;
import com.bx.ultimateDonutSmp2.models.StaffModeState;
import com.bx.ultimateDonutSmp2.staff.StaffCustomItem;
import com.bx.ultimateDonutSmp2.staff.StaffInventorySnapshot;
import com.bx.ultimateDonutSmp2.staff.StaffModeSession;
import com.bx.ultimateDonutSmp2.staff.StaffToolType;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.logging.Level;

public class StaffModeManager {

    private static final StaffToolType[] TOOL_ORDER = new StaffToolType[]{
            StaffToolType.VANISH,
            StaffToolType.FREEZE,
            StaffToolType.STAFF_LIST,
            StaffToolType.BETTER_VIEW,
            StaffToolType.RANDOM_TELEPORT,
            StaffToolType.SPECTATOR
    };

    private final UltimateDonutSmp2 plugin;
    private final Map<UUID, StaffModeState> activeStates = new HashMap<>();
    private final Map<UUID, StaffModeSession> runtimeSessions = new HashMap<>();
    private final Set<UUID> restartRecoveryOnly = new HashSet<>();
    private final Map<String, StaffCustomItem> customItems = new LinkedHashMap<>();
    private BukkitTask vanishActionBarTask;

    public StaffModeManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
        reloadInternal(true);
        restartVanishActionBarTask();
    }

    public void reload() {
        reloadInternal(false);
        restartVanishActionBarTask();
    }

    public void shutdown() {
        stopVanishActionBarTask();
        if (!shouldPersistOnRestart()) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (isInStaffMode(player.getUniqueId())) {
                    disableSilently(player, true, true);
                }
            }
        }

        runtimeSessions.clear();
    }

    public boolean isEnabled() {
        return plugin.getFeatureManager().isEnabled(FeatureManager.Feature.STAFF_MODE)
                && getConfig().getBoolean("STAFF-MODE.ENABLED", true);
    }

    public boolean shouldPersistOnQuit() {
        return getConfig().getBoolean("STAFF-MODE.PERSIST-ON-QUIT", true);
    }

    public boolean shouldPersistOnRestart() {
        return getConfig().getBoolean("STAFF-MODE.PERSIST-ON-RESTART", true);
    }

    public boolean shouldAutoVanishOnEnable() {
        return getConfig().getBoolean("STAFF-MODE.AUTO-VANISH-ON-ENABLE", true);
    }

    public boolean shouldLockTools() {
        return getConfig().getBoolean("STAFF-MODE.LOCK-TOOLS", true);
    }

    public boolean shouldShowVanishActionBar() {
        return getConfig().getBoolean("STAFF-MODE.VANISH-ACTIONBAR.ENABLED", true);
    }

    public boolean shouldRestoreInventoryOnDisable() {
        return getConfig().getBoolean("STAFF-MODE.RESTORE-INVENTORY-ON-DISABLE", true);
    }

    public boolean shouldSendFakeLeaveOnVanish() {
        return getConfig().getBoolean("STAFF-MODE.VANISH-FAKE-MESSAGES.FAKE-LEAVE-ON-VANISH", true);
    }

    public boolean shouldSendFakeJoinOnUnvanish() {
        return getConfig().getBoolean("STAFF-MODE.VANISH-FAKE-MESSAGES.FAKE-JOIN-ON-UNVANISH", true);
    }

    public boolean shouldSendFakeMessagesOnlyToRegularPlayers() {
        return getConfig().getBoolean("STAFF-MODE.VANISH-FAKE-MESSAGES.ONLY-TO-REGULAR-PLAYERS", true);
    }

    public String getStaffPermission() {
        return getConfig().getString("STAFF-MODE.STAFF-PERMISSION", "ULTIMATEDONUTSMP2.STAFF.MODE");
    }

    public String getAdminPermission() {
        return getConfig().getString("STAFF-MODE.ADMIN-PERMISSION", "ULTIMATEDONUTSMP2.ADMIN.STAFFMODE");
    }

    public String getVanishPermission() {
        return getConfig().getString("STAFF-MODE.VANISH-PERMISSION", "ULTIMATEDONUTSMP2.STAFF.MODE.VANISH");
    }

    public String getBetterViewPermission() {
        return getConfig().getString("STAFF-MODE.BETTER-VIEW-PERMISSION", "ULTIMATEDONUTSMP2.STAFF.MODE.BETTERVIEW");
    }

    public String getStaffListPermission() {
        return getConfig().getString("STAFF-MODE.STAFF-LIST-PERMISSION", "ULTIMATEDONUTSMP2.STAFF.MODE.STAFFLIST");
    }

    public String getRandomTeleportPermission() {
        return getConfig().getString("STAFF-MODE.RANDOM-TELEPORT-PERMISSION", "ULTIMATEDONUTSMP2.STAFF.MODE.RANDOMTP");
    }

    public String getSpectatorPermission() {
        return getConfig().getString("STAFF-MODE.SPECTATOR-PERMISSION", "ULTIMATEDONUTSMP2.STAFF.MODE.SPECTATOR");
    }

    public String getSeeVanishedPermission() {
        return getConfig().getString("STAFF-MODE.SEE-VANISHED-PERMISSION", "ULTIMATEDONUTSMP2.STAFF.MODE.SEEVANISHED");
    }

    public String getOthersPermission() {
        return getConfig().getString("STAFF-MODE.OTHERS-PERMISSION", "ULTIMATEDONUTSMP2.STAFF.MODE.OTHERS");
    }

    public boolean canUse(CommandSender sender) {
        return !(sender instanceof Player player) || PermissionUtils.has(player, getStaffPermission());
    }

    public boolean canAdmin(CommandSender sender) {
        return !(sender instanceof Player player) || PermissionUtils.has(player, getAdminPermission());
    }

    public boolean canUseVanish(Player player) {
        return player != null && PermissionUtils.has(player, getVanishPermission());
    }

    public boolean canUseBetterView(Player player) {
        return player != null && PermissionUtils.has(player, getBetterViewPermission());
    }

    public boolean canOpenStaffList(Player player) {
        return player != null && PermissionUtils.has(player, getStaffListPermission());
    }

    public boolean canUseRandomTeleport(Player player) {
        return player != null && PermissionUtils.has(player, getRandomTeleportPermission());
    }

    public boolean canUseSpectator(Player player) {
        return player != null && PermissionUtils.has(player, getSpectatorPermission());
    }

    public boolean canManageOthers(CommandSender sender) {
        return !(sender instanceof Player player)
                || PermissionUtils.has(player, getOthersPermission())
                || PermissionUtils.has(player, getAdminPermission());
    }

    public boolean isInStaffMode(UUID uuid) {
        return isEnabled() && uuid != null && activeStates.containsKey(uuid);
    }

    public boolean isVanished(UUID uuid) {
        StaffModeState state = getState(uuid);
        return state != null && state.isVanishActive();
    }

    public boolean isBetterViewEnabled(UUID uuid) {
        StaffModeState state = getState(uuid);
        return state != null && state.isBetterViewActive();
    }

    public StaffModeState getState(UUID uuid) {
        return uuid == null ? null : activeStates.get(uuid);
    }

    public String getMessage(String path, String fallback) {
        return getConfig().getString("MESSAGES." + path, fallback);
    }

    public String getStaffMessage(String path, String fallback) {
        return plugin.getConfigManager().getMessages().getString("STAFF." + path, fallback);
    }

    public String getRandomTeleportMessage(String path, String fallback) {
        return plugin.getConfigManager().getMessages().getString("RANDOMTP." + path, fallback);
    }

    public String formatMessage(String path, String fallback, String... placeholders) {
        String message = getMessage(path, fallback);
        for (int index = 0; index + 1 < placeholders.length; index += 2) {
            message = message.replace(placeholders[index], placeholders[index + 1]);
        }
        return message;
    }

    public StaffModeToggleResult toggle(Player player) {
        if (player == null) {
            return new StaffModeToggleResult(false, false, getMessage("PLAYER-ONLY", "&cOnly players can use this command."));
        }

        if (isInStaffMode(player.getUniqueId())) {
            return disable(player);
        }

        return enable(player);
    }

    public StaffModeToggleResult enable(Player player) {
        return enable(player, true);
    }

    public StaffModeToggleResult enable(Player player, boolean sendMessages) {
        if (player == null) {
            return new StaffModeToggleResult(false, false, getMessage("PLAYER-ONLY", "&cOnly players can use this command."));
        }
        if (!isEnabled()) {
            return new StaffModeToggleResult(false, false, getMessage("FEATURE-DISABLED", "&cStaff mode is currently disabled."));
        }
        if (!canUse(player)) {
            return new StaffModeToggleResult(false, false, getMessage("NO-PERMISSION", "&cYou are not allowed to do that."));
        }
        if (isInStaffMode(player.getUniqueId())) {
            return new StaffModeToggleResult(true, true, getMessage("ENABLED", "&aStaff mode enabled."));
        }

        player.closeInventory();
        StaffInventorySnapshot snapshot = captureSnapshot(player);
        if (!plugin.getDatabaseManager().saveStaffModeSnapshot(player.getUniqueId(), snapshot)) {
            return new StaffModeToggleResult(false, false, getMessage("RESTORE-FAILED", "&cStaff mode restore failed. Contact an admin."));
        }

        StaffModeState state = new StaffModeState(
                player.getUniqueId(),
                player.getName(),
                System.currentTimeMillis(),
                resolveSourceServer(),
                false,
                false,
                true,
                player.getAllowFlight(),
                player.isFlying(),
                player.getInventory().getHeldItemSlot(),
                false,
                player.getGameMode()
        );
        activeStates.put(player.getUniqueId(), state);
        plugin.getDatabaseManager().saveStaffModeState(state);
        runtimeSessions.put(player.getUniqueId(), new StaffModeSession(player.getUniqueId()));
        restartRecoveryOnly.remove(player.getUniqueId());

        if (plugin.getLuckPermsStaffModeContextBridge() != null) {
            plugin.getLuckPermsStaffModeContextBridge().signalContextUpdate(player);
        }

        player.setGameMode(GameMode.CREATIVE);
        player.setAllowFlight(true);
        rebuildTools(player);
        if (shouldAutoVanishOnEnable() && canUseVanish(player)) {
            setVanish(player, true, false);
        } else {
            refreshViewerVisibility(player);
        }

        if (sendMessages) {
            sendSelfToggleMessages(player, true);
        }
        return new StaffModeToggleResult(true, true, localizeStatus(true));
    }

    public StaffModeToggleResult disable(Player player) {
        return disable(player, true);
    }

    public StaffModeToggleResult disable(Player player, boolean sendMessages) {
        if (player == null) {
            return new StaffModeToggleResult(false, false, getMessage("PLAYER-ONLY", "&cOnly players can use this command."));
        }

        boolean restored = disableSilently(player, true, true);
        if (!restored) {
            return new StaffModeToggleResult(false, false, getMessage("RESTORE-FAILED", "&cStaff mode restore failed. Contact an admin."));
        }

        if (sendMessages) {
            sendSelfToggleMessages(player, false);
        }
        return new StaffModeToggleResult(true, false, localizeStatus(false));
    }

    public boolean toggleVanish(Player player) {
        if (player == null || !isInStaffMode(player.getUniqueId()) || !canUseVanish(player)) {
            return false;
        }

        return setVanish(player, !isVanished(player.getUniqueId()), true);
    }

    public boolean toggleBetterView(Player player) {
        if (player == null || !isInStaffMode(player.getUniqueId()) || !canUseBetterView(player)) {
            return false;
        }

        StaffModeState state = getState(player.getUniqueId());
        if (state == null) {
            return false;
        }

        boolean nextActive = !state.isBetterViewActive();
        if (nextActive) {
            boolean nightVisionOwned = false;
            if (isBetterViewNightVisionEnabled() && !player.hasPotionEffect(PotionEffectType.NIGHT_VISION)) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
                nightVisionOwned = true;
            }
            if (isBetterViewFlightEnabled() && isBetterViewAutoFlyEnabled()) {
                player.setFlying(true);
            }

            StaffModeState updated = state.withBetterView(true, nightVisionOwned);
            activeStates.put(player.getUniqueId(), updated);
            plugin.getDatabaseManager().saveStaffModeState(updated);
            refreshTool(player, StaffToolType.BETTER_VIEW);
            player.sendMessage(ColorUtils.toComponent(getMessage("BETTER-VIEW-ON", "&aBetter view enabled."), player));
            PlayerSettingUtils.sendActionBar(plugin, player, getMessage("BETTER-VIEW-ON", "&aBetter view enabled."));
            return true;
        }

        clearBetterView(player, state);
        StaffModeState updated = state.withBetterView(false, false);
        activeStates.put(player.getUniqueId(), updated);
        plugin.getDatabaseManager().saveStaffModeState(updated);
        refreshTool(player, StaffToolType.BETTER_VIEW);
        player.sendMessage(ColorUtils.toComponent(getMessage("BETTER-VIEW-OFF", "&cBetter view disabled."), player));
        PlayerSettingUtils.sendActionBar(plugin, player, getMessage("BETTER-VIEW-OFF", "&cBetter view disabled."));
        return true;
    }

    public boolean toggleSpectator(Player player) {
        if (player == null || !isInStaffMode(player.getUniqueId()) || !canUseSpectator(player)) {
            return false;
        }

        boolean enable = player.getGameMode() != GameMode.SPECTATOR;
        if (enable) {
            player.setGameMode(GameMode.SPECTATOR);
            player.sendMessage(ColorUtils.toComponent(getMessage("SPECTATOR-ON", "&aSpectator enabled."), player));
        } else {
            player.setGameMode(GameMode.CREATIVE);
            player.setAllowFlight(true);
            StaffModeState state = getState(player.getUniqueId());
            if (state != null && state.isBetterViewActive()
                    && isBetterViewFlightEnabled()
                    && isBetterViewAutoFlyEnabled()) {
                player.setFlying(true);
            }
            player.sendMessage(ColorUtils.toComponent(getMessage("SPECTATOR-OFF", "&cSpectator disabled."), player));
        }
        refreshTool(player, StaffToolType.SPECTATOR);
        return true;
    }

    public Player teleportToRandomPlayer(Player viewer) {
        Player target = findRandomTeleportTarget(viewer);
        if (viewer == null || target == null) {
            return null;
        }

        StaffModeSession session = runtimeSessions.computeIfAbsent(viewer.getUniqueId(), StaffModeSession::new);
        session.setLastRandomTeleportTarget(target.getUniqueId());
        String message = formatLegacyMessage(
                getRandomTeleportMessage("SUCCESS", "&8[&eRtp&8] &7you are with &e%player%"),
                target.getName(),
                null,
                null,
                target.getName(),
                null
        );
        String viewerName = viewer.getName();
        UUID targetId = target.getUniqueId();
        plugin.getSpigotScheduler().teleport(viewer, target.getLocation()).thenAccept(success -> {
            if (!Boolean.TRUE.equals(success)) {
                return;
            }
            plugin.getSpigotScheduler().runEntity(viewer, () -> {
                if (viewer.isOnline()) {
                    sendClickableRandomTeleportMessage(viewer, message, targetId);
                    PlayerSettingUtils.sendActionBar(plugin, viewer, message);
                }
            });
            if (isRandomTeleportNotifyTargetEnabled()) {
                plugin.getSpigotScheduler().runEntity(target, () -> {
                    if (target.isOnline()) {
                        target.sendMessage(ColorUtils.toComponent(
                                formatLegacyMessage(
                                        getRandomTeleportMessage("NOTIFY", "&8[&eRtp&8] &e%player% &7is standing next to you"),
                                        viewerName,
                                        null,
                                        null,
                                        viewerName,
                                        null
                                ),
                                target
                        ));
                    }
                });
            }
        });
        return target;
    }

    /**
     * The {@code [RTP]} chat line teleports again on click. A {@code RUN_COMMAND} click would
     * open Minecraft's command-confirm dialog, which this flow no longer uses.
     */
    private void sendClickableRandomTeleportMessage(Player viewer, String message, UUID targetId) {
        boolean sent = ChatClickMessages.sendInstantAction(
                plugin,
                viewer,
                message,
                "&eTravel there",
                clicker -> teleportToClickedPlayer(clicker, targetId)
        );
        if (!sent) {
            viewer.sendMessage(ColorUtils.toComponent(message, viewer));
        }
    }

    private void teleportToClickedPlayer(Player viewer, UUID targetId) {
        if (targetId == null) {
            return;
        }
        Player target = Bukkit.getPlayer(targetId);
        if (target == null || !target.isOnline() || target.getUniqueId().equals(viewer.getUniqueId())) {
            return;
        }
        plugin.getSpigotScheduler().teleport(viewer, target.getLocation());
    }

    public Player findRandomTeleportTarget(Player viewer) {
        if (viewer == null) {
            return null;
        }

        List<Player> candidates = new ArrayList<>();
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (isEligibleRandomTeleportTarget(viewer, target)) {
                candidates.add(target);
            }
        }

        if (candidates.isEmpty()) {
            return null;
        }

        StaffModeSession session = runtimeSessions.get(viewer.getUniqueId());
        UUID previousTarget = session == null ? null : session.getLastRandomTeleportTarget();
        if (previousTarget != null && candidates.size() > 1) {
            candidates.removeIf(player -> previousTarget.equals(player.getUniqueId()));
        }

        return candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
    }

    public void openStaffList(Player viewer) {
        if (viewer == null) {
            return;
        }
        new StaffListMenu(plugin).open(viewer);
    }

    public void openFrozenPlayers(Player viewer) {
        if (viewer == null) {
            return;
        }
        new FrozenPlayersMenu(plugin).open(viewer);
    }

    public boolean isStaffTool(ItemStack item) {
        return resolveTool(item) != null;
    }

    public StaffToolType resolveTool(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }

        PersistentDataContainer data = meta.getPersistentDataContainer();
        String raw = data.get(toolKey(), PersistentDataType.STRING);
        return StaffToolType.fromPersistentId(raw);
    }

    public void sendToolLockedMessage(Player player) {
        if (player == null) {
            return;
        }

        player.sendMessage(ColorUtils.toComponent(getMessage("TOOL-LOCKED", "&cYour staff tools are locked while staff mode is active."), player));
    }

    public void handleJoin(Player player) {
        if (player == null) {
            return;
        }

        StaffModeState state = activeStates.get(player.getUniqueId());
        if (state == null) {
            refreshViewerVisibility(player);
            return;
        }

        if (!player.getName().equals(state.getStaffNameSnapshot())) {
            state = state.withStaffNameSnapshot(player.getName());
            activeStates.put(player.getUniqueId(), state);
            plugin.getDatabaseManager().saveStaffModeState(state);
        }

        if (restartRecoveryOnly.remove(player.getUniqueId())) {
            if (disableSilently(player, true, false)) {
                player.sendMessage(ColorUtils.toComponent(getMessage(
                        "RECOVERED-AFTER-RESTART",
                        "&eStaff mode was disabled because the server restarted. Your inventory was restored."
                ), player));
            } else {
                player.sendMessage(ColorUtils.toComponent(getMessage("RESTORE-FAILED", "&cStaff mode restore failed. Contact an admin."), player));
            }
            refreshViewerVisibility(player);
            return;
        }

        runtimeSessions.put(player.getUniqueId(), new StaffModeSession(player.getUniqueId()));
        player.setGameMode(GameMode.CREATIVE);
        player.setAllowFlight(true);
        rebuildTools(player);

        if (state.isBetterViewActive()) {
            reapplyBetterView(player, state);
        }

        refreshViewerVisibility(player);
        if (state.isVanishActive()) {
            applyVanish(player, true);
        }

        if (plugin.getLuckPermsStaffModeContextBridge() != null) {
            plugin.getLuckPermsStaffModeContextBridge().signalContextUpdate(player);
        }
    }

    public void handleQuit(Player player) {
        if (player == null) {
            return;
        }

        if (!isInStaffMode(player.getUniqueId())) {
            runtimeSessions.remove(player.getUniqueId());
            return;
        }

        if (!shouldPersistOnQuit()) {
            disableSilently(player, true, false);
            return;
        }

        runtimeSessions.remove(player.getUniqueId());
    }

    public void handleRespawn(Player player) {
        if (player == null || !isInStaffMode(player.getUniqueId())) {
            return;
        }

        plugin.getSpigotScheduler().runEntityLater(player, () -> {
            if (!player.isOnline() || !isInStaffMode(player.getUniqueId())) {
                return;
            }
            player.setGameMode(GameMode.CREATIVE);
            player.setAllowFlight(true);
            rebuildTools(player);
            StaffModeState state = getState(player.getUniqueId());
            if (state != null && state.isBetterViewActive()) {
                reapplyBetterView(player, state);
            }
            refreshViewerVisibility(player);
            if (state != null && state.isVanishActive()) {
                refreshTargetVisibility(player);
            }
        }, 2L);
    }

    public void handleDeath(PlayerDeathEvent event) {
        if (event == null || !isInStaffMode(event.getEntity().getUniqueId())) {
            return;
        }

        event.setKeepInventory(true);
        event.getDrops().clear();
    }

    public List<Player> getOnlineStaffMembers() {
        List<Player> staffMembers = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isStaffMember(player)) {
                staffMembers.add(player);
            }
        }
        staffMembers.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        return staffMembers;
    }

    public List<FreezeState> getFrozenStates() {
        return plugin.getFreezeManager().getActiveStates();
    }

    public String getLocalServerDisplayName() {
        return plugin.getConfigManager().getNetwork().getString("NETWORK-STATUS.LOCAL-DISPLAY-NAME", "local");
    }

    public String getPlayerStatusSummary(Player player) {
        if (player == null) {
            return "offline";
        }
        if (plugin.getAFKManager().isAfk(player.getUniqueId())) {
            return "online (afk)";
        }
        return "online";
    }

    public int getMenuRefreshSlot(String menuKey) {
        return menuSection(menuKey).getInt("REFRESH-SLOT", 49);
    }

    public int getMenuSize(String menuKey) {
        int configured = menuSection(menuKey).getInt("SIZE", 54);
        if (configured < 9 || configured > 54 || configured % 9 != 0) {
            return 54;
        }
        return configured;
    }

    public String getMenuTitle(String menuKey, String fallback) {
        return menuSection(menuKey).getString("TITLE", fallback);
    }

    public Material getMenuPlaceholderMaterial(String menuKey, Material fallback) {
        return parseMaterial(menuSection(menuKey).getString("FILLER-MATERIAL", fallback.name()), fallback);
    }

    public List<Integer> getMenuContentSlots(String menuKey, int inventorySize) {
        List<Integer> configured = menuSection(menuKey).getIntegerList("CONTENT-SLOTS");
        List<Integer> slots = new ArrayList<>();
        for (int slot : configured) {
            if (slot >= 0 && slot < inventorySize) {
                slots.add(slot);
            }
        }
        if (!slots.isEmpty()) {
            return slots;
        }

        for (int slot = 0; slot < inventorySize; slot++) {
            slots.add(slot);
        }
        return slots;
    }

    public ItemStack createRefreshItem(String menuKey) {
        return ItemUtils.createItem(Material.CLOCK, "&erefresh", List.of("&7Click to refresh this view."));
    }

    public ItemStack createMenuEmptyItem(String menuKey) {
        ConfigurationSection section = menuSection(menuKey);
        return ItemUtils.createItem(
                parseMaterial(section.getString("EMPTY-MATERIAL", "BARRIER"), Material.BARRIER),
                section.getString("EMPTY-NAME", "&cnothing here"),
                section.getStringList("EMPTY-LORE")
        );
    }

    public String localizeState(boolean active) {
        return getStaffMessage(active ? "STATE_WORD_ON" : "STATE_WORD_OFF", active ? "&aActive" : "&cInactive");
    }

    private String localizeStatus(boolean enabled) {
        return getStaffMessage(enabled ? "STATUS_LINE_ON" : "STATUS_LINE_OFF", enabled ? "&aEnabled" : "&cDisabled");
    }

    private String localizeIcon(boolean enabled) {
        return getStaffMessage(enabled ? "ICON_ON" : "ICON_OFF", enabled ? "&a✓" : "&c✗");
    }

    private void sendSelfToggleMessages(Player player, boolean enabled) {
        String status = localizeStatus(enabled);
        String icon = localizeIcon(enabled);

        player.sendMessage(ColorUtils.toComponent(
                formatLegacyMessage(
                        getStaffMessage("OWN_SWITCH", "&6&lStaff mode &7» now %status%&7."),
                        player.getName(),
                        player.getName(),
                        status,
                        null,
                        icon
                ),
                player
        ));
        player.sendMessage(ColorUtils.toComponent(
                formatLegacyMessage(
                        getStaffMessage("OWN_STATUS", "&7Right now: %icon% %status%"),
                        player.getName(),
                        player.getName(),
                        status,
                        null,
                        icon
                ),
                player
        ));
        String actionBar = getMessage(enabled ? "ENABLED-ACTIONBAR" : "DISABLED-ACTIONBAR", status);
        if (!actionBar.isBlank()) {
            PlayerSettingUtils.sendActionBar(plugin, player, ColorUtils.toComponent(actionBar, player));
        }

        if (!enabled) {
            return;
        }

        List<String> lines = plugin.getConfigManager().getMessages().getStringList("STAFF.WELCOME_MESSAGES");
        for (String line : lines) {
            player.sendMessage(ColorUtils.toComponent(line, player));
        }
    }

    public void notifyExternalToggle(CommandSender actor, Player target, boolean enabled) {
        String status = localizeStatus(enabled);
        String icon = localizeIcon(enabled);
        String actorName = actor instanceof Player player ? player.getName() : actor.getName();

        if (actor instanceof Player player) {
            player.sendMessage(ColorUtils.toComponent(
                    formatLegacyMessage(
                            getStaffMessage("TARGET_SWITCH", "&6&lStaff mode &7» &e%target%&7: %status%"),
                            actorName,
                            target.getName(),
                            status,
                            target.getName(),
                            icon
                    ),
                    player
            ));
        }

        Viewer.run(target, () -> target.sendMessage(ColorUtils.toComponent(
                formatLegacyMessage(
                        getStaffMessage("TARGET_NOTICE", "&6&lStaff mode &7» %status%&7, set by &e%staff%"),
                        actorName,
                        target.getName(),
                        status,
                        target.getName(),
                        icon
                ),
                target
        )));

        Supplier<String> broadcast = () -> formatLegacyMessage(
                getStaffMessage("BROADCAST", "&8[&6Staff&8] &e%target% &7staff mode: %status% &7(by &e%staff%&7)"),
                actorName,
                target.getName(),
                status,
                target.getName(),
                icon
        );
        UUID actorUuid = actor instanceof Player player ? player.getUniqueId() : null;
        broadcastToStaff(broadcast, actorUuid, target.getUniqueId());
    }

    private void broadcastToStaff(Supplier<String> message, UUID... excludedUuids) {
        Set<UUID> excluded = new HashSet<>();
        if (excludedUuids != null) {
            for (UUID excludedUuid : excludedUuids) {
                if (excludedUuid != null) {
                    excluded.add(excludedUuid);
                }
            }
        }

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!isStaffMember(online)) {
                continue;
            }
            if (excluded.contains(online.getUniqueId())) {
                continue;
            }
            Viewer.run(online, () -> online.sendMessage(ColorUtils.toComponent(message.get(), online)));
        }
        plugin.getLogger().info(ColorUtils.colorize(Viewer.call(null, message)));
    }

    private String formatLegacyMessage(String template,
                                       String staffName,
                                       String targetName,
                                       String status,
                                       String playerName,
                                       String icon) {
        return template
                .replace("%staff%", staffName == null ? "" : staffName)
                .replace("%sender%", staffName == null ? "" : staffName)
                .replace("%target%", targetName == null ? "" : targetName)
                .replace("%player%", playerName == null ? (targetName == null ? "" : targetName) : playerName)
                .replace("%status%", status == null ? "" : status)
                .replace("%icon%", icon == null ? "" : icon);
    }

    private void reloadInternal(boolean startup) {
        reloadCustomItems();
        Set<UUID> preservedRecoveryOnly = new HashSet<>(restartRecoveryOnly);
        runtimeSessions.clear();
        activeStates.clear();
        restartRecoveryOnly.clear();

        for (StaffModeState state : plugin.getDatabaseManager().loadActiveStaffModeStates()) {
            if (state.getStaffUuid() != null) {
                activeStates.put(state.getStaffUuid(), state);
                if (startup && !shouldPersistOnRestart()) {
                    restartRecoveryOnly.add(state.getStaffUuid());
                } else if (!startup && preservedRecoveryOnly.contains(state.getStaffUuid())) {
                    restartRecoveryOnly.add(state.getStaffUuid());
                }
            }
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!isInStaffMode(player.getUniqueId())) {
                continue;
            }

            if (restartRecoveryOnly.remove(player.getUniqueId())) {
                disableSilently(player, true, true);
                player.sendMessage(ColorUtils.toComponent(getMessage(
                        "RECOVERED-AFTER-RESTART",
                        "&eStaff mode was disabled because the server restarted. Your inventory was restored."
                ), player));
                continue;
            }

            runtimeSessions.put(player.getUniqueId(), new StaffModeSession(player.getUniqueId()));
            player.setGameMode(GameMode.CREATIVE);
            player.setAllowFlight(true);
            rebuildTools(player);
            StaffModeState state = getState(player.getUniqueId());
            if (state != null && state.isBetterViewActive()) {
                reapplyBetterView(player, state);
            }
        }

        refreshAllVanishVisibility();
    }

    private void restartVanishActionBarTask() {
        stopVanishActionBarTask();
        if (!shouldShowVanishActionBar()) {
            return;
        }

        long intervalTicks = Math.max(20L, getConfig().getLong("STAFF-MODE.VANISH-ACTIONBAR.INTERVAL-TICKS", 40L));
        vanishActionBarTask = plugin.getSpigotScheduler().runGlobalTimer(
                this::sendVanishActionBars,
                20L,
                intervalTicks
        );
    }

    private void stopVanishActionBarTask() {
        if (vanishActionBarTask != null) {
            vanishActionBarTask.cancel();
            vanishActionBarTask = null;
        }
    }

    private void sendVanishActionBars() {
        if (!isEnabled() || activeStates.isEmpty()) {
            return;
        }

        plugin.getSpigotScheduler().forEachOnlinePlayer(player -> {
            String message = getConfig().getString(
                    "STAFF-MODE.VANISH-ACTIONBAR.MESSAGE",
                    "&avanished &7>> &fyou are hidden from regular players"
            );
            if (message != null && !message.isBlank() && isVanished(player.getUniqueId())) {
                PlayerSettingUtils.sendActionBar(plugin, player, message);
            }
        });
    }

    /**
     * @param fakeJoin whether players may read that a vanished player joined. Not while they really join,
     *                 which has its own message, and not while they quit, which must stay a secret.
     */
    private boolean disableSilently(Player player, boolean restoreInventory, boolean fakeJoin) {
        StaffModeState state = getState(player.getUniqueId());
        if (state == null) {
            return true;
        }

        player.closeInventory();

        if (state.isVanishActive()) {
            applyVanish(player, false);
            if (fakeJoin && shouldSendFakeJoinOnUnvanish() && player.isOnline()) {
                broadcastFakeJoin(player);
            }
        } else {
            refreshViewerVisibility(player);
        }

        clearBetterView(player, state);

        boolean restored = true;
        if (restoreInventory) {
            restored = restoreInventorySnapshot(player, state);
        }

        if (!restored) {
            return false;
        }

        runtimeSessions.remove(player.getUniqueId());
        activeStates.remove(player.getUniqueId());
        announceToNetwork();
        restartRecoveryOnly.remove(player.getUniqueId());
        plugin.getDatabaseManager().deleteStaffModeState(player.getUniqueId());
        plugin.getDatabaseManager().deleteStaffModeSnapshot(player.getUniqueId());
        player.updateInventory();

        if (plugin.getLuckPermsStaffModeContextBridge() != null) {
            plugin.getLuckPermsStaffModeContextBridge().signalContextUpdate(player);
        }
        return true;
    }

    private StaffInventorySnapshot captureSnapshot(Player player) {
        PlayerInventory inventory = player.getInventory();
        return new StaffInventorySnapshot(
                inventory.getStorageContents(),
                inventory.getArmorContents(),
                inventory.getItemInOffHand()
        );
    }

    private boolean restoreInventorySnapshot(Player player, StaffModeState state) {
        if (shouldRestoreInventoryOnDisable()) {
            StaffInventorySnapshot snapshot = plugin.getDatabaseManager().loadStaffModeSnapshot(player.getUniqueId());
            if (snapshot == null) {
                return false;
            }

            PlayerInventory inventory = player.getInventory();
            inventory.setStorageContents(snapshot.getStorageContents());
            inventory.setArmorContents(snapshot.getArmorContents());
            inventory.setItemInOffHand(snapshot.getOffhandItem());
        } else {
            PlayerInventory inventory = player.getInventory();
            inventory.setStorageContents(new ItemStack[36]);
            inventory.setArmorContents(new ItemStack[4]);
            inventory.setItemInOffHand(null);
        }

        player.getInventory().setHeldItemSlot(state.getPreviousSelectedSlot());
        player.setGameMode(state.getPreviousGameMode());
        player.setAllowFlight(state.isPreviousAllowFlight());
        player.setFlying(state.isPreviousAllowFlight() && state.isPreviousFlying());
        if (state.isNightVisionOwned()) {
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
        return true;
    }

    /** The other servers would find a vanished player until the next regular announcement. */
    private void announceToNetwork() {
        if (plugin.getCrossServerManager() != null) {
            plugin.getCrossServerManager().queueRoster();
        }
    }

    private boolean setVanish(Player player, boolean active, boolean notify) {
        if (player == null || !isInStaffMode(player.getUniqueId())) {
            return false;
        }

        StaffModeState currentState = getState(player.getUniqueId());
        if (currentState == null) {
            return false;
        }

        boolean wasVanished = currentState.isVanishActive();

        StaffModeState updatedState = currentState.withVanishActive(active);
        activeStates.put(player.getUniqueId(), updatedState);
        plugin.getDatabaseManager().saveStaffModeState(updatedState);
        applyVanish(player, active);
        refreshTool(player, StaffToolType.VANISH);

        if (wasVanished != active) {
            announceToNetwork();
            if (active && shouldSendFakeLeaveOnVanish()) {
                broadcastFakeLeave(player);
            } else if (!active && shouldSendFakeJoinOnUnvanish()) {
                broadcastFakeJoin(player);
            }
        }

        if (notify) {
            String path = active ? "VANISH-ON" : "VANISH-OFF";
            String fallback = active ? "&avanish enabled." : "&cvanish disabled.";
            player.sendMessage(ColorUtils.toComponent(getMessage(path, fallback), player));
            PlayerSettingUtils.sendActionBar(plugin, player, getMessage(path, fallback));
        }

        return active;
    }

    public void broadcastFakeLeave(Player player) {
        if (player == null) {
            return;
        }
        Supplier<String> message = () -> getMessage("FAKE-LEAVE-MESSAGE", "&e{player} left the game")
                .replace("{player}", player.getName())
                .replace("%player%", player.getName());
        broadcastFakeVanishMessage(player, message);
    }

    public void broadcastFakeJoin(Player player) {
        if (player == null) {
            return;
        }
        Supplier<String> message = () -> getMessage("FAKE-JOIN-MESSAGE", "&e{player} joined the game")
                .replace("{player}", player.getName())
                .replace("%player%", player.getName());
        broadcastFakeVanishMessage(player, message);
    }

    private void broadcastFakeVanishMessage(Player staffPlayer, Supplier<String> message) {
        boolean onlyRegular = shouldSendFakeMessagesOnlyToRegularPlayers();
        String seeVanishedPerm = getSeeVanishedPermission();

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.getUniqueId().equals(staffPlayer.getUniqueId())) {
                continue;
            }
            if (onlyRegular && PermissionUtils.has(viewer, seeVanishedPerm)) {
                continue;
            }
            String text = Viewer.call(viewer, message);
            if (!text.isEmpty()) {
                viewer.sendMessage(ColorUtils.toComponent(text, viewer));
            }
        }
    }

    private void applyVanish(Player player, boolean active) {
        if (player == null) {
            return;
        }

        if (active) {
            refreshTargetVisibility(player);
            return;
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.getUniqueId().equals(player.getUniqueId())) {
                continue;
            }
            plugin.getPlayerVisibilityManager().show(
                    viewer,
                    player,
                    PlayerVisibilityManager.Reason.STAFF_VANISH
            );
        }
    }

    private void clearBetterView(Player player, StaffModeState state) {
        if (player == null || state == null) {
            return;
        }

        if (state.isNightVisionOwned()) {
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
    }

    private void reapplyBetterView(Player player, StaffModeState state) {
        if (player == null || state == null) {
            return;
        }

        if (isBetterViewNightVisionEnabled() && state.isNightVisionOwned()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
        }
        if (isBetterViewFlightEnabled() && isBetterViewAutoFlyEnabled()) {
            player.setFlying(true);
        }
    }

    private void refreshAllVanishVisibility() {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            refreshViewerVisibility(viewer);
        }

        for (Player target : Bukkit.getOnlinePlayers()) {
            if (isVanished(target.getUniqueId())) {
                refreshTargetVisibility(target);
            }
        }
    }

    private void refreshViewerVisibility(Player viewer) {
        if (viewer == null) {
            return;
        }

        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.getUniqueId().equals(viewer.getUniqueId())) {
                continue;
            }
            if (isVanished(target.getUniqueId()) && !canSeeVanished(viewer, target)) {
                plugin.getPlayerVisibilityManager().hide(
                        viewer,
                        target,
                        PlayerVisibilityManager.Reason.STAFF_VANISH
                );
            }
        }
    }

    private void refreshTargetVisibility(Player target) {
        if (target == null) {
            return;
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.getUniqueId().equals(target.getUniqueId())) {
                continue;
            }
            if (isVanished(target.getUniqueId()) && !canSeeVanished(viewer, target)) {
                plugin.getPlayerVisibilityManager().hide(
                        viewer,
                        target,
                        PlayerVisibilityManager.Reason.STAFF_VANISH
                );
            } else {
                plugin.getPlayerVisibilityManager().show(
                        viewer,
                        target,
                        PlayerVisibilityManager.Reason.STAFF_VANISH
                );
            }
        }
    }

    public boolean canSeeVanished(Player viewer, Player vanishedTarget) {
        return viewer != null
                && vanishedTarget != null
                && (viewer.getUniqueId().equals(vanishedTarget.getUniqueId())
                || PermissionUtils.has(viewer, getSeeVanishedPermission()));
    }

    /** Whether somebody is in staff vanish and the viewer must not learn that they are here. */
    public boolean isVanishedFrom(Player viewer, Player target) {
        return target != null && isVanished(target.getUniqueId()) && !canSeeVanished(viewer, target);
    }

    /** Whether somebody is on this server as far as the viewer may know. */
    public boolean isOnlineFor(Player viewer, UUID uuid) {
        Player target = Bukkit.getPlayer(uuid);
        return target != null && !isVanishedFrom(viewer, target);
    }

    private void rebuildTools(Player player) {
        if (player == null || !isInStaffMode(player.getUniqueId())) {
            return;
        }

        PlayerInventory inventory = player.getInventory();
        inventory.setStorageContents(new ItemStack[36]);
        inventory.setArmorContents(new ItemStack[4]);
        inventory.setItemInOffHand(null);

        for (StaffToolType toolType : TOOL_ORDER) {
            int slot = getToolSlot(toolType);
            if (slot < 0 || slot >= 9) {
                continue;
            }
            inventory.setItem(slot, buildToolItem(player, toolType));
        }

        for (StaffCustomItem customItem : customItems.values()) {
            if (!canUseCustomItem(player, customItem)) {
                continue;
            }
            inventory.setItem(customItem.slot(), buildCustomItem(player, customItem));
        }

        inventory.setHeldItemSlot(Math.max(0, Math.min(8, getToolSlot(StaffToolType.VANISH))));
        player.updateInventory();
    }

    private void refreshTool(Player player, StaffToolType toolType) {
        if (player == null || toolType == null || !isInStaffMode(player.getUniqueId())) {
            return;
        }

        int slot = getToolSlot(toolType);
        if (slot < 0 || slot >= player.getInventory().getSize()) {
            return;
        }
        player.getInventory().setItem(slot, buildToolItem(player, toolType));
        player.updateInventory();
    }

    private ItemStack buildToolItem(Player player, StaffToolType toolType) {
        String path = "TOOLS." + toolType.getConfigKey();
        Material material;
        String displayName;
        List<String> lore;

        if (toolType == StaffToolType.VANISH) {
            String statePath = isVanished(player.getUniqueId()) ? "ENABLED" : "DISABLED";
            path = path + "." + statePath;
            material = parseMaterial(getConfig().getString(path + ".MATERIAL", "GRAY_DYE"), Material.GRAY_DYE);
            displayName = getConfig().getString(path + ".NAME", "&7Unvanished");
            lore = getConfig().getStringList(path + ".LORE");
        } else if (toolType == StaffToolType.SPECTATOR) {
            boolean spectating = player.getGameMode() == GameMode.SPECTATOR;
            path = path + "." + (spectating ? "ENABLED" : "DISABLED");
            material = parseMaterial(getConfig().getString(path + ".MATERIAL", "ENDER_EYE"), Material.ENDER_EYE);
            displayName = getConfig().getString(path + ".NAME", spectating ? "&aSpectating" : "&7Spectator");
            lore = getConfig().getStringList(path + ".LORE");
            if (lore == null || lore.isEmpty()) {
                lore = List.of(spectating ? "&7Sneak to go back to creative" : "&7Click to spectate");
            }
        } else {
            material = parseMaterial(getConfig().getString(path + ".MATERIAL", "STONE"), Material.STONE);
            displayName = getConfig().getString(path + ".NAME", "&fTool");
            lore = getConfig().getStringList(path + ".LORE");
        }

        ItemStack item = material == Material.PLAYER_HEAD
                ? ItemUtils.createPlayerHead(player, displayName, lore)
                : ItemUtils.createItem(material, displayName, lore);
        tagToolItem(item, toolType);
        return item;
    }

    private void tagToolItem(ItemStack item, StaffToolType toolType) {
        if (item == null || toolType == null) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(toolKey(), PersistentDataType.STRING, toolType.name());
        item.setItemMeta(meta);
    }

    private void reloadCustomItems() {
        customItems.clear();

        Set<Integer> reservedSlots = new HashSet<>();
        for (StaffToolType toolType : TOOL_ORDER) {
            reservedSlots.add(getToolSlot(toolType));
        }

        for (StaffCustomItem customItem : StaffCustomItem.parseAll(
                getConfig().getConfigurationSection("CUSTOM-ITEMS"),
                reservedSlots,
                warning -> plugin.getLogger().warning(warning))) {
            customItems.put(customItem.id(), customItem);
        }
    }

    public List<StaffCustomItem> getCustomItems() {
        return List.copyOf(customItems.values());
    }

    /**
     * Custom items are hidden from staff who lack their configured permission, so a staff member
     * never carries a tool they are not allowed to fire.
     */
    public boolean canUseCustomItem(Player player, StaffCustomItem customItem) {
        if (player == null || customItem == null) {
            return false;
        }
        return !customItem.hasPermission() || PermissionUtils.has(player, customItem.permission());
    }

    public StaffCustomItem resolveCustomItem(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }

        String id = meta.getPersistentDataContainer().get(customItemKey(), PersistentDataType.STRING);
        return id == null ? null : customItems.get(id.trim().toUpperCase(Locale.ROOT));
    }

    /**
     * Runs the commands behind a custom item.
     *
     * @param target the right-clicked player, or {@code null} when the item was used on air
     * @return true when at least one command was dispatched
     */
    public boolean useCustomItem(Player staff, ItemStack item, Player target) {
        StaffCustomItem customItem = resolveCustomItem(item);
        if (staff == null || customItem == null) {
            return false;
        }

        if (!canUseCustomItem(staff, customItem)) {
            Viewer.run(staff, () -> staff.sendMessage(ColorUtils.toComponent(
                    getMessage("NO-PERMISSION", "&cYou are not allowed to do that."), staff)));
            return false;
        }

        if (customItem.requireTarget() && target == null) {
            Viewer.run(staff, () -> staff.sendMessage(ColorUtils.toComponent(
                    getMessage("CUSTOM-ITEM-NO-TARGET", "&cRight-click a player to use this tool."), staff)));
            return false;
        }

        boolean dispatched = false;
        for (String command : customItem.commands()) {
            String resolved = applyCustomItemPlaceholders(command, staff, target);
            if (resolved.isBlank()) {
                continue;
            }
            if (resolved.contains("{target}") || resolved.contains("{target_uuid}")) {
                // A target placeholder with no target left would be sent to the server verbatim.
                plugin.getLogger().warning("Staff mode custom item '" + customItem.id()
                        + "' uses a target placeholder without REQUIRE-TARGET, skipping '" + resolved + "'.");
                continue;
            }

            try {
                if (customItem.executeAs() == StaffCustomItem.ExecuteAs.CONSOLE) {
                    plugin.getSpigotScheduler().dispatchConsoleCommand(resolved);
                } else {
                    plugin.getSpigotScheduler().dispatchPlayerCommand(staff, resolved);
                }
                dispatched = true;
            } catch (Exception exception) {
                plugin.getLogger().log(Level.WARNING, "Staff mode custom item '" + customItem.id()
                        + "' failed to run '" + resolved + "'", exception);
            }
        }

        return dispatched;
    }

    private String applyCustomItemPlaceholders(String command, Player staff, Player target) {
        String resolved = command
                .replace("{player}", staff.getName())
                .replace("{player_uuid}", staff.getUniqueId().toString())
                .replace("{world}", staff.getWorld().getName());

        if (target != null) {
            resolved = resolved
                    .replace("{target}", target.getName())
                    .replace("{target_uuid}", target.getUniqueId().toString());
        }
        return resolved.trim();
    }

    private ItemStack buildCustomItem(Player player, StaffCustomItem customItem) {
        ItemStack item = customItem.material() == Material.PLAYER_HEAD
                ? ItemUtils.createPlayerHead(player, customItem.name(), customItem.lore())
                : ItemUtils.createItem(customItem.material(), customItem.name(), customItem.lore());

        tagToolItem(item, StaffToolType.CUSTOM);

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(customItemKey(), PersistentDataType.STRING, customItem.id());
            item.setItemMeta(meta);
        }
        return item;
    }

    private boolean isEligibleRandomTeleportTarget(Player viewer, Player target) {
        if (viewer == null || target == null || !target.isOnline()) {
            return false;
        }
        if (viewer.getUniqueId().equals(target.getUniqueId())) {
            return false;
        }
        if (getConfig().getBoolean("STAFF-MODE.RANDOM-TELEPORT.EXCLUDE-VANISHED", true)
                && isVanished(target.getUniqueId())) {
            return false;
        }
        if (getConfig().getBoolean("STAFF-MODE.RANDOM-TELEPORT.EXCLUDE-STAFF", true)
                && isStaffMember(target)) {
            return false;
        }
        if (getConfig().getBoolean("STAFF-MODE.RANDOM-TELEPORT.EXCLUDE-FROZEN", false)
                && plugin.getFreezeManager().isFrozen(target.getUniqueId())) {
            return false;
        }
        if (getConfig().getBoolean("STAFF-MODE.RANDOM-TELEPORT.EXCLUDE-DUELS", true)
                && (plugin.getDuelManager().isInDuel(target.getUniqueId())
                || plugin.getDuelManager().isInQueue(target.getUniqueId()))) {
            return false;
        }
        if (getConfig().getBoolean("STAFF-MODE.RANDOM-TELEPORT.EXCLUDE-FFA", true)
                && (plugin.getFfaManager().isInMatch(target.getUniqueId())
                || plugin.getFfaManager().isInQueue(target.getUniqueId()))) {
            return false;
        }
        return true;
    }

    public boolean isStaffMember(Player player) {
        if (player == null) {
            return false;
        }
        return PermissionUtils.has(player, getStaffPermission())
                || PermissionUtils.has(player, plugin.getFreezeManager().getStaffPermission())
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.invsee")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.profileviewer")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.punishments.view")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.punishments.create")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.punishments.remove")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.punishments.ban")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.punishments.unban")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.punishments.mute")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.punishments.unmute")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.punishments.blacklist")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.punishments.unblacklist")
                || PermissionUtils.has(player, "ultimatedonutsmp2.staff.punishments.delete");
    }

    private boolean isBetterViewNightVisionEnabled() {
        return getConfig().getBoolean("STAFF-MODE.BETTER-VIEW.ENABLE-NIGHT-VISION", true);
    }

    private boolean isBetterViewFlightEnabled() {
        return getConfig().getBoolean("STAFF-MODE.BETTER-VIEW.ENABLE-FLIGHT", true);
    }

    private boolean isBetterViewAutoFlyEnabled() {
        return getConfig().getBoolean("STAFF-MODE.BETTER-VIEW.AUTO-FLY", true);
    }

    public boolean isRandomTeleportNotifyTargetEnabled() {
        return getConfig().getBoolean("STAFF-MODE.RANDOM-TELEPORT.NOTIFY-TARGET", false);
    }

    private int getToolSlot(StaffToolType toolType) {
        return Math.max(0, Math.min(8, getConfig().getInt(
                "STAFF-MODE.HOTBAR-SLOTS." + toolType.getConfigKey(),
                defaultSlot(toolType)
        )));
    }

    private int defaultSlot(StaffToolType toolType) {
        return switch (toolType) {
            case VANISH -> 0;
            case FREEZE -> 1;
            case STAFF_LIST -> 4;
            case BETTER_VIEW -> 7;
            case RANDOM_TELEPORT -> 8;
            case SPECTATOR -> 6;
            // Custom items carry their own SLOT, so this branch only exists to keep the switch exhaustive.
            case CUSTOM -> 0;
        };
    }

    private NamespacedKey toolKey() {
        return plugin.getKey("staff_tool_type");
    }

    private NamespacedKey customItemKey() {
        return plugin.getKey("staff_custom_item");
    }

    private String resolveSourceServer() {
        String configured = plugin.getConfigManager().getNetwork().getString("NETWORK-STATUS.LOCAL-SERVER-ID", "local");
        return configured == null || configured.isBlank() ? "local" : configured.trim().toLowerCase(Locale.ROOT);
    }

    private ConfigurationSection menuSection(String menuKey) {
        ConfigurationSection section = getConfig().getConfigurationSection("MENUS." + menuKey);
        return section == null ? new MemoryConfiguration() : section;
    }

    private Material parseMaterial(String raw, Material fallback) {
        Material material = Material.matchMaterial(raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT));
        return material == null ? fallback : material;
    }

    private FileConfiguration getConfig() {
        return plugin.getConfigManager().getStaffMode();
    }

    public record StaffModeToggleResult(boolean success, boolean active, String message) {
    }
}
