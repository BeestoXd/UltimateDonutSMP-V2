package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.AuctionHouseManager;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.models.AuctionClaim;
import com.bx.ultimateDonutSmp2.models.AuctionListing;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

final class AuctionHouseMenuSupport {

    private AuctionHouseMenuSupport() {}

    static ItemStack createListingDisplay(
            UltimateDonutSmp2 plugin,
            AuctionHouseManager manager,
            AuctionListing listing,
            boolean ownedByViewer
    ) {
        LanguageManager language = plugin.getLanguageManager();
        if (showsShortEntries(plugin)) {
            return withLore(listing.item(), language.menuList(
                    "AUCTION_HOUSE.ENTRY.SHORT_LORE",
                    List.of("&#00FC00$ &f{price}"),
                    "{price}", plugin.getCurrencyManager()
                            .formatCompactAmount(CurrencyManager.CurrencyType.MONEY, listing.price())
            ));
        }
        List<String> defaultLore = List.of(
                "",
                "&7Seller: &f{seller}",
                "&7Price: {price}",
                "&7You receive: {payout}",
                "&7Time left: &f{time}",
                "&7Listing ID: &f#{id}",
                ""
        );
        List<String> extraLore = new ArrayList<>(language.menuList(
                "AUCTION_HOUSE.ENTRY.LISTING_LORE",
                defaultLore,
                "{seller}", plugin.getHideManager().publicName(listing.sellerUuid(), listing.sellerName()),
                "{price}", plugin.getCurrencyManager().formatMoney(listing.price()),
                "{payout}", plugin.getCurrencyManager().formatMoney(listing.sellerPayout()),
                "{time}", manager.formatRemaining(listing.secondsRemaining(System.currentTimeMillis())),
                "{id}", String.valueOf(listing.id())
        ));
        if (!ownedByViewer) {
            // The payout is what the seller gets after tax; a buyer read it as money coming to them (#315).
            extraLore = withoutPayoutLines(language.menuList("AUCTION_HOUSE.ENTRY.LISTING_LORE", defaultLore), extraLore);
        }
        extraLore.add(ownedByViewer
                ? language.menu("AUCTION_HOUSE.ENTRY.MANAGE", "&eClick to manage listing")
                : language.menu("AUCTION_HOUSE.ENTRY.BUY", "&eBuy this item"));
        return decorateItem(plugin, listing.item(), manager.describeItem(listing.item()), extraLore);
    }

    static boolean showsShortEntries(UltimateDonutSmp2 plugin) {
        return plugin.getConfigManager().getAuctionHouse().getBoolean("GUI.BROWSE.SHORT_ENTRIES", false);
    }

    /** The item with more lines below it. The game shows its name, in the language and color it has for it. */
    static ItemStack withLore(ItemStack source, List<String> lines) {
        ItemStack display = source.clone();
        ItemMeta meta = display.getItemMeta();
        if (meta != null) {
            List<String> lore = meta.hasLore() && meta.getLore() != null
                    ? new ArrayList<>(meta.getLore())
                    : new ArrayList<>();
            lore.addAll(ColorUtils.toComponentList(lines));
            meta.setLore(lore);
            display.setItemMeta(meta);
        }
        return display;
    }

    /**
     * Drops the lines whose template uses {payout}. The template is read without replacements so
     * the line is found by its placeholder, whatever the language or wording around it.
     */
    static List<String> withoutPayoutLines(List<String> template, List<String> resolved) {
        if (template == null || resolved == null || template.size() != resolved.size()) {
            return resolved == null ? new ArrayList<>() : new ArrayList<>(resolved);
        }
        List<String> kept = new ArrayList<>(resolved.size());
        for (int i = 0; i < resolved.size(); i++) {
            String raw = template.get(i);
            if (raw == null || !raw.contains("{payout}")) {
                kept.add(resolved.get(i));
            }
        }
        return kept;
    }

    static ItemStack createClaimDisplay(
            UltimateDonutSmp2 plugin,
            AuctionHouseManager manager,
            AuctionClaim claim
    ) {
        LanguageManager language = plugin.getLanguageManager();
        if (claim.moneyClaim()) {
            return ItemUtils.createItem(
                    Material.SUNFLOWER,
                    language.menu(
                            "AUCTION_HOUSE.ENTRY.MONEY_CLAIM_NAME",
                            "{money_color}{money_name} claim",
                            "{money_color}", plugin.getCurrencyManager().color(CurrencyManager.CurrencyType.MONEY),
                            "{money_name}", plugin.getCurrencyManager().singular(CurrencyManager.CurrencyType.MONEY)
                    ),
                    language.menuList(
                            "AUCTION_HOUSE.ENTRY.MONEY_CLAIM_LORE",
                            List.of("&7Amount: {amount}", "&7Source listing: &f#{id}", "", "&eClick to claim"),
                            "{amount}", plugin.getCurrencyManager().formatMoney(claim.moneyAmount()),
                            "{id}", String.valueOf(claim.sourceListingId())
                    )
            );
        }

        List<String> extraLore = language.menuList(
                "AUCTION_HOUSE.ENTRY.ITEM_CLAIM_LORE",
                List.of(
                        "",
                        "&7Claim type: &freturned item",
                        "&7Source listing: &f#{id}",
                        "&7Created: &f{created}",
                        "",
                        "&eClick to claim"
                ),
                "{id}", String.valueOf(claim.sourceListingId()),
                "{created}", NumberUtils.formatTimeLong(Math.max(0L,
                        (System.currentTimeMillis() - claim.createdAt()) / 1000L))
        );
        return decorateItem(plugin, claim.item(), manager.describeItem(claim.item()), extraLore);
    }

    static ItemStack decorateItem(
            UltimateDonutSmp2 plugin,
            ItemStack source,
            String fallbackDisplayName,
        List<String> extraLore
    ) {
        if (source == null || source.getType().isAir()) {
            return ItemUtils.createItem(
                    Material.BARRIER,
                    plugin.getLanguageManager().menu("AUCTION_HOUSE.ENTRY.MISSING_NAME", "&cMissing item"),
                    plugin.getLanguageManager().menuList("AUCTION_HOUSE.ENTRY.MISSING_LORE",
                            List.of("&7This entry has no item data."))
            );
        }

        ItemStack display = source.clone();
        ItemMeta meta = display.getItemMeta();
        if (meta == null) {
            return display;
        }

        List<String> combinedLore = new ArrayList<>();
        if (meta.hasLore() && meta.getLore() != null) {
            for (String line : meta.getLore()) {
                combinedLore.add(ColorUtils.toLegacyString(line));
            }
        }
        combinedLore.addAll(extraLore);

        if (!meta.hasDisplayName() && fallbackDisplayName != null && !fallbackDisplayName.isBlank()) {
            meta.setDisplayName(ColorUtils.toComponent("&b" + fallbackDisplayName));
        }
        meta.setLore(ColorUtils.toComponentList(combinedLore));
        display.setItemMeta(meta);
        return display;
    }

    static int slot(UltimateDonutSmp2 plugin, String path, int fallback) {
        return plugin.getConfigManager().getAuctionHouse().getInt(path + ".SLOT", fallback);
    }

    static ItemStack control(
            UltimateDonutSmp2 plugin,
            String path,
            Material fallbackMaterial,
            String fallbackName,
            List<String> fallbackLore,
            String... replacements
    ) {
        FileConfiguration config = plugin.getConfigManager().getAuctionHouse();
        Material material = fallbackMaterial;
        String configuredMaterial = config.getString(path + ".MATERIAL", fallbackMaterial.name());
        if (configuredMaterial != null) {
            try {
                material = Material.valueOf(configuredMaterial.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }
        String name = replace(config.getString(path + ".NAME", fallbackName), replacements);
        List<String> configuredLore = config.getStringList(path + ".LORE");
        List<String> lore = (configuredLore.isEmpty() ? fallbackLore : configuredLore).stream()
                .map(line -> replace(line, replacements))
                .toList();
        return ItemUtils.createItem(material, name, lore);
    }

    static ItemStack controlUsingLore(
            UltimateDonutSmp2 plugin,
            String path,
            Material fallbackMaterial,
            String fallbackName,
            List<String> lore,
            String... replacements
    ) {
        FileConfiguration config = plugin.getConfigManager().getAuctionHouse();
        Material material = fallbackMaterial;
        String configuredMaterial = config.getString(path + ".MATERIAL", fallbackMaterial.name());
        if (configuredMaterial != null) {
            try {
                material = Material.valueOf(configuredMaterial.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }
        String name = replace(config.getString(path + ".NAME", fallbackName), replacements);
        List<String> lines = (lore == null ? List.<String>of() : lore).stream()
                .map(line -> replace(line, replacements))
                .toList();
        return ItemUtils.createItem(material, name, lines);
    }

    static List<String> browseFilterLore(
            AuctionHouseManager.AuctionSort current,
            List<AuctionHouseManager.AuctionSort> allowed,
            List<String> prefix
    ) {
        List<String> lore = new ArrayList<>(prefix == null || prefix.isEmpty()
                ? List.of("&o&7Next option")
                : prefix);
        lore.add("");
        List<AuctionHouseManager.AuctionSort> sorts = allowed == null || allowed.isEmpty()
                ? List.of(
                        AuctionHouseManager.AuctionSort.PRICE_LOWEST,
                        AuctionHouseManager.AuctionSort.PRICE_HIGHEST,
                        AuctionHouseManager.AuctionSort.NEWEST)
                : allowed;
        for (AuctionHouseManager.AuctionSort sort : sorts) {
            lore.add((sort == current ? "&f▪ " : "&8▪ ") + browseFilterLabel(sort));
        }
        return lore;
    }

    static String browseFilterLabel(AuctionHouseManager.AuctionSort sort) {
        return LanguageManager.translateBuiltInText(switch (sort) {
            case PRICE_LOWEST -> "Lowest Price";
            case PRICE_HIGHEST -> "Highest Price";
            case NEWEST -> "Recently Listed";
            case EXPIRING_SOON -> "Expiring Soon";
            case OLDEST -> "Oldest";
        });
    }

    static void addLore(ItemStack item, String... lines) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        List<String> lore = meta.hasLore() && meta.getLore() != null
                ? new ArrayList<>(meta.getLore())
                : new ArrayList<>();
        for (String line : lines) {
            lore.add(ColorUtils.colorize(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
    }

    static String configText(
            UltimateDonutSmp2 plugin,
            String path,
            String fallback,
            String... replacements
    ) {
        return replace(plugin.getConfigManager().getAuctionHouse().getString(path, fallback), replacements);
    }

    static List<String> configList(
            UltimateDonutSmp2 plugin,
            String path,
            List<String> fallback,
            String... replacements
    ) {
        List<String> configured = plugin.getConfigManager().getAuctionHouse().getStringList(path);
        return (configured.isEmpty() ? fallback : configured).stream()
                .map(line -> replace(line, replacements))
                .toList();
    }

    private static String replace(String value, String... replacements) {
        String result = value == null ? "" : value;
        for (int index = 0; index + 1 < replacements.length; index += 2) {
            result = result.replace(replacements[index], replacements[index + 1]);
        }
        return result;
    }
}
