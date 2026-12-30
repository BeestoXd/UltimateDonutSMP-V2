package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogSupport;
import com.bx.ultimateDonutSmp2.dialogs.screens.QuickBuyItemDialog;
import com.bx.ultimateDonutSmp2.managers.AuctionHouseManager;
import com.bx.ultimateDonutSmp2.managers.BedrockChatPrompt;
import com.bx.ultimateDonutSmp2.models.AuctionBrowseRequest;
import com.bx.ultimateDonutSmp2.models.AuctionCategory;
import com.bx.ultimateDonutSmp2.models.AuctionListing;
import com.bx.ultimateDonutSmp2.models.AuctionPage;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.PermissionUtils;
import com.bx.ultimateDonutSmp2.utils.ShulkerBoxSupport;
import com.bx.ultimateDonutSmp2.utils.SignInputUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public final class AuctionHouseBrowseMenu extends BaseMenu {

    public static final List<MenuGridLayout.ControlSpec> CONTROL_SPECS = List.of(
            new MenuGridLayout.ControlSpec("PREVIOUS", "CONTROLS.PREVIOUS", 'P', 45),
            new MenuGridLayout.ControlSpec("FILTER", "CONTROLS.FILTER", 'F', 47),
            new MenuGridLayout.ControlSpec("QUICK_BUY", "CONTROLS.QUICK_BUY", 'Q', 48),
            new MenuGridLayout.ControlSpec("REFRESH", "CONTROLS.REFRESH", 'R', 49),
            new MenuGridLayout.ControlSpec("SEARCH", "CONTROLS.SEARCH", 'S', 50),
            new MenuGridLayout.ControlSpec("PLAYER_ITEMS", "CONTROLS.PLAYER_ITEMS", 'M', 51),
            new MenuGridLayout.ControlSpec("NEXT", "CONTROLS.NEXT", 'N', 53)
    );

    private final AuctionBrowseRequest request;
    private final Map<Integer, AuctionListing> slotMappings = new HashMap<>();
    private AuctionPage renderedPage = new AuctionPage(List.of(), 1, 1, 0);
    private MenuGridLayout activeLayout;

    public AuctionHouseBrowseMenu(
            UltimateDonutSmp2 plugin,
            int page,
            AuctionHouseManager.AuctionSort sort
    ) {
        this(plugin, page, sort, "ALL");
    }

    public AuctionHouseBrowseMenu(
            UltimateDonutSmp2 plugin,
            int page,
            AuctionHouseManager.AuctionSort sort,
            String category
    ) {
        super(plugin, plugin.getAuctionHouseManager().getBrowseTitle(page), plugin.getAuctionHouseManager().getBrowseSize());
        this.request = new AuctionBrowseRequest(page, sort, AuctionCategory.from(category), "");
    }

    public AuctionHouseBrowseMenu(
            UltimateDonutSmp2 plugin,
            int page,
            AuctionHouseManager.AuctionSort sort,
            String category,
            String search
    ) {
        super(plugin, plugin.getAuctionHouseManager().getBrowseTitle(page), plugin.getAuctionHouseManager().getBrowseSize());
        this.request = new AuctionBrowseRequest(page, sort, AuctionCategory.from(category), search == null ? "" : search);
    }

    public AuctionHouseBrowseMenu(UltimateDonutSmp2 plugin, AuctionBrowseRequest request) {
        super(plugin, plugin.getAuctionHouseManager().getBrowseTitle(request.page()), plugin.getAuctionHouseManager().getBrowseSize());
        this.request = request;
    }

    @Override
    public void build(Player player) {
        clear();
        slotMappings.clear();
        activeLayout = resolveLayout();
        activeLayout.applyFiller(this);

        AuctionHouseManager manager = plugin.getAuctionHouseManager();
        AuctionBrowseRequest effective = new AuctionBrowseRequest(
                request.page(),
                request.sort(),
                request.category(),
                manager.getSearchQuery(player.getUniqueId())
        );
        manager.updateSession(player.getUniqueId(), effective);
        renderedPage = manager.browse(effective);

        int listingIndex = 0;
        for (AuctionListing listing : renderedPage.listings()) {
            int slot = activeLayout.contentSlotAt(listingIndex);
            if (slot < 0) {
                break;
            }
            ItemStack display = AuctionHouseMenuSupport.createListingDisplay(
                    plugin,
                    manager,
                    listing,
                    listing.sellerUuid().equals(player.getUniqueId())
            );
            if (ShulkerBoxSupport.isShulkerBox(display) && !AuctionHouseMenuSupport.showsShortEntries(plugin)) {
                AuctionHouseMenuSupport.addLore(
                        display,
                        AuctionHouseMenuSupport.configText(
                                plugin,
                                "GUI.BROWSE.SHULKER.ITEM_COUNT_LORE",
                                "&bItems inside: &3{count}",
                                "{count}", String.valueOf(ShulkerBoxSupport.getItemCount(display))
                        ),
                        // Bedrock has no right-click in menus, so those players look inside from the confirm menu.
                        BedrockPlayers.isBedrock(player)
                                ? AuctionHouseMenuSupport.configText(
                                        plugin,
                                        "GUI.BROWSE.SHULKER.PREVIEW_LORE_BEDROCK",
                                        "&8You can look inside before you buy"
                                )
                                : AuctionHouseMenuSupport.configText(
                                        plugin,
                                        "GUI.BROWSE.SHULKER.PREVIEW_LORE",
                                        "&8Right-click to preview"
                                )
                );
            }
            set(slot, display);
            slotMappings.put(slot, listing);
            listingIndex++;
        }

        // Slot 45: Previous page Arrow (only if hasPrevious() or overridden with COMMAND)
        if (renderedPage.hasPrevious() || hasControlCommand("PREVIOUS")) {
            activeLayout.place(this, "PREVIOUS", control("PREVIOUS", Material.ARROW, "&fPrevious page",
                    List.of("&7Go to page &f{page}"), "{page}", String.valueOf(renderedPage.page() - 1)));
        }

        // Slot 47: Filter (Hopper). Rows follow SORTING.ALLOWED. The design
        // screenshot is the three-sort case: Lowest / Highest / Recently Listed.
        List<String> filterLore = AuctionHouseMenuSupport.browseFilterLore(
                effective.sort(),
                plugin.getAuctionHouseManager().getAllowedSorts(),
                AuctionHouseMenuSupport.configList(
                        plugin,
                        "GUI.BROWSE.CONTROLS.FILTER.LORE",
                        List.of("&o&7Next option")
                )
        );
        activeLayout.place(this, "FILTER", AuctionHouseMenuSupport.controlUsingLore(
                plugin,
                "GUI.BROWSE.CONTROLS.FILTER",
                Material.HOPPER,
                "&fFilter",
                filterLore
        ));

        // Slot 48: Quick Buy (Ender Chest) matching Design/Auction/Main Gui or Menu/2.png
        activeLayout.place(this, "QUICK_BUY", control("QUICK_BUY", Material.ENDER_CHEST, "&fQuick Buy", List.of("&o&7Open it")));

        // Slot 49: Auction (Anvil) matching Design/Auction/Main Gui or Menu/3.png
        activeLayout.place(this, "REFRESH", control("REFRESH", Material.ANVIL, "&fAuction", List.of("&o&7Buy and sell items")));

        // Slot 50: Search (Oak Sign) matching Design/Auction/Main Gui or Menu/4.png
        List<String> searchLore = new ArrayList<>(AuctionHouseMenuSupport.configList(
                plugin,
                "GUI.BROWSE.CONTROLS.SEARCH.LORE",
                List.of("&o&7Start a search")
        ));
        searchLore.addAll(ActiveSearch.lore(plugin, player, effective.search()));
        activeLayout.place(this, "SEARCH", AuctionHouseMenuSupport.controlUsingLore(
                plugin,
                "GUI.BROWSE.CONTROLS.SEARCH",
                Material.OAK_SIGN,
                "&fSearch",
                searchLore
        ));

        // Slot 51: My Listings (Chest) matching Design/Auction/Main Gui or Menu/5.png
        activeLayout.place(this, "PLAYER_ITEMS", control("PLAYER_ITEMS", Material.CHEST, "&fMy Listings", List.of("&o&7Open it")));

        // Slot 53: Next page Arrow (only if hasNext() or overridden with COMMAND)
        if (renderedPage.hasNext() || hasControlCommand("NEXT")) {
            activeLayout.place(this, "NEXT", control("NEXT", Material.ARROW, "&fNext page",
                    List.of("&7Go to page &f{page}"), "{page}", String.valueOf(renderedPage.page() + 1)));
        }
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        AuctionHouseManager manager = plugin.getAuctionHouseManager();
        AuctionBrowseRequest current = manager.session(player.getUniqueId()).request();
        AuctionListing listing = slotMappings.get(slot);
        if (listing != null) {
            if (manager.isOnClickCooldown(player.getUniqueId())) {
                return;
            }
            manager.updateClickCooldown(player.getUniqueId());

            if (clickType.isRightClick() && ShulkerBoxSupport.isShulkerBox(listing.item())) {
                AuctionHouseSounds.click(player, plugin);
                navigate(player, () -> new ShulkerPreviewGui(
                        plugin,
                        listing.item(),
                        viewer -> new AuctionHouseBrowseMenu(plugin, current).open(viewer)
                ).open(player));
                return;
            }
            manager.getPreferenceAsync(player.getUniqueId()).thenAccept(preference ->
                    plugin.getSpigotScheduler().runEntity(player, () -> {
                        boolean fastBuy = preference.fastBuyEnabled()
                                && (PermissionUtils.has(player, "ultimatedonutsmp2.auctionhouse.fastbuy")
                                || PermissionUtils.has(player, "donutauction.fastbuy"));
                        if (fastBuy) {
                            purchase(player, listing, current);
                        } else {
                            AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.CONFIRM);
                            navigate(player, () -> new ConfirmPurchaseGui(plugin, listing, current).open(player));
                        }
                    })
            );
            return;
        }

        MenuGridLayout layout = activeLayout != null ? activeLayout : resolveLayout();
        if (layout.matchesControl("PREVIOUS", slot)) {
            if (dispatchControlCommand("PREVIOUS", player)) {
                return;
            }
            if (renderedPage.hasPrevious()) {
                AuctionHouseSounds.pageTurn(player, plugin);
                open(player, current.withPage(renderedPage.page() - 1), false);
            }
        } else if (layout.matchesControl("FILTER", slot)) {
            if (dispatchControlCommand("FILTER", player)) {
                return;
            }
            AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.FILTER);
            open(player, current.withSort(nextSort(current.sort())), false);
        } else if (layout.matchesControl("QUICK_BUY", slot)) {
            if (dispatchControlCommand("QUICK_BUY", player)) {
                return;
            }
            QuickBuySounds.play(player, plugin, QuickBuySounds.OPEN);
            navigate(player, () -> new QuickBuyMenu(plugin).open(player));
        } else if (layout.matchesControl("REFRESH", slot)) {
            if (dispatchControlCommand("REFRESH", player)) {
                return;
            }
            AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.REFRESH);
            manager.refreshCache().thenRun(() -> plugin.getSpigotScheduler().runEntity(
                    player,
                    () -> open(player, current, false)
            ));
        } else if (layout.matchesControl("SEARCH", slot)) {
            if (dispatchControlCommand("SEARCH", player)) {
                return;
            }
            if (clickType.isRightClick()) {
                clearSearch(player, current);
                return;
            }
            AuctionHouseSounds.click(player, plugin);
            Consumer<String> apply = text -> {
                String search = text == null || text.isBlank() || text.equalsIgnoreCase("cancel")
                        ? current.search()
                        : text.trim();
                if (search.length() > 64) {
                    search = search.substring(0, 64);
                }
                manager.setSearchQuery(player.getUniqueId(), search);
                AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.SEARCH);
                open(player, current.withSearch(search), false);
            };
            if (BedrockChatPrompt.askIfBedrock(
                    plugin,
                    player,
                    BedrockChatPrompt.Kind.ITEM_SEARCH,
                    plugin.getConfigManager().getMessageOrDefault(
                            "AUCTION_HOUSE.BEDROCK_SEARCH_PROMPT",
                            "&7Type an item name in chat. Type &ccancel &7to go back."
                    ),
                    current.search(),
                    text -> {
                        if (text != null && text.isEmpty()) {
                            clearSearch(player, current);
                        } else {
                            apply.accept(text);
                        }
                    }
            )) {
                return;
            }
            if (DialogSupport.isAvailable() && plugin.getDialogManager() != null) {
                QuickBuyItemDialog dialog = plugin.getDialogManager().getScreen(QuickBuyItemDialog.class);
                if (dialog != null) {
                    player.closeInventory();
                    manager.startNavigating(player.getUniqueId());
                    dialog.openAuctionSearch(player, current.search(), "ah_browse");
                    return;
                }
            }
            var signConfig = plugin.getConfigManager().getAuctionHouse()
                    .getConfigurationSection("GUI.BROWSE.SEARCH_SIGN");
            manager.startNavigating(player.getUniqueId());
            SignInputUtil.openFromConfig(plugin, player, signConfig, apply);
        } else if (layout.matchesControl("PLAYER_ITEMS", slot)) {
            if (dispatchControlCommand("PLAYER_ITEMS", player)) {
                return;
            }
            AuctionHouseSounds.click(player, plugin);
            navigate(player, () -> new AuctionYourItemsMenu(plugin, AuctionYourItemsMenu.Origin.AUCTION).open(player));
        } else if (layout.matchesControl("NEXT", slot)) {
            if (dispatchControlCommand("NEXT", player)) {
                return;
            }
            if (renderedPage.hasNext()) {
                AuctionHouseSounds.pageTurn(player, plugin);
                open(player, current.withPage(renderedPage.page() + 1), false);
            }
        }
    }

    private void clearSearch(Player player, AuctionBrowseRequest current) {
        AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.SEARCH);
        plugin.getAuctionHouseManager().clearSearchQuery(player.getUniqueId());
        open(player, current.withSearch(""), false);
    }

    private void purchase(Player player, AuctionListing listing, AuctionBrowseRequest current) {
        plugin.getAuctionHouseManager().purchaseListing(player, listing.id())
                .thenAccept(result -> plugin.getSpigotScheduler().runEntity(player, () -> {
                    if (result.success()) {
                        player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage(
                                "AUCTION_HOUSE.PURCHASE_SUCCESS",
                                "{item}", plugin.getAuctionHouseManager().describeItem(listing.item()),
                                "{price}", NumberUtils.format(listing.price()),
                                "{price_formatted}", plugin.getCurrencyManager().formatMoney(listing.price()),
                                "{seller}", plugin.getHideManager().publicName(listing.sellerUuid(), listing.sellerName())
                        )));
                        AuctionHouseSounds.success(player, plugin);
                        plugin.getShopManager().sendPurchaseActionBar(
                                player,
                                plugin.getAuctionHouseManager().describeItem(listing.item()),
                                listing.item() != null ? listing.item().getAmount() : 1,
                                listing.price()
                        );
                    } else {
                        String key = switch (result.reason()) {
                            case DISABLED -> "AUCTION_HOUSE.DISABLED";
                            case NO_PERMISSION -> "AUCTION_HOUSE.NO_PERMISSION";
                            case LISTING_NOT_FOUND -> "AUCTION_HOUSE.LISTING_NOT_FOUND";
                            case NOT_ACTIVE -> "AUCTION_HOUSE.LISTING_NOT_ACTIVE";
                            case OWN_LISTING -> "AUCTION_HOUSE.CANNOT_BUY_OWN";
                            case NO_MONEY -> "AUCTION_HOUSE.NOT_ENOUGH_MONEY";
                            case INVENTORY_FULL -> "AUCTION_HOUSE.FULL_INVENTORY";
                            case NO_PLAYER_DATA, DATABASE_ERROR -> "AUCTION_HOUSE.PURCHASE_DATABASE_ERROR";
                        };
                        player.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessage(key)));
                        AuctionHouseSounds.fail(player, plugin);
                    }
                    open(player, current, true);
                }));
    }

    private void open(Player player, AuctionBrowseRequest next, boolean sound) {
        if (sound) {
            AuctionHouseSounds.click(player, plugin);
        }
        plugin.getAuctionHouseManager().updateSession(player.getUniqueId(), next);
        navigate(player, () -> new AuctionHouseBrowseMenu(plugin, next).open(player));
    }

    private void navigate(Player player, Runnable action) {
        plugin.getAuctionHouseManager().startNavigating(player.getUniqueId());
        action.run();
    }

    private AuctionHouseManager.AuctionSort nextSort(AuctionHouseManager.AuctionSort current) {
        return nextAllowedSort(
                current,
                plugin.getAuctionHouseManager().getAllowedSorts(),
                plugin.getAuctionHouseManager().getDefaultSort()
        );
    }

    static AuctionHouseManager.AuctionSort nextAllowedSort(
            AuctionHouseManager.AuctionSort current,
            List<AuctionHouseManager.AuctionSort> sorts,
            AuctionHouseManager.AuctionSort fallback
    ) {
        if (sorts == null || sorts.isEmpty()) {
            return fallback != null ? fallback : AuctionHouseManager.AuctionSort.NEWEST;
        }
        int index = sorts.indexOf(current);
        return index < 0
                ? (fallback != null ? fallback : sorts.get(0))
                : sorts.get((index + 1) % sorts.size());
    }

    private MenuGridLayout resolveLayout() {
        return MenuGridLayout.parse(
                plugin.getConfigManager().getAuctionHouse().getConfigurationSection("GUI.BROWSE"),
                CONTROL_SPECS
        );
    }

    private boolean hasControlCommand(String key) {
        return MenuButtonCommand.hasCommand(
                plugin.getConfigManager().getAuctionHouse(),
                "GUI.BROWSE.CONTROLS." + key + ".COMMAND"
        );
    }

    private boolean dispatchControlCommand(String key, Player player) {
        if (!hasControlCommand(key)) {
            return false;
        }
        AuctionHouseSounds.click(player, plugin);
        return MenuButtonCommand.dispatchIfConfigured(
                this,
                plugin,
                player,
                plugin.getConfigManager().getAuctionHouse(),
                "GUI.BROWSE.CONTROLS." + key + ".COMMAND"
        );
    }

    private ItemStack control(
            String key,
            Material material,
            String name,
            List<String> lore,
            String... replacements
    ) {
        return AuctionHouseMenuSupport.control(
                plugin,
                "GUI.BROWSE.CONTROLS." + key,
                material,
                name,
                lore,
                replacements
        );
    }

    @Override
    public void onClose(Player player) {
        plugin.getAuctionHouseManager().stopNavigating(player.getUniqueId());
    }
}
