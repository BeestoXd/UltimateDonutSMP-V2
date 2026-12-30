package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogSupport;
import com.bx.ultimateDonutSmp2.dialogs.screens.BountyDialog;
import com.bx.ultimateDonutSmp2.managers.BedrockChatPrompt;
import com.bx.ultimateDonutSmp2.managers.TablistManager;
import com.bx.ultimateDonutSmp2.models.Bounty;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Bounty GUI matching Design/Bounty specifications.
 */
public class BountyMenu extends BaseMenu {

    public static final int PREVIOUS_PAGE_SLOT = 45;
    public static final int SORT_SLOT = 48;
    public static final int REFRESH_SLOT = 49;
    public static final int SEARCH_SLOT = 50;
    public static final int NEXT_PAGE_SLOT = 53;
    public static final int MAX_ITEMS_PER_PAGE = 45;

    public static final List<MenuGridLayout.ControlSpec> CONTROL_SPECS = List.of(
            new MenuGridLayout.ControlSpec("PREV", "PREVIOUS-PAGE-BUTTON", 'P', PREVIOUS_PAGE_SLOT),
            new MenuGridLayout.ControlSpec("SORT", "ORDER-BUTTON", 'S', SORT_SLOT),
            new MenuGridLayout.ControlSpec("REFRESH", "RELOAD-BUTTON", 'R', REFRESH_SLOT),
            new MenuGridLayout.ControlSpec("SEARCH", "FIND-BUTTON", 'F', SEARCH_SLOT),
            new MenuGridLayout.ControlSpec("NEXT", "NEXT-PAGE-BUTTON", 'N', NEXT_PAGE_SLOT)
    );

    private final List<Bounty> displayedBounties = new ArrayList<>();
    private final Map<Integer, Bounty> displayedSlotBounties = new HashMap<>();
    private int page;
    private int totalPages = 1;
    private boolean hasPreviousPage;
    private boolean hasNextPage;
    private boolean sortByRecent = true;
    private String searchQuery;
    private MenuGridLayout activeLayout;

    public BountyMenu(UltimateDonutSmp2 plugin) {
        this(plugin, 0, null, true);
    }

    public BountyMenu(UltimateDonutSmp2 plugin, int page, String searchQuery, boolean sortByRecent) {
        super(
                plugin,
                formatTitle(plugin, page),
                MenuGridLayout.resolveSize(
                        plugin.getConfigManager().getMenus().getConfigurationSection("BOUNTY-BOARD-MENU"),
                        plugin.getConfigManager().getMenus().getInt("BOUNTY-BOARD-MENU.SIZE", 54)
                )
        );
        this.page = Math.max(0, page);
        this.searchQuery = searchQuery;
        this.sortByRecent = sortByRecent;
    }

    private static String formatTitle(UltimateDonutSmp2 plugin, int page) {
        String template = plugin.getConfigManager().getMenus().getString("BOUNTY-BOARD-MENU.TITLE", "&8Bounties (Page {page})");
        return template.replace("{page}", String.valueOf(page + 1));
    }

    @Override
    public void build(Player player) {
        clear();
        displayedBounties.clear();
        displayedSlotBounties.clear();

        FileConfiguration menus = plugin.getConfigManager().getMenus();
        activeLayout = resolveLayout(menus);
        activeLayout.applyFiller(this);
        int maxItems = activeLayout.isActive()
                ? Math.max(1, activeLayout.contentSlots().size())
                : menus.getInt("BOUNTY-BOARD-MENU.ENTRIES-PER-PAGE", MAX_ITEMS_PER_PAGE);

        List<Bounty> allBounties = new ArrayList<>(plugin.getBountyManager().getAllBounties());
        if (searchQuery != null && !searchQuery.isBlank()) {
            String lowerQuery = searchQuery.toLowerCase(java.util.Locale.ROOT);
            allBounties = allBounties.stream()
                    .filter(bounty -> {
                        String name = plugin.getBountyManager().getDisplayName(bounty.getTargetUuid());
                        return name.toLowerCase(java.util.Locale.ROOT).contains(lowerQuery);
                    })
                    .collect(Collectors.toCollection(ArrayList::new));
        }

        Comparator<Bounty> comparator;
        if (sortByRecent) {
            comparator = Comparator.comparingLong(Bounty::getTimestamp).reversed();
        } else {
            comparator = Comparator.comparingDouble(Bounty::getAmount).reversed();
        }
        allBounties.sort(comparator.thenComparing(bounty ->
                plugin.getBountyManager().getDisplayName(bounty.getTargetUuid()), String.CASE_INSENSITIVE_ORDER));

        totalPages = Math.max(1, (int) Math.ceil(allBounties.size() / (double) maxItems));
        if (page >= totalPages) {
            page = totalPages - 1;
        }
        if (page < 0) {
            page = 0;
        }

        int startIndex = page * maxItems;
        int endIndex = Math.min(startIndex + maxItems, allBounties.size());
        hasPreviousPage = hasPreviousPage(page);
        hasNextPage = hasNextPage(page, allBounties.size(), maxItems);

        for (int index = startIndex; index < endIndex; index++) {
            Bounty bounty = allBounties.get(index);
            int invSlot = activeLayout.contentSlotAt(index - startIndex);
            if (invSlot < 0) {
                break;
            }
            set(invSlot, createBountyItem(menus, bounty));
            displayedBounties.add(bounty);
            displayedSlotBounties.put(invSlot, bounty);
        }

        buildNavigation(player, menus);
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        FileConfiguration menus = plugin.getConfigManager().getMenus();
        MenuGridLayout layout = activeLayout != null ? activeLayout : resolveLayout(menus);

        if (layout.matchesControl("PREV", slot)) {
            if (dispatchButtonCommand(menus, "PREVIOUS-PAGE-BUTTON", player)) {
                return;
            }
            if (hasPreviousPage) {
                SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.PAGE-FLIP"));
                new BountyMenu(plugin, page - 1, searchQuery, sortByRecent).open(player);
            }
            return;
        }

        if (layout.matchesControl("SORT", slot)) {
            if (dispatchButtonCommand(menus, "ORDER-BUTTON", player)) {
                return;
            }
            SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
            sortByRecent = !sortByRecent;
            page = 0;
            build(player);
            return;
        }

        if (layout.matchesControl("REFRESH", slot)) {
            if (dispatchButtonCommand(menus, "RELOAD-BUTTON", player)) {
                return;
            }
            SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
            build(player);
            return;
        }

        if (layout.matchesControl("SEARCH", slot)) {
            if (dispatchButtonCommand(menus, "FIND-BUTTON", player)) {
                return;
            }
            SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
            if (clickType != null && clickType.isRightClick() && searchQuery != null && !searchQuery.isBlank()) {
                searchQuery = null;
                page = 0;
                build(player);
                return;
            }

            Consumer<String> apply = text -> {
                if (text == null || text.isBlank() || text.equalsIgnoreCase("cancel")) {
                    new BountyMenu(plugin, page, searchQuery, sortByRecent).open(player);
                } else {
                    new BountyMenu(plugin, 0, text.trim(), sortByRecent).open(player);
                }
            };
            if (BedrockChatPrompt.askIfBedrock(
                    plugin,
                    player,
                    BedrockChatPrompt.Kind.PLAYER_SEARCH,
                    plugin.getConfigManager().getMessageOrDefault(
                            "BOUNTY.BEDROCK_SEARCH_PROMPT",
                            "&7Type a player name in chat. Type &ccancel &7to go back."
                    ),
                    searchQuery,
                    text -> {
                        if (text != null && text.isEmpty()) {
                            new BountyMenu(plugin, 0, null, sortByRecent).open(player);
                        } else {
                            apply.accept(text);
                        }
                    }
            )) {
                return;
            }

            if (DialogSupport.isAvailable() && plugin.getDialogManager() != null) {
                BountyDialog dialog = plugin.getDialogManager().getScreen(BountyDialog.class);
                if (dialog != null && dialog.openSearch(player, searchQuery, sortByRecent, page)) {
                    return;
                }
            }

            org.bukkit.configuration.ConfigurationSection config = plugin.getConfigManager().getMenus()
                    .getConfigurationSection("BOUNTY-BOARD-MENU.SEARCH_SIGN");
            com.bx.ultimateDonutSmp2.utils.SignInputUtil.openFromConfig(plugin, player, config, apply);
            return;
        }

        if (layout.matchesControl("NEXT", slot)) {
            if (dispatchButtonCommand(menus, "NEXT-PAGE-BUTTON", player)) {
                return;
            }
            if (hasNextPage) {
                SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.PAGE-FLIP"));
                new BountyMenu(plugin, page + 1, searchQuery, sortByRecent).open(player);
            }
            return;
        }

        Bounty bounty = displayedSlotBounties.get(slot);
        if (bounty == null) {
            return;
        }

        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
        String msg = plugin.getConfigManager().getMessage("BOUNTY.ALREADY-WANTED",
                "{player}", plugin.getBountyManager().getDisplayName(bounty.getTargetUuid()),
                "{amount}", NumberUtils.format(bounty.getAmount()),
                "{amount_formatted}", plugin.getCurrencyManager().formatMoney(bounty.getAmount()));
        player.sendMessage(ColorUtils.toComponent(msg));
    }

    private ItemStack createBountyItem(FileConfiguration menus, Bounty bounty) {
        String playerName = plugin.getBountyManager().getDisplayName(bounty.getTargetUuid());
        String displayName = menus.getString("BOUNTY-BOARD-MENU.TARGET-BUTTON.NAME", "&#00fc88{player}")
                .replace("{player}", playerName);

        String nicePrice = NumberUtils.formatNice(bounty.getAmount());
        String formattedPrice = "$" + nicePrice;

        List<String> rawLore = menus.getStringList("BOUNTY-BOARD-MENU.TARGET-BUTTON.LORE");
        if (rawLore.isEmpty()) {
            rawLore = List.of("&fReward: &7${price}");
        }

        List<String> lore = rawLore.stream()
                .map(line -> line.replace("{player}", playerName)
                        .replace("{price}", nicePrice)
                        .replace("{price_formatted}", formattedPrice)
                        .replace("{price_raw}", NumberUtils.format(bounty.getAmount()))
                        .replace("{amount}", NumberUtils.format(bounty.getAmount())))
                .toList();

        Material material = ItemUtils.parseMaterial(
                menus.getString("BOUNTY-BOARD-MENU.TARGET-BUTTON.MATERIAL", "PLAYER_HEAD")
        );

        if (material != Material.PLAYER_HEAD) {
            return ItemUtils.createItem(material, displayName, lore);
        }

        ItemStack item = ItemUtils.createItem(material, displayName, lore);
        if (!(item.getItemMeta() instanceof SkullMeta meta)) {
            return item;
        }

        UUID targetUuid = bounty.getTargetUuid();
        meta.setOwningPlayer(resolveOfflinePlayer(targetUuid));

        if (plugin.getPlayerSkinManager() != null) {
            TablistManager.SkinTexture texture = plugin.getPlayerSkinManager().resolveSkinTexture(targetUuid, playerName);
            if (texture != null && texture.isValid()) {
                ItemUtils.applyTextureToSkullMeta(meta, texture.value());
            } else {
                plugin.getPlayerSkinManager().resolveSkinTextureAsync(targetUuid, playerName, resolved -> {
                    if (resolved != null && resolved.isValid()) {
                        updateBountySkullIfOpen(targetUuid, resolved.value());
                    }
                });
            }
        }

        item.setItemMeta(meta);
        return item;
    }

    private void updateBountySkullIfOpen(UUID targetUuid, String textureValue) {
        if (textureValue == null || textureValue.isBlank() || targetUuid == null) {
            return;
        }
        for (Map.Entry<Integer, Bounty> entry : displayedSlotBounties.entrySet()) {
            if (targetUuid.equals(entry.getValue().getTargetUuid())) {
                int slot = entry.getKey();
                ItemStack item = getInventory().getItem(slot);
                if (item != null && item.getItemMeta() instanceof SkullMeta meta) {
                    ItemUtils.applyTextureToSkullMeta(meta, textureValue);
                    item.setItemMeta(meta);
                    getInventory().setItem(slot, item);
                }
                break;
            }
        }
    }

    private void buildNavigation(Player player, FileConfiguration menus) {
        MenuGridLayout layout = activeLayout != null ? activeLayout : resolveLayout(menus);

        // Slot 45: Previous page (only if page > 0 or overridden with COMMAND)
        if (hasPreviousPage || hasButtonCommand(menus, "PREVIOUS-PAGE-BUTTON")) {
            Material prevMaterial = ItemUtils.parseMaterial(menus.getString("BOUNTY-BOARD-MENU.PREVIOUS-PAGE-BUTTON.MATERIAL", "ARROW"));
            String prevName = menus.getString("BOUNTY-BOARD-MENU.PREVIOUS-PAGE-BUTTON.NAME", "&fPrevious page");
            List<String> prevLore = menus.getStringList("BOUNTY-BOARD-MENU.PREVIOUS-PAGE-BUTTON.LORE");
            if (prevLore.isEmpty()) {
                prevLore = List.of("&o&7One page back");
            }
            layout.place(this, "PREV", ItemUtils.createItem(prevMaterial, prevName, prevLore));
        }

        // Slot 48: Sort (Hopper) matching 1.png and 2.png
        Material sortMaterial = ItemUtils.parseMaterial(menus.getString("BOUNTY-BOARD-MENU.ORDER-BUTTON.MATERIAL", "HOPPER"));
        String sortName = menus.getString("BOUNTY-BOARD-MENU.ORDER-BUTTON.NAME", "&fSort");
        List<String> sortLore;
        if (sortByRecent) {
            sortLore = menus.getStringList("BOUNTY-BOARD-MENU.ORDER-BUTTON.LORE-AMOUNT");
            if (sortLore.isEmpty()) {
                sortLore = List.of("&fClick to sort (Amount)");
            }
        } else {
            sortLore = menus.getStringList("BOUNTY-BOARD-MENU.ORDER-BUTTON.LORE-RECENT");
            if (sortLore.isEmpty()) {
                sortLore = List.of("&fClick to sort (Recently Set)");
            }
        }
        layout.place(this, "SORT", ItemUtils.createItem(sortMaterial, sortName, sortLore));

        // Slot 49: Refresh / Bounties info (Skeleton Skull) matching 3.png
        Material refreshMaterial = ItemUtils.parseMaterial(menus.getString("BOUNTY-BOARD-MENU.RELOAD-BUTTON.MATERIAL", "SKELETON_SKULL"));
        String refreshName = menus.getString("BOUNTY-BOARD-MENU.RELOAD-BUTTON.NAME", "&fBounties");
        List<String> refreshLore = menus.getStringList("BOUNTY-BOARD-MENU.RELOAD-BUTTON.LORE");
        if (refreshLore.isEmpty()) {
            refreshLore = List.of(
                    "&fLoad the list again",
                    "",
                    "&7To put a price on somebody:",
                    "&7/bounty add [player] [amount]"
            );
        }
        layout.place(this, "REFRESH", ItemUtils.createItem(refreshMaterial, refreshName, refreshLore));

        // Slot 50: Search (Oak Sign) matching 4.png
        Material searchMaterial = ItemUtils.parseMaterial(menus.getString("BOUNTY-BOARD-MENU.FIND-BUTTON.MATERIAL", "OAK_SIGN"));
        String searchName = menus.getString("BOUNTY-BOARD-MENU.FIND-BUTTON.NAME", "&fSearch");
        List<String> searchLore = new ArrayList<>();
        List<String> rawSearchLore = menus.getStringList("BOUNTY-BOARD-MENU.FIND-BUTTON.LORE");
        if (rawSearchLore.isEmpty()) {
            searchLore.add("&7Start a search");
        } else {
            searchLore.addAll(rawSearchLore);
        }
        searchLore.addAll(ActiveSearch.lore(plugin, player, searchQuery));
        layout.place(this, "SEARCH", ItemUtils.createItem(searchMaterial, searchName, searchLore));

        // Slot 53: Next page (Arrow) - only appears if there is a next page or overridden with COMMAND
        if (hasNextPage || hasButtonCommand(menus, "NEXT-PAGE-BUTTON")) {
            Material nextMaterial = ItemUtils.parseMaterial(menus.getString("BOUNTY-BOARD-MENU.NEXT-PAGE-BUTTON.MATERIAL", "ARROW"));
            String nextName = menus.getString("BOUNTY-BOARD-MENU.NEXT-PAGE-BUTTON.NAME", "&fNext page");
            List<String> nextLore = menus.getStringList("BOUNTY-BOARD-MENU.NEXT-PAGE-BUTTON.LORE");
            if (nextLore.isEmpty()) {
                nextLore = List.of("&o&7One page forward");
            }
            layout.place(this, "NEXT", ItemUtils.createItem(nextMaterial, nextName, nextLore));
        }
    }

    private MenuGridLayout resolveLayout(FileConfiguration menus) {
        return MenuGridLayout.parse(menus.getConfigurationSection("BOUNTY-BOARD-MENU"), CONTROL_SPECS);
    }

    private boolean hasButtonCommand(FileConfiguration menus, String buttonKey) {
        return MenuButtonCommand.hasCommand(menus, "BOUNTY-BOARD-MENU." + buttonKey + ".COMMAND");
    }

    private boolean dispatchButtonCommand(FileConfiguration menus, String buttonKey, Player player) {
        if (!hasButtonCommand(menus, buttonKey)) {
            return false;
        }
        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
        return MenuButtonCommand.dispatchIfConfigured(
                this,
                plugin,
                player,
                menus,
                "BOUNTY-BOARD-MENU." + buttonKey + ".COMMAND"
        );
    }

    private OfflinePlayer resolveOfflinePlayer(UUID targetUuid) {
        Player online = Bukkit.getPlayer(targetUuid);
        if (online != null) {
            return online;
        }
        return Bukkit.getOfflinePlayer(targetUuid);
    }

    public int getPage() {
        return page;
    }

    public boolean isSortByRecent() {
        return sortByRecent;
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public List<Bounty> getDisplayedBounties() {
        return displayedBounties;
    }

    public boolean hasNextPage() {
        return hasNextPage;
    }

    public boolean hasPreviousPage() {
        return hasPreviousPage;
    }

    public static boolean hasNextPage(int page, int totalItems, int maxItems) {
        if (maxItems <= 0) {
            return false;
        }
        int startIndex = page * maxItems;
        int endIndex = Math.min(startIndex + maxItems, totalItems);
        return endIndex < totalItems;
    }

    public static boolean hasPreviousPage(int page) {
        return page > 0;
    }
}
