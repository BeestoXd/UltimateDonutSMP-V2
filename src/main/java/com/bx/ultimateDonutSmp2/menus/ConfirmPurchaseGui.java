package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.AuctionBrowseRequest;
import com.bx.ultimateDonutSmp2.models.AuctionListing;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.ShulkerBoxSupport;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.function.Consumer;

public final class ConfirmPurchaseGui extends BaseMenu {

    private final AuctionListing listing;
    private final AuctionBrowseRequest returnRequest;
    private final Consumer<Player> returnAction;

    public ConfirmPurchaseGui(UltimateDonutSmp2 plugin, AuctionListing listing) {
        this(plugin, listing, null, null);
    }

    public ConfirmPurchaseGui(
            UltimateDonutSmp2 plugin,
            AuctionListing listing,
            AuctionBrowseRequest returnRequest
    ) {
        this(plugin, listing, returnRequest, null);
    }

    public ConfirmPurchaseGui(
            UltimateDonutSmp2 plugin,
            AuctionListing listing,
            Consumer<Player> returnAction
    ) {
        this(plugin, listing, null, returnAction);
    }

    private ConfirmPurchaseGui(
            UltimateDonutSmp2 plugin,
            AuctionListing listing,
            AuctionBrowseRequest returnRequest,
            Consumer<Player> returnAction
    ) {
        super(plugin, plugin.getConfigManager().getAuctionHouse()
                .getString("GUI.CONFIRM_PURCHASE.TITLE", "&8Confirm purchase"), 27);
        this.listing = listing;
        this.returnRequest = returnRequest;
        this.returnAction = returnAction;
    }

    @Override
    public void build(Player player) {
        clear();
        if (shouldFillGaps(plugin.getConfigManager().getAuctionHouse())) {
            fill(Material.GRAY_STAINED_GLASS_PANE);
        }
        ItemStack display = AuctionHouseMenuSupport.createListingDisplay(
                plugin,
                plugin.getAuctionHouseManager(),
                listing,
                false
        );
        if (ShulkerBoxSupport.isShulkerBox(display)) {
            AuctionHouseMenuSupport.addLore(display, AuctionHouseMenuSupport.configText(
                    plugin,
                    "GUI.CONFIRM_PURCHASE.PREVIEW_LORE",
                    "&8Click to look inside"
            ));
        }
        set(AuctionHouseMenuSupport.slot(plugin, "GUI.CONFIRM_PURCHASE.ITEM", 13), display);
        set(AuctionHouseMenuSupport.slot(plugin, "GUI.CONFIRM_PURCHASE.CONFIRM", 15),
                AuctionHouseMenuSupport.control(
                        plugin,
                        "GUI.CONFIRM_PURCHASE.CONFIRM",
                        Material.LIME_STAINED_GLASS_PANE,
                        "&aConfirm purchase",
                        List.of("&7Price: {price}", "&eClick to purchase"),
                        "{price}", plugin.getCurrencyManager().formatMoney(listing.price())
                ));
        set(AuctionHouseMenuSupport.slot(plugin, "GUI.CONFIRM_PURCHASE.CANCEL", 11),
                AuctionHouseMenuSupport.control(
                        plugin,
                        "GUI.CONFIRM_PURCHASE.CANCEL",
                        Material.RED_STAINED_GLASS_PANE,
                        "&cCancel",
                        List.of("&7Return to auction house")
                ));
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        if (slot == AuctionHouseMenuSupport.slot(plugin, "GUI.CONFIRM_PURCHASE.CANCEL", 11)) {
            AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.CANCEL);
            reopen(player, false);
            return;
        }
        if (slot == AuctionHouseMenuSupport.slot(plugin, "GUI.CONFIRM_PURCHASE.ITEM", 13)
                && ShulkerBoxSupport.isShulkerBox(listing.item())) {
            AuctionHouseSounds.click(player, plugin);
            plugin.getAuctionHouseManager().startNavigating(player.getUniqueId());
            new ShulkerPreviewGui(
                    plugin,
                    listing.item(),
                    viewer -> new ConfirmPurchaseGui(plugin, listing, returnRequest, returnAction).open(viewer)
            ).open(player);
            return;
        }
        if (slot != AuctionHouseMenuSupport.slot(plugin, "GUI.CONFIRM_PURCHASE.CONFIRM", 15)) {
            return;
        }
        com.bx.ultimateDonutSmp2.managers.AuctionHouseManager manager = plugin.getAuctionHouseManager();
        if (manager.isOnClickCooldown(player.getUniqueId())) {
            return;
        }
        manager.updateClickCooldown(player.getUniqueId());

        AuctionHouseSounds.play(player, plugin, AuctionHouseSounds.CONFIRM);
        manager.purchaseListing(player, listing.id())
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
                    reopen(player, false);
                }));
    }

    private void reopen(Player player, boolean sound) {
        if (sound) {
            AuctionHouseSounds.click(player, plugin);
        }
        if (returnAction != null) {
            returnAction.accept(player);
            return;
        }
        AuctionBrowseRequest request = returnRequest == null
                ? plugin.getAuctionHouseManager().session(player.getUniqueId()).request()
                : returnRequest;
        plugin.getAuctionHouseManager().startNavigating(player.getUniqueId());
        new AuctionHouseBrowseMenu(
                plugin,
                request.page(),
                request.sort(),
                request.category().name()
        ).open(player);
    }

    static boolean shouldFillGaps(org.bukkit.configuration.file.FileConfiguration auctionHouse) {
        if (auctionHouse == null) {
            return true;
        }
        if (auctionHouse.contains("GUI.CONFIRM_PURCHASE.FILL-GAPS")) {
            return auctionHouse.getBoolean("GUI.CONFIRM_PURCHASE.FILL-GAPS", true);
        }
        if (auctionHouse.contains("GUI.CONFIRM_PURCHASE.FILL_GAPS")) {
            return auctionHouse.getBoolean("GUI.CONFIRM_PURCHASE.FILL_GAPS", true);
        }
        return true;
    }

    @Override
    public void onClose(Player player) {
        plugin.getAuctionHouseManager().stopNavigating(player.getUniqueId());
    }
}
