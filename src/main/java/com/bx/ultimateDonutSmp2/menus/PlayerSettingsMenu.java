package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.ThreeChoice;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.PermissionUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingDefaults;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PlayerSettingsMenu extends BaseMenu {

    private static final String MENU_PATH = "PREFERENCES-MENU";

    private static final Set<String> VALID_SETTINGS = Set.of(
            "PUBLIC_CHAT", "PRIVATE_MESSAGES", "SERVER_BROADCASTS", "TEAM_CHAT_VISIBILITY",
            "TPA_PROMPTS", "QUICK_AUCTION_PURCHASE", "REMOVE_PEARLS_ON_DEATH",
            "PAY_PROMPTS", "SHULKER_SALE_PROMPTS", "AUTO_CONFIRM_TPAS", "ACTIONBAR_NOTICES", "NOTIFICATION_SOUNDS",
            "FOLLOW_ALERT_SETTINGS", "DISPLAY_DONUT_PLUS", "EXPLOSION_PARTICLES",
            "EXPLOSION_SOUNDS", "TELEPORT_ALERTS", "RTP_COORDINATES", "CRYSTAL_SPEED", "RANDOMIZED_COORDS",
            "TOTEM_EFFECTS", "HIDE_ALL_PLAYERS", "QUIET_SPAWN", "DUEL_MUSIC", "ACCEPT_TEAM_INVITES",
            "ENTITY_SWEEP_NOTICES",
            "ACCEPT_TPA", "ACCEPT_TPAHERE", "ACCEPT_PAYMENTS", "PRICE_TAGS", "MONEY_NAMETAGS",
            "JOIN_QUIT_NOTICES", "PAYMENT_NOTICES", "ADVANCEMENT_MESSAGES", "AUCTION_NOTIFICATIONS",
            "DUEL_REQUESTS", "DEATH_NOTICES", "KEY_ALL_NOTIFICATIONS",
            "QUICK_AUCTION_SELL", "ORDER_NOTIFICATIONS", "MOB_FREE_ZONE", "PHANTOM_FREE_ZONE",
            "NIGHT_VISION", "BOUNTY_NOTICES", "SHOW_SCOREBOARD", "SHOW_MONEY", "SHOW_SHARDS",
            "SHOW_KILLS", "SHOW_DEATHS", "SHOW_PLAYTIME", "SCOREBOARD_STYLE", "COMBAT_TIMER"
    );

    private final Map<Integer, String> clickableButtons = new HashMap<>();
    /** The name on the button, for the message about the change. */
    private String clickedName = "";
    private UUID preferencePlayerId;
    private Boolean quickBuyEnabled;
    private Boolean quickSellEnabled;
    private boolean preferenceLoading;

    public PlayerSettingsMenu(UltimateDonutSmp2 plugin) {
        super(
                plugin,
                plugin.getConfigManager().getMenus().getString(MENU_PATH + ".TITLE", "&8Settings"),
                plugin.getConfigManager().getMenus().getInt(MENU_PATH + ".SIZE", 54)
        );
    }

    @Override
    public void build(Player player) {
        clear();
        clickableButtons.clear();

        PlayerData data = plugin.getPlayerDataManager().get(player);
        if (data == null) {
            return;
        }

        ConfigurationSection buttons = plugin.getConfigManager().getMenus()
                .getConfigurationSection(MENU_PATH + ".BUTTONS");
        if (buttons == null) {
            return;
        }
        if (containsEnabledButton(buttons, "QUICK_AUCTION_PURCHASE")
                || containsEnabledButton(buttons, "QUICK_AUCTION_SELL")) {
            loadPreference(player);
        }

        for (String key : buttons.getKeys(false)) {
            ConfigurationSection section = buttons.getConfigurationSection(key);
            if (section == null || !shouldRenderButton(key, section)) {
                continue;
            }
            renderButton(player, data, key, section);
        }
    }

    @Override
    public void handleClick(int slot, Player player) {
        String key = clickableButtons.get(slot);
        if (key == null) {
            return;
        }
        PlayerData data = plugin.getPlayerDataManager().get(player);
        if (data == null) {
            return;
        }

        ConfigurationSection section = plugin.getConfigManager().getMenus()
                .getConfigurationSection(MENU_PATH + ".BUTTONS." + key);
        if (!PlayerSettingDefaults.isOptionEnabled(section)) {
            return;
        }

        clickedName = section == null ? "" : ColorUtils.strip(ColorUtils.colorize(section.getString("DISPLAY-NAME", "")));
        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));

        if (section != null && section.contains("COMMAND")) {
            String commandStr = section.getString("COMMAND");
            if (commandStr != null && !commandStr.isBlank()) {
                commandStr = commandStr.replace("{player}", player.getName()).replace("%player%", player.getName());
                if (commandStr.toLowerCase(java.util.Locale.ROOT).startsWith("[console] ")) {
                    String cmd = commandStr.substring(10).trim();
                    plugin.getSpigotScheduler().dispatchConsoleCommand(cmd);
                } else if (commandStr.toLowerCase(java.util.Locale.ROOT).startsWith("[player] ")) {
                    String cmd = commandStr.substring(9).trim();
                    if (cmd.startsWith("/")) cmd = cmd.substring(1);
                    plugin.getSpigotScheduler().dispatchPlayerCommand(player, cmd);
                } else {
                    String cmd = commandStr.startsWith("/") ? commandStr.substring(1) : commandStr;
                    plugin.getSpigotScheduler().dispatchPlayerCommand(player, cmd);
                }
                plugin.getSpigotScheduler().runEntity(player, () -> {
                    if (player.isOnline()) {
                        build(player);
                    }
                });
                return;
            }
        }

        switch (key) {
            case "PUBLIC_CHAT" -> toggle(player, "Public Chat",
                    !data.isPublicChatEnabled(), data::setPublicChatEnabled);
            case "PRIVATE_MESSAGES" -> {
                data.setPrivateMessagesChoice(nextThreeChoice(data.getPrivateMessagesChoice()));
                sendChoiceMessage(player, "Private Messages", formatThreeChoice(data.getPrivateMessagesChoice()));
            }
            case "SERVER_BROADCASTS" -> toggle(player, "Server Broadcasts",
                    !data.isServerBroadcastsEnabled(), data::setServerBroadcastsEnabled);
            case "ACTIONBAR_NOTICES" -> toggle(player, "Hotbar Notifications",
                    !data.isHotbarMessagesEnabled(), data::setHotbarMessagesEnabled);
            case "PAYMENT_NOTICES" -> toggle(player, "Payment Notices",
                    !data.isPayAlertsEnabled(), data::setPayAlertsEnabled);
            case "BOUNTY_NOTICES" -> toggle(player, "Bounty Notices",
                    !data.isBountyAlertsEnabled(), data::setBountyAlertsEnabled);
            case "AUCTION_NOTIFICATIONS" -> toggle(player, "Auction Notifications",
                    !data.isAuctionNotificationsEnabled(), data::setAuctionNotificationsEnabled);
            case "CRYSTAL_SPEED" -> {
                data.setFastCrystalsEnabled(!data.isFastCrystalsEnabled());
                plugin.getFastCrystalManager().applyCrystalCooldown(player);
                sendToggleMessage(player, "Fast Crystals", data.isFastCrystalsEnabled());
            }
            case "TOTEM_EFFECTS" -> toggle(player, "Totem Effects",
                    !data.isTotemParticlesEnabled(), data::setTotemParticlesEnabled);
            case "EXPLOSION_PARTICLES" -> toggle(player, "Explosion Particles",
                    !data.isExplosionParticlesEnabled(), data::setExplosionParticlesEnabled);
            case "QUICK_AUCTION_PURCHASE" -> toggleQuickBuy(player);
            case "QUICK_AUCTION_SELL" -> toggleQuickSell(player);
            case "MOB_FREE_ZONE" -> {
                data.setMobSpawnEnabled(!data.isMobSpawnEnabled());
                if (!data.isMobSpawnEnabled()) {
                    long limitSeconds = plugin.getConfigManager().getConfig().getLong("SETTINGS.DISABLE-MOB-SPAWN-LIMIT-SECONDS", -1L);
                    if (limitSeconds > 0) {
                        data.setMobSpawnDisabledUntil(System.currentTimeMillis() + (limitSeconds * 1000L));
                    } else {
                        data.setMobSpawnDisabledUntil(0L);
                    }
                } else {
                    data.setMobSpawnDisabledUntil(0L);
                }
                sendToggleMessage(player, "No Mobs Nearby", !data.isMobSpawnEnabled());
            }
            case "HIDE_ALL_PLAYERS" -> {
                data.setHideAllPlayersEnabled(!data.isHideAllPlayersEnabled());
                plugin.getPlayerVisibilityManager().applyViewerPreference(player);
                sendToggleMessage(player, "Hide All Players", data.isHideAllPlayersEnabled());
            }
            case "SHOW_SCOREBOARD" -> {
                data.setScoreboardVisible(!data.isScoreboardVisible());
                plugin.getScoreboardManager().applyVisibility(player);
                sendToggleMessage(player, "Scoreboard Visibility", data.isScoreboardVisible());
            }
            case "SHOW_MONEY" -> toggleSidebarLine(player, "Show Money",
                    !data.isShowMoneyLine(), data::setShowMoneyLine);
            case "SHOW_SHARDS" -> toggleSidebarLine(player, "Show Shards",
                    !data.isShowShardsLine(), data::setShowShardsLine);
            case "SHOW_KILLS" -> toggleSidebarLine(player, "Show Kills",
                    !data.isShowKillsLine(), data::setShowKillsLine);
            case "SHOW_DEATHS" -> toggleSidebarLine(player, "Show Deaths",
                    !data.isShowDeathsLine(), data::setShowDeathsLine);
            case "SHOW_PLAYTIME" -> toggleSidebarLine(player, "Show Playtime",
                    !data.isShowPlaytimeLine(), data::setShowPlaytimeLine);
            case "SCOREBOARD_STYLE" -> {
                data.setScoreboardStyle(plugin.getScoreboardManager().styleOf(data).next());
                plugin.getScoreboardManager().applyVisibility(player);
                sendChoiceMessage(player, "Scoreboard Style", data.getScoreboardStyle().display());
            }
            case "COMBAT_TIMER" -> toggle(player, "Combat Timer",
                    !data.isCombatTimerEnabled(), data::setCombatTimerEnabled);
            case "AUTO_CONFIRM_TPAS" -> {
                boolean enabled = !(data.isTpauto() && data.isAutoTpaHereEnabled());
                data.setTpauto(enabled);
                data.setAutoTpaHereEnabled(enabled);
                if (enabled) {
                    plugin.getTPAManager().processQueuedAutoRequests(player.getUniqueId());
                }
                sendToggleMessage(player, "Auto-Confirm TPAs", enabled);
            }
            case "NOTIFICATION_SOUNDS" -> toggle(player, "Notification Sounds",
                    !data.isNotificationSoundsEnabled(), data::setNotificationSoundsEnabled);
            case "RTP_COORDINATES" -> toggle(player, "RTP Coordinates",
                    !data.isRtpCoordinatesEnabled(), data::setRtpCoordinatesEnabled);
            case "ORDER_NOTIFICATIONS" -> toggle(player, "Order Notifications",
                    !data.isOrderNotificationsEnabled(), data::setOrderNotificationsEnabled);
            case "DUEL_REQUESTS" -> toggle(player, "Duel Requests",
                    !data.isDuelRequestsEnabled(), data::setDuelRequestsEnabled);
            case "ACCEPT_TPA" -> {
                data.setTpaRequestsChoice(nextThreeChoice(data.getTpaRequestsChoice()));
                sendChoiceMessage(player, "TPA Requests", formatThreeChoice(data.getTpaRequestsChoice()));
            }
            case "ACCEPT_TEAM_INVITES" -> toggle(player, "Team Invites",
                    !data.isTeamInvitesEnabled(), data::setTeamInvitesEnabled);
            case "ACCEPT_PAYMENTS" -> {
                data.setPaymentsChoice(nextThreeChoice(data.getPaymentsChoice()));
                sendChoiceMessage(player, "Payments", formatThreeChoice(data.getPaymentsChoice()));
            }
            case "TEAM_CHAT_VISIBILITY" -> toggle(player, "Team Chat Visibility",
                    !data.isTeamChatVisible(), data::setTeamChatVisible);
            case "PRICE_TAGS" -> {
                data.setWorthDisplayEnabled(!data.isWorthDisplayEnabled());
                if (data.isWorthDisplayEnabled()) {
                    plugin.getWorthManager().syncWorthDisplay(player);
                } else {
                    plugin.getWorthManager().clearWorthDisplay(player);
                }
                sendToggleMessage(player, "Price Tags", data.isWorthDisplayEnabled());
            }
            case "MONEY_NAMETAGS" -> {
                data.setMoneyNametagsEnabled(!data.isMoneyNametagsEnabled());
                plugin.getMoneyNametagManager().refreshViewer(player);
                sendToggleMessage(player, "Money Nametags", data.isMoneyNametagsEnabled());
            }
            case "DUEL_MUSIC" -> toggle(player, "Duel Music",
                    !data.isDuelMusicEnabled(), data::setDuelMusicEnabled);
            case "QUIET_SPAWN" -> toggle(player, "Quiet Spawn Teleportation",
                    !data.isQuietSpawnEnabled(), data::setQuietSpawnEnabled);
            case "ENTITY_SWEEP_NOTICES" -> toggle(player, "Entity Sweep Notices",
                    !data.isClearEntitiesMessagesEnabled(), data::setClearEntitiesMessagesEnabled);
            case "KEY_ALL_NOTIFICATIONS" -> toggle(player, "Key-All Notifications",
                    !data.isKeyAllNotificationsEnabled(), data::setKeyAllNotificationsEnabled);
            case "TPA_PROMPTS" -> toggle(player, "Ask Before Tpa",
                    !data.isTpaConfirmMenuEnabled(), data::setTpaConfirmMenuEnabled);
            case "ACCEPT_TPAHERE" -> {
                data.setTpaHereRequestsChoice(nextThreeChoice(data.getTpaHereRequestsChoice()));
                sendChoiceMessage(player, "Tpahere Invites", formatThreeChoice(data.getTpaHereRequestsChoice()));
            }
            case "PHANTOM_FREE_ZONE" -> {
                data.setPhantomEnabled(!data.isPhantomEnabled());
                if (!data.isPhantomEnabled()) {
                    long limitSeconds = plugin.getConfigManager().getConfig().getLong("SETTINGS.DISABLE-PHANTOM-SPAWN-LIMIT-SECONDS", -1L);
                    if (limitSeconds > 0) {
                        data.setPhantomDisabledUntil(System.currentTimeMillis() + (limitSeconds * 1000L));
                    } else {
                        data.setPhantomDisabledUntil(0L);
                    }
                } else {
                    data.setPhantomDisabledUntil(0L);
                }
                sendToggleMessage(player, "No Phantoms Nearby", !data.isPhantomEnabled());
            }
            case "PAY_PROMPTS" -> toggle(player, "Ask Before Paying",
                    !data.isPayConfirmMenuEnabled(), data::setPayConfirmMenuEnabled);
            case "SHULKER_SALE_PROMPTS" -> toggle(player, "Ask Before Selling Shulkers",
                    !data.isAskBeforeSellingShulkers(), data::setAskBeforeSellingShulkers);
            case "REMOVE_PEARLS_ON_DEATH" -> toggle(player, "Remove Pearls on Death",
                    !data.isDestroyPearlOnDeath(), data::setDestroyPearlOnDeath);
            case "RANDOMIZED_COORDS" -> {
                boolean nextVal = !data.isRandomizedCoords();
                data.setRandomizedCoords(nextVal);
                plugin.getDatabaseManager().savePlayer(data);
                player.kickPlayer(ColorUtils.colorize("&cThe setting has been changed. Please rejoin."));
            }
            case "DEATH_NOTICES" -> {
                data.setDeathMessagesChoice(nextThreeChoice(data.getDeathMessagesChoice()));
                sendChoiceMessage(player, "Death Notices", formatThreeChoice(data.getDeathMessagesChoice()));
            }
            case "ADVANCEMENT_MESSAGES" -> {
                data.setAdvancementMessagesChoice(nextThreeChoice(data.getAdvancementMessagesChoice()));
                sendChoiceMessage(player, "Advancement Messages",
                        formatThreeChoice(data.getAdvancementMessagesChoice()));
            }
            case "JOIN_QUIT_NOTICES" -> {
                data.setJoinLeaveMessagesChoice(nextThreeChoice(data.getJoinLeaveMessagesChoice()));
                sendChoiceMessage(player, "Arrivals and Departures",
                        formatThreeChoice(data.getJoinLeaveMessagesChoice()));
            }
            case "TELEPORT_ALERTS" -> toggle(player, "Teleport Notices",
                    !data.isTeleportAlertsEnabled(), data::setTeleportAlertsEnabled);
            case "FOLLOW_ALERT_SETTINGS" -> toggle(player, "New Follower Notices",
                    !data.isFollowAlertsEnabled(), data::setFollowAlertsEnabled);
            case "EXPLOSION_SOUNDS" -> toggle(player, "Explosion Sounds",
                    !data.isExplosionSoundsEnabled(), data::setExplosionSoundsEnabled);
            case "DISPLAY_DONUT_PLUS" -> toggle(player, "Display Donut+",
                    !data.isDisplayDonutPlusEnabled(), data::setDisplayDonutPlusEnabled);
            case "NIGHT_VISION" -> {
                boolean enabled = com.bx.ultimateDonutSmp2.utils.NightVisionUtils.toggle(plugin, player);
                sendToggleMessage(player, "Night Vision", enabled);
            }
            default -> {
                return;
            }
        }

        build(player);
    }

    private void renderButton(Player player, PlayerData data, String key, ConfigurationSection section) {
        int slot = section.getInt("SLOT", -1);
        if (slot < 0 || slot >= inventory.getSize()) {
            return;
        }

        ButtonState state = buttonState(player, data, key, section);
        List<String> lore = new ArrayList<>();
        for (String line : section.getStringList("LORE")) {
            lore.add(ColorUtils.colorize(line.replace("{status}", state.status()), player));
        }
        Material material = ItemUtils.parseMaterial(section.getString("MATERIAL", "STONE"));
        String displayName = ColorUtils.colorize(section.getString("DISPLAY-NAME", "&fSetting"), player);
        ItemStack item = ItemUtils.createItem(
                material,
                displayName,
                lore
        );
        if ("NIGHT_VISION".equals(key)) {
            item = toNightVisionPotion(item);
        }
        set(slot, item);
        if (state.clickable()) {
            clickableButtons.put(slot, key);
        }
    }

    private ItemStack toNightVisionPotion(ItemStack item) {
        if (!(item.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta meta)) {
            return item;
        }
        meta.setBasePotionType(org.bukkit.potion.PotionType.NIGHT_VISION);
        item.setItemMeta(meta);
        return item;
    }

    private ButtonState buttonState(Player player, PlayerData data, String key, ConfigurationSection section) {
        if (section != null && section.contains("STATUS-PLACEHOLDER")) {
            String placeholder = section.getString("STATUS-PLACEHOLDER");
            if (placeholder != null && !placeholder.isBlank()) {
                String evaluated = ColorUtils.colorize(placeholder, player).trim();
                if (evaluated.startsWith("%") && evaluated.endsWith("%")) {
                    if (placeholder.equalsIgnoreCase("%player_is_flying%") || placeholder.equalsIgnoreCase("%player_flying%")) {
                        boolean flying = player.isFlying() || player.getAllowFlight();
                        return new ButtonState(flying ? "&aEnabled" : "&cDisabled", true);
                    }
                    if (placeholder.equalsIgnoreCase("%player_is_op%")) {
                        return new ButtonState(player.isOp() ? "&aEnabled" : "&cDisabled", true);
                    }
                    if (placeholder.equalsIgnoreCase("%player_is_sneaking%")) {
                        return new ButtonState(player.isSneaking() ? "&aEnabled" : "&cDisabled", true);
                    }
                    return new ButtonState("&cDisabled", true);
                }
                String lower = evaluated.toLowerCase(java.util.Locale.ROOT);
                if (lower.equals("true") || lower.equals("enabled") || lower.equals("yes") || lower.equals("on") || lower.equals("1")) {
                    return new ButtonState("&aEnabled", true);
                } else if (lower.equals("false") || lower.equals("disabled") || lower.equals("no") || lower.equals("off") || lower.equals("0")) {
                    return new ButtonState("&cDisabled", true);
                } else {
                    return new ButtonState(evaluated, true);
                }
            }
        }
        if (section != null && section.contains("COMMAND")) {
            String cmd = section.getString("COMMAND", "").toLowerCase(java.util.Locale.ROOT);
            if (cmd.contains("fly")) {
                boolean flying = player.isFlying() || player.getAllowFlight();
                return new ButtonState(flying ? "&aEnabled" : "&cDisabled", true);
            }
            return new ButtonState("&aEnabled", true);
        }
        return switch (key) {
            case "PUBLIC_CHAT" -> state(data.isPublicChatEnabled());
            case "PRIVATE_MESSAGES" -> new ButtonState(formatThreeChoice(data.getPrivateMessagesChoice()), true);
            case "SERVER_BROADCASTS" -> state(data.isServerBroadcastsEnabled());
            case "ACTIONBAR_NOTICES" -> state(data.isHotbarMessagesEnabled());
            case "PAYMENT_NOTICES" -> state(data.isPayAlertsEnabled());
            case "BOUNTY_NOTICES" -> state(data.isBountyAlertsEnabled());
            case "AUCTION_NOTIFICATIONS" -> state(data.isAuctionNotificationsEnabled());
            case "CRYSTAL_SPEED" -> state(data.isFastCrystalsEnabled());
            case "TOTEM_EFFECTS" -> state(data.isTotemParticlesEnabled());
            case "EXPLOSION_PARTICLES" -> explosionState(data);
            case "QUICK_AUCTION_PURCHASE" -> quickBuyState(player);
            case "QUICK_AUCTION_SELL" -> quickSellState(player);
            case "MOB_FREE_ZONE" -> {
                boolean disabled = !data.isMobSpawnEnabled();
                if (disabled && data.getMobSpawnDisabledUntil() > 0) {
                    long remainingSecs = (data.getMobSpawnDisabledUntil() - System.currentTimeMillis()) / 1000L;
                    if (remainingSecs > 0) {
                        yield new ButtonState(LanguageManager.filledIn(
                                "&aEnabled &7({1} left)",
                                com.bx.ultimateDonutSmp2.utils.NumberUtils.formatTimeLong(remainingSecs)), true);
                    }
                }
                yield state(disabled);
            }
            case "HIDE_ALL_PLAYERS" -> state(data.isHideAllPlayersEnabled());
            case "SHOW_SCOREBOARD" -> state(data.isScoreboardVisible());
            case "SHOW_MONEY" -> state(data.isShowMoneyLine());
            case "SHOW_SHARDS" -> state(data.isShowShardsLine());
            case "SHOW_KILLS" -> state(data.isShowKillsLine());
            case "SHOW_DEATHS" -> state(data.isShowDeathsLine());
            case "SHOW_PLAYTIME" -> state(data.isShowPlaytimeLine());
            case "SCOREBOARD_STYLE" ->
                    new ButtonState(plugin.getScoreboardManager().styleOf(data).display(), true);
            case "COMBAT_TIMER" -> state(data.isCombatTimerEnabled());
            case "AUTO_CONFIRM_TPAS" -> state(data.isTpauto() && data.isAutoTpaHereEnabled());
            case "NOTIFICATION_SOUNDS" -> state(data.isNotificationSoundsEnabled());
            case "RTP_COORDINATES" -> state(data.isRtpCoordinatesEnabled());
            case "ORDER_NOTIFICATIONS" -> state(data.isOrderNotificationsEnabled());
            case "DUEL_REQUESTS" -> state(data.isDuelRequestsEnabled());
            case "ACCEPT_TPA" -> new ButtonState(formatThreeChoice(data.getTpaRequestsChoice()), true);
            case "ACCEPT_TEAM_INVITES" -> state(data.isTeamInvitesEnabled());
            case "ACCEPT_PAYMENTS" -> new ButtonState(formatThreeChoice(data.getPaymentsChoice()), true);
            case "TEAM_CHAT_VISIBILITY" -> state(data.isTeamChatVisible());
            case "PRICE_TAGS" -> state(data.isWorthDisplayEnabled());
            case "MONEY_NAMETAGS" -> state(data.isMoneyNametagsEnabled());
            case "DUEL_MUSIC" -> state(data.isDuelMusicEnabled());
            case "QUIET_SPAWN" -> state(data.isQuietSpawnEnabled());
            case "ENTITY_SWEEP_NOTICES" -> state(data.isClearEntitiesMessagesEnabled());
            case "KEY_ALL_NOTIFICATIONS" -> state(data.isKeyAllNotificationsEnabled());
            case "TPA_PROMPTS" -> state(data.isTpaConfirmMenuEnabled());
            case "ACCEPT_TPAHERE" -> new ButtonState(formatThreeChoice(data.getTpaHereRequestsChoice()), true);
            case "PHANTOM_FREE_ZONE" -> {
                boolean disabled = !data.isPhantomEnabled();
                if (disabled && data.getPhantomDisabledUntil() > 0) {
                    long remainingSecs = (data.getPhantomDisabledUntil() - System.currentTimeMillis()) / 1000L;
                    if (remainingSecs > 0) {
                        yield new ButtonState(LanguageManager.filledIn(
                                "&aEnabled &7({1} left)",
                                com.bx.ultimateDonutSmp2.utils.NumberUtils.formatTimeLong(remainingSecs)), true);
                    }
                }
                yield state(disabled);
            }
            case "PAY_PROMPTS" -> state(data.isPayConfirmMenuEnabled());
            case "SHULKER_SALE_PROMPTS" -> state(data.isAskBeforeSellingShulkers());
            case "REMOVE_PEARLS_ON_DEATH" -> state(data.isDestroyPearlOnDeath());
            case "RANDOMIZED_COORDS" -> state(data.isRandomizedCoords());
            case "DEATH_NOTICES" -> new ButtonState(formatThreeChoice(data.getDeathMessagesChoice()), true);
            case "ADVANCEMENT_MESSAGES" -> new ButtonState(formatThreeChoice(data.getAdvancementMessagesChoice()), true);
            case "JOIN_QUIT_NOTICES" -> new ButtonState(formatThreeChoice(data.getJoinLeaveMessagesChoice()), true);
            case "TELEPORT_ALERTS" -> state(data.isTeleportAlertsEnabled());
            case "FOLLOW_ALERT_SETTINGS" -> state(data.isFollowAlertsEnabled());
            case "EXPLOSION_SOUNDS" -> state(data.isExplosionSoundsEnabled());
            case "DISPLAY_DONUT_PLUS" -> state(data.isDisplayDonutPlusEnabled());
            case "NIGHT_VISION" -> state(com.bx.ultimateDonutSmp2.utils.NightVisionUtils.isEnabled(plugin, player));
            default -> new ButtonState("", false);
        };
    }

    private ButtonState explosionState(PlayerData data) {
        return plugin.getExplosionParticleFilter() != null
                && plugin.getExplosionParticleFilter().isAvailable()
                ? state(data.isExplosionParticlesEnabled())
                : new ButtonState("&cUnavailable", false);
    }

    private ButtonState quickBuyState(Player player) {
        if (!PermissionUtils.has(player, "ultimatedonutsmp2.auctionhouse.fastbuy")
                && !PermissionUtils.has(player, "donutauction.fastbuy")) {
            return new ButtonState("&cNo permission", false);
        }
        if (preferenceLoading || quickBuyEnabled == null) {
            return new ButtonState("&eLoading...", false);
        }
        return state(quickBuyEnabled);
    }

    private ButtonState quickSellState(Player player) {
        if (!PermissionUtils.has(player, "ultimatedonutsmp2.auctionhouse.fastsell")
                && !PermissionUtils.has(player, "donutauction.fastsell")) {
            return new ButtonState("&cNo permission", false);
        }
        if (preferenceLoading || quickSellEnabled == null) {
            return new ButtonState("&eLoading...", false);
        }
        return state(quickSellEnabled);
    }

    private void loadPreference(Player player) {
        UUID playerId = player.getUniqueId();
        if (!playerId.equals(preferencePlayerId)) {
            preferencePlayerId = playerId;
            quickBuyEnabled = null;
            quickSellEnabled = null;
            preferenceLoading = false;
        }
        if (quickBuyEnabled != null || quickSellEnabled != null || preferenceLoading
                || plugin.getAuctionHouseManager() == null) {
            return;
        }
        preferenceLoading = true;
        plugin.getAuctionHouseManager().getPreferenceAsync(playerId).whenComplete((preference, error) ->
                runPlayer(player, () -> {
                    preferenceLoading = false;
                    quickBuyEnabled = error == null && preference != null
                            ? preference.fastBuyEnabled()
                            : Boolean.FALSE;
                    quickSellEnabled = error == null && preference != null
                            ? preference.fastSellEnabled()
                            : Boolean.FALSE;
                    rebuildIfOpen(player);
                }));
    }

    private void toggleQuickBuy(Player player) {
        if (quickBuyEnabled == null || plugin.getAuctionHouseManager() == null) {
            return;
        }
        boolean previous = quickBuyEnabled;
        boolean enabled = !previous;
        quickBuyEnabled = enabled;
        plugin.getAuctionHouseManager().getPreferenceAsync(player.getUniqueId())
                .thenCompose(preference -> {
                    preference.fastBuyEnabled(enabled);
                    return plugin.getAuctionHouseManager().savePreference(preference);
                })
                .whenComplete((ignored, error) -> runPlayer(player, () -> {
                    if (error != null) {
                        quickBuyEnabled = previous;
                        player.sendMessage(ColorUtils.toComponent(
                                "&cUnable to save quick auction purchase setting."
                        ));
                    } else {
                        sendToggleMessage(player, "Quick auction purchases", enabled);
                    }
                    rebuildIfOpen(player);
                }));
    }

    private void toggleQuickSell(Player player) {
        if (quickSellEnabled == null || plugin.getAuctionHouseManager() == null) {
            return;
        }
        boolean previous = quickSellEnabled;
        boolean enabled = !previous;
        quickSellEnabled = enabled;
        plugin.getAuctionHouseManager().getPreferenceAsync(player.getUniqueId())
                .thenCompose(preference -> {
                    preference.fastSellEnabled(enabled);
                    return plugin.getAuctionHouseManager().savePreference(preference);
                })
                .whenComplete((ignored, error) -> runPlayer(player, () -> {
                    if (error != null) {
                        quickSellEnabled = previous;
                        player.sendMessage(ColorUtils.toComponent(
                                "&cUnable to save quick auction sell setting."
                        ));
                    } else {
                        sendToggleMessage(player, "Quick auction sells", enabled);
                    }
                    rebuildIfOpen(player);
                }));
    }

    private void toggle(Player player, String label, boolean enabled, BooleanSetter setter) {
        setter.set(enabled);
        sendToggleMessage(player, label, enabled);
    }

    /** Toggles one sidebar line and redraws the scoreboard so the change shows without a relog. */
    private void toggleSidebarLine(Player player, String label, boolean enabled, BooleanSetter setter) {
        setter.set(enabled);
        plugin.getScoreboardManager().applyVisibility(player);
        sendToggleMessage(player, label, enabled);
    }

    private void sendToggleMessage(Player player, String label, boolean enabled) {
        sendChoiceMessage(player, label, enabled ? "&aEnabled" : "&cDisabled");
    }

    private void sendChoiceMessage(Player player, String label, String choiceText) {
        player.sendMessage(ColorUtils.toComponent(plugin.getPlayerSettingToggles().changedMessage(
                clickedName.isBlank() ? label : clickedName, LanguageManager.translateBuiltInText(choiceText))));
    }

    private ButtonState state(boolean enabled) {
        return new ButtonState(LanguageManager.translateBuiltInText(enabled ? "&aEnabled" : "&cDisabled"), true);
    }

    private String formatThreeChoice(ThreeChoice choice) {
        return LanguageManager.translateBuiltInText(switch (choice) {
            case OFF -> "&cOff";
            case ANYONE -> "&aAnyone";
            case FRIENDS_FOLLOWED -> "&eFriends/Followed";
        });
    }

    private ThreeChoice nextThreeChoice(ThreeChoice current) {
        int nextOrdinal = (current.ordinal() + 1) % ThreeChoice.values().length;
        return ThreeChoice.values()[nextOrdinal];
    }

    private boolean containsEnabledButton(ConfigurationSection buttons, String key) {
        return buttons.contains(key) && PlayerSettingDefaults.isOptionEnabled(buttons, key);
    }

    private boolean shouldRenderButton(String key, ConfigurationSection section) {
        if (!PlayerSettingDefaults.isOptionEnabled(section)) {
            return false;
        }
        if (section != null && (section.contains("COMMAND") || section.contains("STATUS-PLACEHOLDER"))) {
            return true;
        }
        if (!VALID_SETTINGS.contains(key)) {
            return false;
        }
        return !"DUEL_REQUESTS".equals(key)
                || (plugin.getDuelManager() != null && plugin.getDuelManager().isEnabled());
    }

    private void rebuildIfOpen(Player player) {
        if (player.isOnline() && isShownTo(player)) {
            build(player);
        }
    }

    private void runPlayer(Player player, Runnable action) {
        plugin.getSpigotScheduler().runEntity(player, action);
    }

    @FunctionalInterface
    private interface BooleanSetter {
        void set(boolean value);
    }

    private record ButtonState(String status, boolean clickable) {
    }
}
