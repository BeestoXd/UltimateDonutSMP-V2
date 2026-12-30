package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogSupport;
import com.bx.ultimateDonutSmp2.dialogs.screens.QuickBuyItemDialog;
import com.bx.ultimateDonutSmp2.managers.AuctionHouseManager;
import com.bx.ultimateDonutSmp2.managers.BedrockChatPrompt;
import com.bx.ultimateDonutSmp2.models.AuctionListing;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.PermissionUtils;
import com.bx.ultimateDonutSmp2.utils.SignInputUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Auction -&gt; My Listings. Free rank matches the design screenshots:
 * page 1 is 18 List slots plus 27 Donut+ locks, page 2 is 45 Donut++ locks
 * (all five content rows). Listing limits do not change that visual.
 */
public class AuctionYourItemsMenu extends BaseMenu {

    public enum Origin {
        AUCTION,
        SHOP
    }

    public enum YourItemsFilter {
        DEFAULT("Default"),
        LOWEST_PRICE("Lowest Price"),
        HIGHEST_PRICE("Highest Price"),
        RECENTLY_LISTED("Recently Listed");

        private final String displayName;

        YourItemsFilter(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public YourItemsFilter next() {
            YourItemsFilter[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    static final int GRID_SLOTS = 45;
    static final int DEFAULT_UNLOCKED_SLOTS = 18;
    static final int DEFAULT_DONUT_PLUS_SLOTS = 45;
    static final int DEFAULT_PLUS_PAGE_SLOTS = 45;
    static final int PREV_SLOT = 45;
    static final int FILTER_SLOT = 47;
    static final int QUICK_BUY_SLOT = 48;
    static final int AUCTION_SLOT = 49;
    static final int SEARCH_SLOT = 50;
    static final int TRANSACTIONS_SLOT = 51;
    static final int NEXT_SLOT = 53;

    public static final List<MenuGridLayout.ControlSpec> CONTROL_SPECS = List.of(
            new MenuGridLayout.ControlSpec("PREV", "BUTTONS.PREV", 'P', PREV_SLOT),
            new MenuGridLayout.ControlSpec("FILTER", "BUTTONS.FILTER", 'F', FILTER_SLOT),
            new MenuGridLayout.ControlSpec("QUICK-BUY", "BUTTONS.QUICK-BUY", 'Q', QUICK_BUY_SLOT),
            new MenuGridLayout.ControlSpec("AUCTION", "BUTTONS.AUCTION", 'A', AUCTION_SLOT),
            new MenuGridLayout.ControlSpec("SEARCH", "BUTTONS.SEARCH", 'S', SEARCH_SLOT),
            new MenuGridLayout.ControlSpec("TRANSACTIONS", "BUTTONS.TRANSACTIONS", 'T', TRANSACTIONS_SLOT),
            new MenuGridLayout.ControlSpec("NEXT", "BUTTONS.NEXT", 'N', NEXT_SLOT)
    );

    private final Origin origin;
    private final int page;
    private YourItemsFilter filter = YourItemsFilter.DEFAULT;
    private String searchQuery = "";
    private final Map<Integer, AuctionListing> slotListings = new HashMap<>();
    private int unlockedSlots = DEFAULT_UNLOCKED_SLOTS;
    private int plusPageSlots = DEFAULT_PLUS_PAGE_SLOTS;
    private int plusUnlockedSlots = 0;
    private MenuGridLayout activeLayout;

    public AuctionYourItemsMenu(UltimateDonutSmp2 plugin) {
        this(plugin, Origin.AUCTION, YourItemsFilter.DEFAULT, "", 1);
    }

    public AuctionYourItemsMenu(UltimateDonutSmp2 plugin, Origin origin) {
        this(plugin, origin, YourItemsFilter.DEFAULT, "", 1);
    }

    public AuctionYourItemsMenu(UltimateDonutSmp2 plugin, YourItemsFilter filter, String searchQuery) {
        this(plugin, Origin.AUCTION, filter, searchQuery, 1);
    }

    public AuctionYourItemsMenu(UltimateDonutSmp2 plugin, Origin origin, YourItemsFilter filter, String searchQuery) {
        this(plugin, origin, filter, searchQuery, 1);
    }

    public AuctionYourItemsMenu(
            UltimateDonutSmp2 plugin,
            Origin origin,
            YourItemsFilter filter,
            String searchQuery,
            int page
    ) {
        super(plugin, getMenuTitle(plugin), getMenuSize(plugin));
        this.origin = origin == null ? Origin.AUCTION : origin;
        this.filter = filter == null ? YourItemsFilter.DEFAULT : filter;
        this.searchQuery = searchQuery == null ? "" : searchQuery;
        this.page = Math.max(1, Math.min(2, page));
    }

    public static int getMenuSize(UltimateDonutSmp2 plugin) {
        if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getShop() == null) {
            return 54;
        }
        int configured = plugin.getConfigManager().getShop().getInt("YOUR-ITEMS.SIZE", 54);
        if (plugin.getConfigManager().ownValue("shop.yml", "YOUR-ITEMS.SIZE") == null
                && plugin.getConfigManager().ownValue("auction-house.yml", "GUI.MY_LISTINGS.SIZE")
                instanceof Number size) {
            configured = size.intValue();
        }
        return MenuGridLayout.resolveSize(
                plugin.getConfigManager().getShop().getConfigurationSection("YOUR-ITEMS"),
                normalizeSize(configured)
        );
    }

    public static int getPlusPageSlots(UltimateDonutSmp2 plugin) {
        if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getShop() == null) {
            return DEFAULT_PLUS_PAGE_SLOTS;
        }
        int configured = plugin.getConfigManager().getShop().getInt("YOUR-ITEMS.PLUS-PAGE-SLOTS", DEFAULT_PLUS_PAGE_SLOTS);
        return Math.max(0, Math.min(GRID_SLOTS, configured));
    }

    public static int getSellButtonSlot(UltimateDonutSmp2 plugin) {
        if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getShop() == null) {
            return 0;
        }
        return plugin.getConfigManager().getShop().getInt("YOUR-ITEMS.SELL-NOW-BUTTON.SLOT", 0);
    }

    private static String getMenuTitle(UltimateDonutSmp2 plugin) {
        if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getShop() == null) {
            return "Auction -> My Listings";
        }
        // auction-house.yml has a title for the same menu. A change counts in either file (#430).
        if (plugin.getConfigManager().ownText("shop.yml", "YOUR-ITEMS.TITLE") == null) {
            String title = plugin.getConfigManager().ownText("auction-house.yml", "GUI.MY_LISTINGS.TITLE");
            if (title != null) {
                return title;
            }
        }
        return plugin.getConfigManager().getShop().getString("YOUR-ITEMS.TITLE", "Auction -> My Listings");
    }

    private static int normalizeSize(int configured) {
        int size = Math.max(9, Math.min(54, configured));
        return size - (size % 9);
    }

    @Override
    public void build(Player player) {
        clear();
        slotListings.clear();
        activeLayout = resolveLayout();
        activeLayout.applyFiller(this);
        var shopCfg = plugin.getConfigManager().getShop();

        unlockedSlots = page1UnlockedSlots(player);
        plusPageSlots = getPlusPageSlots(plugin);
        plusUnlockedSlots = page2UnlockedSlots(player);
        int sellButtonSlot = getSellButtonSlot(plugin);

        List<AuctionListing> listings = sortedListings(player);

        if (page > 1) {
            buildPlusPage(listings);
            buildBottomRow(player);
            return;
        }

        String priceFmt = shopCfg.getString("YOUR-ITEMS.ACTIVE-ITEM.PRICE-FORMAT", "&7Price: &a${price}");
        String expiresFmt = shopCfg.getString("YOUR-ITEMS.ACTIVE-ITEM.EXPIRES-FORMAT", "&7Expires in: &e{time}");
        String cancelLore = shopCfg.getString("YOUR-ITEMS.ACTIVE-ITEM.CANCEL-LORE", "&cTake it off the market");

        int contentSlots = activeLayout.isActive()
                ? activeLayout.contentSlots().size()
                : Math.min(GRID_SLOTS, Math.max(0, (inventory != null ? inventory.getSize() : getMenuSize(plugin)) - 9));
        for (int index = 0; index < contentSlots; index++) {
            int invSlot = activeLayout.contentSlotAt(index);
            if (invSlot < 0) {
                break;
            }
            if (index < listings.size()) {
                set(invSlot, listingDisplay(listings.get(index), priceFmt, expiresFmt, cancelLore));
                slotListings.put(invSlot, listings.get(index));
            } else if (index < unlockedSlots) {
                set(invSlot, listPane(index == sellButtonSlot));
            } else {
                set(invSlot, lockedPane(false));
            }
        }

        buildBottomRow(player);
    }

    private void buildPlusPage(List<AuctionListing> listings) {
        var shopCfg = plugin.getConfigManager().getShop();
        String priceFmt = shopCfg.getString("YOUR-ITEMS.ACTIVE-ITEM.PRICE-FORMAT", "&7Price: &a${price}");
        String expiresFmt = shopCfg.getString("YOUR-ITEMS.ACTIVE-ITEM.EXPIRES-FORMAT", "&7Expires in: &e{time}");
        String cancelLore = shopCfg.getString("YOUR-ITEMS.ACTIVE-ITEM.CANCEL-LORE", "&cTake it off the market");
        int page1Slots = activeLayout.isActive() ? activeLayout.contentSlots().size() : GRID_SLOTS;
        int contentSlots = activeLayout.isActive()
                ? Math.min(plusPageSlots, activeLayout.contentSlots().size())
                : Math.min(plusPageSlots, Math.max(0, (inventory != null ? inventory.getSize() : getMenuSize(plugin)) - 9));
        int start = page1Slots;
        for (int index = 0; index < contentSlots; index++) {
            int invSlot = activeLayout.contentSlotAt(index);
            if (invSlot < 0) {
                break;
            }
            int listingIndex = start + index;
            if (listingIndex < listings.size()) {
                set(invSlot, listingDisplay(listings.get(listingIndex), priceFmt, expiresFmt, cancelLore));
                slotListings.put(invSlot, listings.get(listingIndex));
            } else if (index < plusUnlockedSlots) {
                set(invSlot, listPane());
            } else {
                set(invSlot, lockedPane(true));
            }
        }
    }

    private ItemStack listingDisplay(AuctionListing listing, String priceFmt, String expiresFmt, String cancelLore) {
        ItemStack display = listing.item().clone();
        String name = plugin.getAuctionHouseManager().describeItem(listing.item());
        long remainingSec = Math.max(0, (listing.expiresAt() - System.currentTimeMillis()) / 1000);
        List<String> lore = List.of(
                priceFmt.replace("{price}", NumberUtils.format(
                        plugin.getAuctionHouseManager().priceForSeller(listing))),
                expiresFmt.replace("{time}", NumberUtils.formatTimeLong(remainingSec)),
                "",
                cancelLore
        );
        return ItemUtils.withDisplay(display, "&f" + name, lore);
    }

    private void buildBottomRow(Player player) {
        var shopCfg = plugin.getConfigManager().getShop();
        MenuGridLayout layout = activeLayout != null ? activeLayout : resolveLayout();

        if (page > 1 || hasButtonCommand("PREV")) {
            layout.place(this, "PREV", chrome(
                    ItemUtils.parseMaterial(shopCfg.getString("YOUR-ITEMS.BUTTONS.PREV.MATERIAL", "ARROW")),
                    shopCfg.getString("YOUR-ITEMS.BUTTONS.PREV.NAME", "&fPrevious page"),
                    ItemUtils.readLore(shopCfg, "YOUR-ITEMS.BUTTONS.PREV.LORE",
                            List.of("&o&7One page back"))
            ));
        }

        List<String> filterLore = new ArrayList<>(ItemUtils.readLore(
                shopCfg, "YOUR-ITEMS.BUTTONS.FILTER.LORE", List.of("&o&7Next option")));
        filterLore.add("");
        for (YourItemsFilter f : YourItemsFilter.values()) {
            filterLore.add((f == filter ? "&f▪ " : "&8▪ ")
                    + shopCfg.getString("YOUR-ITEMS.BUTTONS.FILTER.OPTIONS." + f.name(), f.getDisplayName()));
        }
        layout.place(this, "FILTER", chrome(
                ItemUtils.parseMaterial(shopCfg.getString("YOUR-ITEMS.BUTTONS.FILTER.MATERIAL", "HOPPER")),
                shopCfg.getString("YOUR-ITEMS.BUTTONS.FILTER.NAME", "&fFilter"),
                filterLore
        ));

        layout.place(this, "QUICK-BUY", chrome(
                ItemUtils.parseMaterial(shopCfg.getString("YOUR-ITEMS.BUTTONS.QUICK-BUY.MATERIAL", "ENDER_CHEST")),
                shopCfg.getString("YOUR-ITEMS.BUTTONS.QUICK-BUY.NAME", "&fQuick Buy"),
                ItemUtils.readLore(shopCfg, "YOUR-ITEMS.BUTTONS.QUICK-BUY.LORE", List.of("&o&7Open it"))
        ));

        layout.place(this, "AUCTION", chrome(
                ItemUtils.parseMaterial(shopCfg.getString("YOUR-ITEMS.BUTTONS.AUCTION.MATERIAL", "ANVIL")),
                shopCfg.getString("YOUR-ITEMS.BUTTONS.AUCTION.NAME", "&fAuction"),
                ItemUtils.readLore(shopCfg, "YOUR-ITEMS.BUTTONS.AUCTION.LORE", List.of("&o&7Open it"))
        ));

        List<String> searchLore = new ArrayList<>(ItemUtils.readLore(
                shopCfg, "YOUR-ITEMS.BUTTONS.SEARCH.LORE", List.of("&o&7Start a search")));
        searchLore.addAll(ActiveSearch.lore(plugin, player, searchQuery, ItemUtils.readLore(
                shopCfg, "YOUR-ITEMS.BUTTONS.SEARCH.ACTIVE-QUERY-LORE",
                List.of("&7Current: &e{query}", "&8Right-click to clear"))));
        layout.place(this, "SEARCH", chrome(
                ItemUtils.parseMaterial(shopCfg.getString("YOUR-ITEMS.BUTTONS.SEARCH.MATERIAL", "OAK_SIGN")),
                shopCfg.getString("YOUR-ITEMS.BUTTONS.SEARCH.NAME", "&fSearch"),
                searchLore
        ));

        layout.place(this, "TRANSACTIONS", chrome(
                ItemUtils.parseMaterial(shopCfg.getString("YOUR-ITEMS.BUTTONS.TRANSACTIONS.MATERIAL", "WRITABLE_BOOK")),
                shopCfg.getString("YOUR-ITEMS.BUTTONS.TRANSACTIONS.NAME", "&fTransactions"),
                ItemUtils.readLore(shopCfg, "YOUR-ITEMS.BUTTONS.TRANSACTIONS.LORE",
                        List.of("&o&7What you bought and sold"))
        ));

        if (page == 1 || hasButtonCommand("NEXT")) {
            layout.place(this, "NEXT", chrome(
                    ItemUtils.parseMaterial(shopCfg.getString("YOUR-ITEMS.BUTTONS.NEXT.MATERIAL", "ARROW")),
                    shopCfg.getString("YOUR-ITEMS.BUTTONS.NEXT.NAME", "&fNext page"),
                    ItemUtils.readLore(shopCfg, "YOUR-ITEMS.BUTTONS.NEXT.LORE",
                            List.of("&o&7One page forward"))
            ));
        }
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        MenuGridLayout layout = activeLayout != null ? activeLayout : resolveLayout();

        if (layout.matchesControl("FILTER", slot)) {
            if (dispatchButtonCommand("FILTER", player)) {
                return;
            }
            AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.FILTER);
            filter = filter.next();
            reopen(player, 1);
            return;
        }

        if (layout.matchesControl("QUICK-BUY", slot)) {
            if (dispatchButtonCommand("QUICK-BUY", player)) {
                return;
            }
            QuickBuySounds.play(player, plugin, QuickBuySounds.OPEN);
            new QuickBuyMenu(plugin).open(player);
            return;
        }

        if (layout.matchesControl("AUCTION", slot)) {
            if (dispatchButtonCommand("AUCTION", player)) {
                return;
            }
            AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.OPEN);
            new AuctionHouseBrowseMenu(plugin, 1, AuctionHouseManager.AuctionSort.PRICE_LOWEST).open(player);
            return;
        }

        if (layout.matchesControl("SEARCH", slot)) {
            if (dispatchButtonCommand("SEARCH", player)) {
                return;
            }
            if (clickType.isRightClick() && !searchQuery.isBlank()) {
                AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.SEARCH);
                searchQuery = "";
                reopen(player, 1);
                return;
            }
            click(player);
            Consumer<String> apply = input -> {
                searchQuery = input == null || input.isBlank() ? "" : input.trim();
                AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.SEARCH);
                reopen(player, 1);
            };
            if (BedrockChatPrompt.askIfBedrock(
                    plugin,
                    player,
                    BedrockChatPrompt.Kind.ITEM_SEARCH,
                    plugin.getConfigManager().getMessageOrDefault(
                            "AUCTION_HOUSE.BEDROCK_SEARCH_PROMPT",
                            "&7Type an item name in chat. Type &ccancel &7to go back."
                    ),
                    searchQuery,
                    input -> {
                        if (input == null) {
                            reopen(player, 1);
                            return;
                        }
                        apply.accept(input);
                    }
            )) {
                return;
            }
            if (DialogSupport.isAvailable() && plugin.getDialogManager() != null) {
                QuickBuyItemDialog dialog = plugin.getDialogManager().getScreen(QuickBuyItemDialog.class);
                if (dialog != null) {
                    player.closeInventory();
                    dialog.openAuctionSearch(player, searchQuery, searchSource());
                    return;
                }
            }
            SignInputUtil.open(plugin, player, List.of("", "↑↑↑↑↑", "Search", ""), 0, apply);
            return;
        }

        if (layout.matchesControl("TRANSACTIONS", slot)) {
            if (dispatchButtonCommand("TRANSACTIONS", player)) {
                return;
            }
            click(player);
            new QuickBuyTransactionsMenu(plugin, 0, origin).open(player);
            return;
        }

        if (layout.matchesControl("NEXT", slot)) {
            if (dispatchButtonCommand("NEXT", player)) {
                return;
            }
            if (page == 1) {
                AuctionHouseSounds.pageTurn(player, plugin);
                reopen(player, 2);
            }
            return;
        }

        if (layout.matchesControl("PREV", slot)) {
            if (dispatchButtonCommand("PREV", player)) {
                return;
            }
            if (page > 1) {
                AuctionHouseSounds.pageTurn(player, plugin);
                reopen(player, 1);
            }
            return;
        }

        int contentSlots = layout.isActive()
                ? (page > 1 ? Math.min(plusPageSlots, layout.contentSlots().size()) : layout.contentSlots().size())
                : Math.min(page > 1 ? plusPageSlots : GRID_SLOTS, Math.max(0, (inventory != null ? inventory.getSize() : getMenuSize(plugin)) - 9));
        int contentIndex = layout.contentIndexForSlot(slot);
        if (contentIndex >= 0 && contentIndex < contentSlots) {
            AuctionListing listing = slotListings.get(slot);
            if (listing != null) {
                click(player);
                plugin.getAuctionHouseManager().cancelListing(player, listing.id()).thenAccept(result ->
                        plugin.getSpigotScheduler().runEntity(player, () -> {
                            if (result.success()) {
                                AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.CANCEL);
                                player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                                        "AUCTION_HOUSE.LISTING_CANCELLED",
                                        "&eListing #{listing_id} &f({item}) &ehas been returned to your inventory.",
                                        "{listing_id}", String.valueOf(result.listing().id()),
                                        "{item}", plugin.getAuctionHouseManager().describeItem(result.listing().item())
                                )));
                            } else {
                                AuctionHouseSounds.fail(player, plugin);
                                if (result.reason() == AuctionHouseManager.CancelFailureReason.INVENTORY_FULL) {
                                    player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                                            "AUCTION_HOUSE.CLAIM_INVENTORY_FULL",
                                            "&cYou need a free inventory slot to claim that item."
                                    )));
                                } else {
                                    player.sendMessage(ColorUtils.toComponent("&cFailed to cancel listing."));
                                }
                            }
                            reopen(player, page);
                        }));
                return;
            }

            int sellButtonSlot = getSellButtonSlot(plugin);
            if ((page == 1 && (contentIndex == sellButtonSlot || contentIndex < unlockedSlots)) || (page > 1 && contentIndex < plusUnlockedSlots)) {
                click(player);
                new QuickBuyInsertItemMenu(plugin).open(player);
                return;
            }

            click(player);
        }
    }

    private MenuGridLayout resolveLayout() {
        return MenuGridLayout.parse(
                plugin.getConfigManager().getShop().getConfigurationSection("YOUR-ITEMS"),
                CONTROL_SPECS
        );
    }

    private boolean hasButtonCommand(String key) {
        return MenuButtonCommand.hasCommand(
                plugin.getConfigManager().getShop(),
                "YOUR-ITEMS.BUTTONS." + key + ".COMMAND"
        );
    }

    private boolean dispatchButtonCommand(String key, Player player) {
        if (!hasButtonCommand(key)) {
            return false;
        }
        click(player);
        return MenuButtonCommand.dispatchIfConfigured(
                this,
                plugin,
                player,
                plugin.getConfigManager().getShop(),
                "YOUR-ITEMS.BUTTONS." + key + ".COMMAND"
        );
    }

    private List<AuctionListing> sortedListings(Player player) {
        List<AuctionListing> listings = new ArrayList<>(plugin.getAuctionHouseManager().getPlayerListings(player.getUniqueId()));
        listings.removeIf(l -> !l.active() || l.expiresAt() <= System.currentTimeMillis());

        if (!searchQuery.isBlank()) {
            String q = searchQuery.toLowerCase(Locale.ROOT);
            listings.removeIf(l -> !plugin.getAuctionHouseManager().describeItem(l.item()).toLowerCase(Locale.ROOT).contains(q));
        }

        if (filter == YourItemsFilter.LOWEST_PRICE) {
            listings.sort(Comparator.comparingDouble(AuctionListing::price));
        } else if (filter == YourItemsFilter.HIGHEST_PRICE) {
            listings.sort(Comparator.comparingDouble(AuctionListing::price).reversed());
        } else if (filter == YourItemsFilter.RECENTLY_LISTED) {
            listings.sort(Comparator.comparingLong(AuctionListing::createdAt).reversed());
        }
        return listings;
    }

    private int page1UnlockedSlots(Player player) {
        var shopCfg = plugin.getConfigManager().getShop();
        int freeSlots = Math.max(1, Math.min(GRID_SLOTS,
                shopCfg.getInt("YOUR-ITEMS.UNLOCKED-SLOTS", DEFAULT_UNLOCKED_SLOTS)));
        int donutPlusSlots = Math.max(freeSlots, Math.min(GRID_SLOTS,
                shopCfg.getInt("YOUR-ITEMS.DONUT-PLUS-SLOTS", DEFAULT_DONUT_PLUS_SLOTS)));
        if (hasDonutPlus(player) || hasDonutPlusPlus(player)) {
            return donutPlusSlots;
        }
        if (player != null && plugin.getAuctionHouseManager() != null) {
            int limit = plugin.getAuctionHouseManager().getMaxActiveListings(player);
            freeSlots = Math.max(freeSlots, Math.min(GRID_SLOTS, limit));
        }
        return freeSlots;
    }

    private int page2UnlockedSlots(Player player) {
        return hasDonutPlusPlus(player) ? plusPageSlots : 0;
    }

    private boolean hasDonutPlus(Player player) {
        return PermissionUtils.hasExact(player, "ultimatedonutsmp2.donutplus")
                || PermissionUtils.hasExact(player, "donutplus");
    }

    private boolean hasDonutPlusPlus(Player player) {
        return PermissionUtils.hasExact(player, "ultimatedonutsmp2.donutplusplus")
                || PermissionUtils.hasExact(player, "donutplusplus")
                || PermissionUtils.hasExact(player, "ultimatedonutsmp2.donutplusplusplus")
                || PermissionUtils.hasExact(player, "donutplusplusplus");
    }

    private ItemStack listPane() {
        return listPane(false);
    }

    private ItemStack listPane(boolean isSellButton) {
        var shopCfg = plugin.getConfigManager().getShop();
        String primary = isSellButton ? "YOUR-ITEMS.SELL-NOW-BUTTON" : "YOUR-ITEMS.EMPTY-SLOT";
        String fallback = isSellButton ? "YOUR-ITEMS.EMPTY-SLOT" : "YOUR-ITEMS.SELL-NOW-BUTTON";
        String rawEmptyMat = shopCfg.getString(primary + ".MATERIAL",
                shopCfg.getString(fallback + ".MATERIAL", "GRAY_STAINED_GLASS_PANE"));
        if ("HOPPER".equalsIgnoreCase(rawEmptyMat)) {
            rawEmptyMat = "GRAY_STAINED_GLASS_PANE";
        }
        return chrome(
                ItemUtils.parseMaterial(rawEmptyMat),
                shopCfg.getString(primary + ".NAME",
                        shopCfg.getString(fallback + ".NAME", "&fList")),
                ItemUtils.readLore(shopCfg, primary + ".LORE",
                        ItemUtils.readLore(shopCfg, fallback + ".LORE",
                                List.of("&o&7Put an item up for sale")))
        );
    }

    private ItemStack lockedPane(boolean plusPlus) {
        var shopCfg = plugin.getConfigManager().getShop();
        String path = plusPlus ? "YOUR-ITEMS.LOCKED-PLUS-SLOT" : "YOUR-ITEMS.LOCKED-SLOT";
        String loreFallback = plusPlus
                ? "&fEven more slots come with Donut&b++"
                : "&fMore slots come with Donut&b+";
        return chrome(
                ItemUtils.parseMaterial(shopCfg.getString(path + ".MATERIAL",
                        shopCfg.getString("YOUR-ITEMS.LOCKED-SLOT.MATERIAL", "RED_STAINED_GLASS_PANE"))),
                shopCfg.getString(path + ".NAME", "&cLocked"),
                ItemUtils.readLore(shopCfg, path + ".LORE", List.of(loreFallback))
        );
    }

    private ItemStack chrome(Material material, String name, List<String> lore) {
        return ItemUtils.hideMenuNoise(ItemUtils.createItem(material, name, lore), true);
    }

    private void reopen(Player player, int nextPage) {
        new AuctionYourItemsMenu(plugin, origin, filter, searchQuery, nextPage).open(player);
    }

    private String searchSource() {
        return origin == Origin.SHOP ? "your_items_shop" : "your_items";
    }

    private void click(Player player) {
        AuctionHouseSounds.click(player, plugin);
    }
}
