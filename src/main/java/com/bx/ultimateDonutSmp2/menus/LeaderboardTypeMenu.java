package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.LeaderboardManager;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class LeaderboardTypeMenu extends BaseMenu {

    private static final String MENU_PATH = "TOP-PLAYERS-MENU.TYPE-RANKING";
    private static final int[] ENTRY_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private final LeaderboardManager.LeaderboardType type;
    private int page;

    public LeaderboardTypeMenu(UltimateDonutSmp2 plugin, LeaderboardManager.LeaderboardType type) {
        this(plugin, type, 0);
    }

    public LeaderboardTypeMenu(UltimateDonutSmp2 plugin, LeaderboardManager.LeaderboardType type, int page) {
        super(
                plugin,
                plugin.getConfigManager().getMenus()
                        .getString(MENU_PATH + ".TITLE", "&8{type}")
                        .replace("{type}", plugin.getLeaderboardManager().getDisplayName(type)),
                plugin.getConfigManager().getMenus().getInt(MENU_PATH + ".SIZE", 54)
        );
        this.type = type;
        this.page = Math.max(0, page);
    }

    @Override
    public void build(Player player) {
        clear();
        fill("TOP-PLAYERS-MENU", Material.GRAY_STAINED_GLASS_PANE);

        int offset = page * ENTRY_SLOTS.length;
        List<LeaderboardManager.LeaderboardEntry> entries =
                plugin.getLeaderboardManager().getEntries(type, offset, ENTRY_SLOTS.length);

        for (int i = 0; i < entries.size() && i < ENTRY_SLOTS.length; i++) {
            set(ENTRY_SLOTS[i], createEntryItem(entries.get(i), ENTRY_SLOTS[i]));
        }

        if (entries.isEmpty()) {
            set(22, button("EMPTY-BUTTON", Material.BARRIER, "&cNo leaderboard data",
                    List.of("&7No players have data in this category yet."), Map.of()));
        }

        set(45, button("RETURN-BUTTON", Material.RED_STAINED_GLASS_PANE, "&cBack",
                List.of("&7Return to leaderboard menu."), Map.of()));

        if (page > 0) {
            set(48, ItemUtils.createItem(
                    Material.ARROW,
                    previousPageTitle(),
                    previousPageLore()
            ));
        }

        if ((page + 1) * ENTRY_SLOTS.length < plugin.getLeaderboardManager().getTotalEntries(type)) {
            set(50, ItemUtils.createItem(
                    Material.ARROW,
                    nextPageTitle(),
                    nextPageLore()
            ));
        }

        set(49, button("PAGE-BUTTON", currentTypeMaterial(), "&6{type}",
                List.of("&7Page: &f{page}", "&7Entries shown: &f{shown}"),
                Map.of("type", plugin.getLeaderboardManager().getDisplayName(type),
                        "page", String.valueOf(page + 1),
                        "shown", String.valueOf(entries.size()))));

        set(53, createPlayerRankItem(player));
    }

    @Override
    public void handleClick(int slot, Player player) {
        if (slot == 45) {
            SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
            new LeaderboardMenu(plugin).open(player);
            return;
        }

        if (slot == 48 && page > 0) {
            playPageTurn(player);
            page--;
            build(player);
            return;
        }

        if (slot == 50 && (page + 1) * ENTRY_SLOTS.length < plugin.getLeaderboardManager().getTotalEntries(type)) {
            playPageTurn(player);
            page++;
            build(player);
        }
    }

    private ItemStack button(String key, Material material, String title, List<String> lore, Map<String, String> values) {
        ConfigurationSection section = plugin.getConfigManager().getMenus()
                .getConfigurationSection(MENU_PATH + "." + key);
        Material configured = ItemUtils.parseMaterial(valueOrDefault(section, "MATERIAL", material.name()));
        return ItemUtils.createItem(
                configured == null ? material : configured,
                applyPlaceholders(valueOrDefault(section, "TITLE", title), values),
                applyPlaceholders(section == null ? lore : ItemUtils.readLore(section, "LORE", lore), values)
        );
    }

    private ItemStack createEntryItem(LeaderboardManager.LeaderboardEntry entry, int slot) {
        ConfigurationSection buttonSection = plugin.getConfigManager().getMenus().getConfigurationSection(MENU_PATH + ".BUTTON");
        String rawName = entry.playerData().getUsername();
        String playerName = plugin.getHideManager() != null
                ? plugin.getHideManager().publicName(entry.playerData().getUuid(), rawName)
                : rawName;
        String typeName = plugin.getLeaderboardManager().getDisplayName(type);
        String value = plugin.getLeaderboardManager().formatValue(type, entry.playerData());

        Map<String, String> placeholders = new LinkedHashMap<>();
        placeholders.put("player", ColorUtils.preserveCase(playerName));
        placeholders.put("type", typeName);
        placeholders.put("value", value);
        placeholders.put("position", String.valueOf(entry.position()));

        Material material = ItemUtils.parseMaterial(valueOrDefault(buttonSection, "MATERIAL", "PLAYER_HEAD"));
        ItemStack item = ItemUtils.createItem(
                material,
                applyPlaceholders(valueOrDefault(buttonSection, "DISPLAY-NAME", "&b{player}"), placeholders),
                applyPlaceholders(getLore(buttonSection, "LORE"), placeholders)
        );

        if (material == Material.PLAYER_HEAD && item.getItemMeta() instanceof SkullMeta meta) {
            applyHead(meta, entry.playerData().getUuid(), entry.playerData().getUsername(), slot);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createPlayerRankItem(Player player) {
        LeaderboardManager.LeaderboardEntry entry = plugin.getLeaderboardManager()
                .getPlayerEntry(player.getUniqueId(), type);
        if (entry == null) {
            ConfigurationSection section = plugin.getConfigManager().getMenus()
                    .getConfigurationSection(MENU_PATH + ".OWN-RANK-BUTTON");
            List<String> lore = List.of("&7No data available for this category.");
            return ItemUtils.createItem(
                    Material.PLAYER_HEAD,
                    valueOrDefault(section, "TITLE", "&eYour rank"),
                    section == null ? lore : ItemUtils.readLore(section, "NO-RANK-LORE", lore)
            );
        }

        PlayerData data = entry.playerData();
        ItemStack item = button("OWN-RANK-BUTTON", Material.PLAYER_HEAD, "&eYour rank",
                List.of("&7Player: &f{player}", "&7Position: &f#{position}", "&7Value: &f{value}"),
                Map.of("player", ColorUtils.preserveCase(data.getUsername()),
                        "position", String.valueOf(entry.position()),
                        "value", plugin.getLeaderboardManager().formatValue(type, data)));

        if (item.getItemMeta() instanceof SkullMeta meta) {
            meta.setOwningPlayer(player);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void applyHead(SkullMeta meta, java.util.UUID uuid, String name, int slot) {
        if (plugin.getPlayerSkinManager() != null) {
            int shownPage = page;
            plugin.getPlayerSkinManager().applyCachedHead(meta, uuid, name, texture -> {
                if (page == shownPage) {
                    showFetchedSkin(slot, texture.value());
                }
            });
            return;
        }
        Player online = uuid == null ? null : Bukkit.getPlayer(uuid);
        if (online != null) {
            meta.setOwningPlayer(online);
        }
    }

    private void showFetchedSkin(int slot, String texture) {
        ItemStack item = inventory.getItem(slot);
        if (item != null && item.getItemMeta() instanceof SkullMeta meta
                && ItemUtils.applyTextureToSkullMeta(meta, texture)) {
            item.setItemMeta(meta);
            inventory.setItem(slot, item);
        }
    }

    private Material currentTypeMaterial() {
        ConfigurationSection buttons = plugin.getConfigManager().getMenus().getConfigurationSection("TOP-PLAYERS-MENU.BUTTONS");
        if (buttons == null) {
            return Material.NETHER_STAR;
        }

        for (String key : buttons.getKeys(false)) {
            ConfigurationSection section = buttons.getConfigurationSection(key);
            if (section == null) {
                continue;
            }

            LeaderboardManager.LeaderboardType configuredType = plugin.getLeaderboardManager()
                    .parseType(section.getString("TYPE"))
                    .orElse(null);
            if (configuredType == type) {
                return ItemUtils.parseMaterial(section.getString("MATERIAL", "NETHER_STAR"));
            }
        }
        return Material.NETHER_STAR;
    }

    private String previousPageTitle() {
        return plugin.getConfigManager().getMenus()
                .getString("GLOBAL.PAGING.RETURN-BUTTON", "&aBack");
    }

    private List<String> previousPageLore() {
        return getLore(plugin.getConfigManager().getMenus().getConfigurationSection("GLOBAL.PAGING"), "RETURN-LORE");
    }

    private String nextPageTitle() {
        return plugin.getConfigManager().getMenus()
                .getString("GLOBAL.PAGING.FORWARD-BUTTON", "&aNext");
    }

    private List<String> nextPageLore() {
        return getLore(plugin.getConfigManager().getMenus().getConfigurationSection("GLOBAL.PAGING"), "FORWARD-LORE");
    }

    private String valueOrDefault(ConfigurationSection section, String key, String fallback) {
        if (section == null) {
            return fallback;
        }
        return section.getString(key, fallback);
    }

    private List<String> getLore(ConfigurationSection section, String key) {
        if (section == null) {
            return List.of();
        }
        if (section.isList(key)) {
            return new ArrayList<>(section.getStringList(key));
        }

        String singleLine = section.getString(key);
        if (singleLine == null || singleLine.isBlank()) {
            return List.of();
        }
        return List.of(singleLine);
    }

    private List<String> applyPlaceholders(List<String> lines, Map<String, String> placeholders) {
        List<String> replaced = new ArrayList<>();
        for (String line : lines) {
            replaced.add(applyPlaceholders(line, placeholders));
        }
        return replaced;
    }

    private String applyPlaceholders(String text, Map<String, String> placeholders) {
        String resolved = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            resolved = resolved.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return resolved;
    }
}
