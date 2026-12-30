package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogSupport;
import com.bx.ultimateDonutSmp2.dialogs.screens.QuickBuyItemDialog;
import com.bx.ultimateDonutSmp2.managers.AuctionHouseManager;
import com.bx.ultimateDonutSmp2.managers.QuickBuyBedrockManager;
import com.bx.ultimateDonutSmp2.managers.QuickBuySearchPrompt;
import com.bx.ultimateDonutSmp2.managers.ShopManager;
import com.bx.ultimateDonutSmp2.models.QuickBuyEntry;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.SignInputUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class QuickBuyMenu extends BaseMenu {

    public enum Filter {
        DEFAULT("Default"),
        CHEAPEST("Cheapest"),
        MOST_EXPENSIVE("Most Expensive"),
        NAME("Name");

        private final String displayName;

        Filter(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Filter next() {
            Filter[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    private static final int DEFAULT_SIZE = 54;
    private static final int FILTER_SLOT = 47;
    private static final int REFRESH_SLOT = 48;
    private static final int AUCTION_SLOT = 49;
    private static final int SEARCH_SLOT = 50;
    private static final int YOUR_ITEMS_SLOT = 51;
    private static final int EDIT_SLOT = 53;
    private static final int QUICK_BUY_SLOTS = 45;

    public static final List<MenuGridLayout.ControlSpec> CONTROL_SPECS = List.of(
            new MenuGridLayout.ControlSpec("FILTER", "BUTTONS.FILTER", 'F', FILTER_SLOT),
            new MenuGridLayout.ControlSpec("REFRESH", "BUTTONS.REFRESH", 'R', REFRESH_SLOT),
            new MenuGridLayout.ControlSpec("AUCTION", "BUTTONS.AUCTION", 'A', AUCTION_SLOT),
            new MenuGridLayout.ControlSpec("SEARCH", "BUTTONS.SEARCH", 'S', SEARCH_SLOT),
            new MenuGridLayout.ControlSpec("YOUR-ITEMS", "BUTTONS.YOUR-ITEMS", 'M', YOUR_ITEMS_SLOT),
            new MenuGridLayout.ControlSpec("EDIT", "BUTTONS.EDIT", 'E', EDIT_SLOT)
    );

    private Filter filter = Filter.DEFAULT;
    private boolean editMode = false;
    private String searchQuery = "";
    private final Set<Integer> markedForRemoval = new HashSet<>();
    private final Map<Integer, QuickBuyEntry> currentEntries = new HashMap<>();
    private MenuGridLayout activeLayout;

    public QuickBuyMenu(UltimateDonutSmp2 plugin) {
        super(plugin, getMenuTitle(plugin), getMenuSize(plugin));
    }

    public QuickBuyMenu(UltimateDonutSmp2 plugin, Filter filter, boolean editMode, String searchQuery) {
        super(plugin, getMenuTitle(plugin), getMenuSize(plugin));
        this.filter = filter == null ? Filter.DEFAULT : filter;
        this.editMode = editMode;
        this.searchQuery = searchQuery == null ? "" : searchQuery;
    }

    public static int getMenuSize(UltimateDonutSmp2 plugin) {
        if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getShop() == null) {
            return DEFAULT_SIZE;
        }
        int configured = plugin.getConfigManager().getShop().getInt("QUICK-BUY.SIZE", DEFAULT_SIZE);
        return MenuGridLayout.resolveSize(
                plugin.getConfigManager().getShop().getConfigurationSection("QUICK-BUY"),
                normalizeSize(configured)
        );
    }

    private static String getMenuTitle(UltimateDonutSmp2 plugin) {
        if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getShop() == null) {
            return "&8Quick Buy";
        }
        return plugin.getConfigManager().getShop().getString("QUICK-BUY.TITLE", "&8Quick Buy");
    }

    private static int normalizeSize(int configured) {
        int size = Math.max(9, Math.min(54, configured));
        return size - (size % 9);
    }

    private int quickBuySlots(MenuGridLayout layout) {
        if (layout != null && layout.isActive()) {
            return Math.min(QUICK_BUY_SLOTS, layout.contentSlots().size());
        }
        return Math.max(0, Math.min(QUICK_BUY_SLOTS, (inventory != null ? inventory.getSize() : getMenuSize(plugin)) - 9));
    }

    @Override
    public void build(Player player) {
        clear();
        currentEntries.clear();
        activeLayout = resolveLayout();
        activeLayout.applyFiller(this);
        Map<Integer, QuickBuyEntry> stored = plugin.getShopManager().getQuickBuyEntries(player.getUniqueId());

        List<QuickBuyEntry> displayList = new ArrayList<>();
        int itemSlots = quickBuySlots(activeLayout);
        for (int slot = 0; slot < itemSlots; slot++) {
            QuickBuyEntry entry = stored.get(slot);
            if (entry != null && !entry.isEmpty()) {
                if (searchQuery.isBlank() || itemName(entry.material()).toLowerCase(Locale.ROOT).contains(searchQuery.toLowerCase(Locale.ROOT))) {
                    displayList.add(entry);
                }
            }
        }

        if (filter == Filter.CHEAPEST) {
            displayList.sort(Comparator.comparingDouble(e -> {
                var q = plugin.getShopManager().resolveQuickBuyQuote(player, e);
                return q.outOfStock() ? Double.MAX_VALUE : ShopManager.pricePaidFor(q);
            }));
        } else if (filter == Filter.MOST_EXPENSIVE) {
            displayList.sort(Comparator.comparingDouble((QuickBuyEntry e) -> {
                var q = plugin.getShopManager().resolveQuickBuyQuote(player, e);
                return q.outOfStock() ? -1D : ShopManager.pricePaidFor(q);
            }).reversed());
        } else if (filter == Filter.NAME) {
            displayList.sort(Comparator.comparing(e -> itemName(e.material()), String.CASE_INSENSITIVE_ORDER));
        }

        if (filter == Filter.DEFAULT) {
            for (int index = 0; index < itemSlots; index++) {
                int invSlot = activeLayout.contentSlotAt(index);
                if (invSlot < 0) {
                    break;
                }
                QuickBuyEntry entry = stored.get(index);
                if (entry != null && !entry.isEmpty()
                        && (searchQuery.isBlank() || itemName(entry.material()).toLowerCase(Locale.ROOT).contains(searchQuery.toLowerCase(Locale.ROOT)))) {
                    renderSlot(player, invSlot, entry);
                } else {
                    renderEmptySlot(invSlot);
                }
            }
        } else {
            for (int index = 0; index < itemSlots; index++) {
                int invSlot = activeLayout.contentSlotAt(index);
                if (invSlot < 0) {
                    break;
                }
                if (index < displayList.size()) {
                    renderSlot(player, invSlot, displayList.get(index));
                } else {
                    renderEmptySlot(invSlot);
                }
            }
        }

        buildBottomRow(player);
    }

    private void renderSlot(Player player, int slot, QuickBuyEntry entry) {
        currentEntries.put(slot, entry);
        var quote = plugin.getShopManager().resolveQuickBuyQuote(player, entry);
        var shopCfg = plugin.getConfigManager().getShop();
        String priceFormat = shopCfg.getString("QUICK-BUY.ITEM.PRICE-FORMAT", "&a$ &f{price}");
        String outOfStockText = shopCfg.getString("QUICK-BUY.ITEM.OUT-OF-STOCK", "&cSold out");
        String removeText = shopCfg.getString("QUICK-BUY.ITEM.EDIT-REMOVE-LORE", "&o&7Take it off");
        String restoreText = shopCfg.getString("QUICK-BUY.ITEM.EDIT-RESTORE-LORE", "&o&7Put it back");

        String priceText;
        if (quote.outOfStock()) {
            priceText = ColorUtils.colorize(outOfStockText);
        } else {
            priceText = ColorUtils.colorize(priceFormat.replace("{price}", NumberUtils.formatNice(ShopManager.pricePaidFor(quote))));
        }

        List<String> lore = new ArrayList<>();
        lore.add(priceText);
        if (editMode) {
            if (markedForRemoval.contains(entry.slot())) {
                lore.add(ColorUtils.colorize(restoreText));
            } else {
                lore.add(ColorUtils.colorize(removeText));
            }
        }

        int displayAmount = Math.max(1, Math.min(entry.material().getMaxStackSize(), entry.buyAmount()));
        ItemStack item = entry.createItem(displayAmount);
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.colorize("&f" + itemName(entry.material())));
            List<String> combinedLore = new ArrayList<>();
            if (meta.hasLore() && meta.getLore() != null) {
                combinedLore.addAll(meta.getLore());
            }
            combinedLore.addAll(lore);
            meta.setLore(combinedLore);
            item.setItemMeta(meta);
        }
        set(slot, item);
    }

    private void renderEmptySlot(int slot) {
        Material emptyMat = ItemUtils.parseMaterial(plugin.getConfigManager().getShop().getString("QUICK-BUY.EMPTY-SLOT.MATERIAL", "GRAY_STAINED_GLASS_PANE"));
        String name = plugin.getConfigManager().getShop().getString("QUICK-BUY.EMPTY-SLOT.NAME", "&fEmpty");
        List<String> lore = plugin.getConfigManager().getShop().getStringList("QUICK-BUY.EMPTY-SLOT.LORE");
        if (lore == null || lore.isEmpty()) {
            lore = List.of("&o&7Pick what you", "&o&7buy most often");
        }
        set(slot, ItemUtils.createItem(emptyMat, name, lore));
    }

    private void buildBottomRow(Player player) {
        var shopCfg = plugin.getConfigManager().getShop();
        MenuGridLayout layout = activeLayout != null ? activeLayout : resolveLayout();

        // Filter button
        Material filterMat = ItemUtils.parseMaterial(shopCfg.getString("QUICK-BUY.BUTTONS.FILTER.MATERIAL", "HOPPER"));
        String filterName = shopCfg.getString("QUICK-BUY.BUTTONS.FILTER.NAME", "&fFilter");
        List<String> filterLore = new ArrayList<>(ItemUtils.readLore(shopCfg, "QUICK-BUY.BUTTONS.FILTER.LORE", List.of("&o&7Next option")));
        filterLore.add("");
        for (Filter f : Filter.values()) {
            filterLore.add((f == filter ? "&f• " : "&8• ")
                    + shopCfg.getString("QUICK-BUY.BUTTONS.FILTER.OPTIONS." + f.name(), f.getDisplayName()));
        }
        layout.place(this, "FILTER", ItemUtils.createItem(filterMat, filterName, filterLore));

        // Ender Chest (Quick Buy / Refresh)
        Material refreshMat = ItemUtils.parseMaterial(shopCfg.getString("QUICK-BUY.BUTTONS.REFRESH.MATERIAL", "ENDER_CHEST"));
        String refreshName = shopCfg.getString("QUICK-BUY.BUTTONS.REFRESH.NAME", "&fQuick Buy");
        List<String> refreshLore = ItemUtils.readLore(shopCfg, "QUICK-BUY.BUTTONS.REFRESH.LORE", List.of("&o&7Load the prices again"));
        layout.place(this, "REFRESH", ItemUtils.createItem(refreshMat, refreshName, refreshLore));

        // Anvil (Auction)
        Material auctionMat = ItemUtils.parseMaterial(shopCfg.getString("QUICK-BUY.BUTTONS.AUCTION.MATERIAL", "ANVIL"));
        String auctionName = shopCfg.getString("QUICK-BUY.BUTTONS.AUCTION.NAME", "&fAuction");
        List<String> auctionLore = ItemUtils.readLore(shopCfg, "QUICK-BUY.BUTTONS.AUCTION.LORE", List.of("&o&7Open it"));
        layout.place(this, "AUCTION", ItemUtils.createItem(auctionMat, auctionName, auctionLore));

        // Sign (Search)
        Material searchMat = ItemUtils.parseMaterial(shopCfg.getString("QUICK-BUY.BUTTONS.SEARCH.MATERIAL", "OAK_SIGN"));
        String searchName = shopCfg.getString("QUICK-BUY.BUTTONS.SEARCH.NAME", "&fSearch");
        List<String> searchLore = new ArrayList<>(ItemUtils.readLore(shopCfg, "QUICK-BUY.BUTTONS.SEARCH.LORE", List.of("&o&7Start a search")));
        searchLore.addAll(ActiveSearch.lore(plugin, player, searchQuery, ItemUtils.readLore(
                shopCfg, "QUICK-BUY.BUTTONS.SEARCH.ACTIVE-QUERY-LORE",
                List.of("&7Current: &e{query}", "&8Right-click to clear"))));
        layout.place(this, "SEARCH", ItemUtils.createItem(searchMat, searchName, searchLore));

        // Chest (My Listings)
        Material yourItemsMat = ItemUtils.parseMaterial(shopCfg.getString("QUICK-BUY.BUTTONS.YOUR-ITEMS.MATERIAL", "CHEST"));
        String yourItemsName = shopCfg.getString("QUICK-BUY.BUTTONS.YOUR-ITEMS.NAME", "&fMy Listings");
        List<String> yourItemsLore = ItemUtils.readLore(shopCfg, "QUICK-BUY.BUTTONS.YOUR-ITEMS.LORE", List.of("&o&7Open it"));
        layout.place(this, "YOUR-ITEMS", ItemUtils.createItem(yourItemsMat, yourItemsName, yourItemsLore));

        // Stick (Edit)
        Material editMat = ItemUtils.parseMaterial(shopCfg.getString("QUICK-BUY.BUTTONS.EDIT.MATERIAL", "STICK"));
        String editName = shopCfg.getString("QUICK-BUY.BUTTONS.EDIT.NAME", "&fEdit");
        List<String> editNormal = ItemUtils.readLore(shopCfg, "QUICK-BUY.BUTTONS.EDIT.LORE-NORMAL", List.of("&o&7Change what is in here"));
        List<String> editEditing = ItemUtils.readLore(shopCfg, "QUICK-BUY.BUTTONS.EDIT.LORE-EDITING", List.of("&o&7Keep the changes"));
        ItemStack stick = ItemUtils.createItem(
                editMat,
                editName,
                editMode ? editEditing : editNormal
        );
        ItemUtils.setGlint(stick, true);
        layout.place(this, "EDIT", stick);
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        MenuGridLayout layout = activeLayout != null ? activeLayout : resolveLayout();

        if (layout.matchesControl("FILTER", slot)) {
            if (dispatchButtonCommand("FILTER", player)) {
                return;
            }
            QuickBuySounds.play(player, plugin, QuickBuySounds.FILTER);
            filter = filter.next();
            build(player);
            return;
        }

        if (layout.matchesControl("REFRESH", slot)) {
            if (dispatchButtonCommand("REFRESH", player)) {
                return;
            }
            QuickBuySounds.play(player, plugin, QuickBuySounds.REFRESH);
            if (plugin.getAuctionHouseManager() != null) {
                plugin.getAuctionHouseManager().refreshCache().thenRun(() ->
                        plugin.getSpigotScheduler().runEntity(player, () -> build(player)));
            } else {
                build(player);
            }
            return;
        }

        if (layout.matchesControl("AUCTION", slot)) {
            if (dispatchButtonCommand("AUCTION", player)) {
                return;
            }
            click(player);
            new AuctionHouseBrowseMenu(plugin, 1, AuctionHouseManager.AuctionSort.NEWEST).open(player);
            return;
        }

        if (layout.matchesControl("SEARCH", slot)) {
            if (dispatchButtonCommand("SEARCH", player)) {
                return;
            }
            if (clickType.isRightClick() && !searchQuery.isBlank()) {
                QuickBuySounds.play(player, plugin, QuickBuySounds.SEARCH);
                searchQuery = "";
                build(player);
                return;
            }
            click(player);
            if (BedrockPlayers.isBedrock(player)) {
                QuickBuyBedrockManager bedrock = plugin.getQuickBuyBedrockManager();
                if (bedrock != null && bedrock.openListingSearch(player, filter, editMode, searchQuery)) {
                    return;
                }
                QuickBuySearchPrompt prompt = plugin.getQuickBuySearchPrompt();
                if (prompt != null) {
                    prompt.askListing(player, filter, editMode, searchQuery);
                }
                return;
            }
            if (DialogSupport.isAvailable() && plugin.getDialogManager() != null) {
                QuickBuyItemDialog dialog = plugin.getDialogManager().getScreen(QuickBuyItemDialog.class);
                if (dialog != null) {
                    player.closeInventory();
                    dialog.openAuctionSearch(player, searchQuery, "main");
                    return;
                }
            }
            SignInputUtil.open(plugin, player, List.of("", "↑↑↑↑↑", "Search", ""), 0, input -> {
                searchQuery = input == null || input.isBlank() ? "" : input.trim();
                QuickBuySounds.play(player, plugin, QuickBuySounds.SEARCH);
                new QuickBuyMenu(plugin, filter, editMode, searchQuery).open(player);
            });
            return;
        }

        if (layout.matchesControl("YOUR-ITEMS", slot)) {
            if (dispatchButtonCommand("YOUR-ITEMS", player)) {
                return;
            }
            click(player);
            new AuctionYourItemsMenu(plugin, AuctionYourItemsMenu.Origin.SHOP).open(player);
            return;
        }

        if (layout.matchesControl("EDIT", slot)) {
            if (dispatchButtonCommand("EDIT", player)) {
                return;
            }
            if (editMode) {
                QuickBuySounds.play(player, plugin, QuickBuySounds.SAVE);
                for (int removedSlot : markedForRemoval) {
                    plugin.getShopManager().removeQuickBuyEntry(player.getUniqueId(), removedSlot);
                }
                markedForRemoval.clear();
                editMode = false;
            } else {
                QuickBuySounds.play(player, plugin, QuickBuySounds.EDIT);
                editMode = true;
            }
            build(player);
            return;
        }

        int logicalSlot = layout.contentIndexForSlot(slot);
        if (logicalSlot >= 0 && logicalSlot < quickBuySlots(layout)) {
            QuickBuyEntry entry = currentEntries.get(slot);
            if (editMode) {
                if (entry != null && !entry.isEmpty()) {
                    if (markedForRemoval.contains(entry.slot())) {
                        QuickBuySounds.play(player, plugin, QuickBuySounds.PIN);
                        markedForRemoval.remove(entry.slot());
                    } else {
                        QuickBuySounds.play(player, plugin, QuickBuySounds.REMOVE);
                        markedForRemoval.add(entry.slot());
                    }
                    build(player);
                } else {
                    click(player);
                    openItemPicker(player, logicalSlot);
                }
                return;
            }

            // Normal mode
            if (entry == null || entry.isEmpty()) {
                click(player);
                openItemPicker(player, logicalSlot);
            } else {
                executeBuy(player, entry);
            }
        }
    }

    private MenuGridLayout resolveLayout() {
        return MenuGridLayout.parse(
                plugin.getConfigManager().getShop().getConfigurationSection("QUICK-BUY"),
                CONTROL_SPECS
        );
    }

    private boolean dispatchButtonCommand(String key, Player player) {
        String path = "QUICK-BUY.BUTTONS." + key + ".COMMAND";
        if (!MenuButtonCommand.hasCommand(plugin.getConfigManager().getShop(), path)) {
            return false;
        }
        click(player);
        return MenuButtonCommand.dispatchIfConfigured(
                this,
                plugin,
                player,
                plugin.getConfigManager().getShop(),
                path
        );
    }

    private void executeBuy(Player player, QuickBuyEntry entry) {
        plugin.getShopManager().executeQuickBuy(player, entry).thenAccept(result ->
                plugin.getSpigotScheduler().runEntity(player, () -> {
                    if (result.success()) {
                        QuickBuySounds.playPurchase(player, plugin);
                        String successMsg = plugin.getShopManager().resolveQuickBuyPurchaseMessage(
                                itemName(entry.material()),
                                result.amountBought(),
                                result.pricePaid()
                        );
                        if (successMsg != null && !successMsg.isBlank()) {
                            player.sendMessage(ColorUtils.toComponent(successMsg));
                        }
                        plugin.getShopManager().sendPurchaseActionBar(
                                player,
                                itemName(entry.material()),
                                result.amountBought(),
                                result.pricePaid()
                        );
                    } else {
                        QuickBuySounds.fail(player, plugin);
                        if (!result.message().isBlank()) {
                            player.sendMessage(ColorUtils.toComponent(result.message()));
                        }
                    }
                    build(player);
                }));
    }

    private void openItemPicker(Player player, int targetSlot) {
        if (BedrockPlayers.isBedrock(player)) {
            if (plugin.openQuickBuyBedrockCatalogue(player, targetSlot)) {
                return;
            }
            new QuickBuyItemSelectMenu(plugin, targetSlot, 0, "").open(player);
            return;
        }
        if (DialogSupport.isAvailable() && plugin.getDialogManager() != null) {
            QuickBuyItemDialog dialog = plugin.getDialogManager().getScreen(QuickBuyItemDialog.class);
            if (dialog != null) {
                dialog.openSelection(player, targetSlot, "");
                return;
            }
        }
        new QuickBuyItemSelectMenu(plugin, targetSlot, 0, "").open(player);
    }

    private void click(Player player) {
        QuickBuySounds.click(player, plugin);
    }

    private String itemName(Material material) {
        return plugin.getWorthManager().prettifyMaterial(material);
    }
}
