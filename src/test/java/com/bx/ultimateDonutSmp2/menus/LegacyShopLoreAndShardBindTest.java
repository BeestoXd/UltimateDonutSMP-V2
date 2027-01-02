package com.bx.ultimateDonutSmp2.menus;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class LegacyShopLoreAndShardBindTest {

    @Test
    void omitsAuctionLinesWhenAuctionPriceIsDisabledOrInapplicable() {
        List<String> legacyTemplate = List.of(
                "&7Shop price: {shop_price}",
                "{auction_line}",
                "",
                "{favorite_line}",
                "&eLeft-click to buy from the shop",
                "{auction_action}",
                "{favorite_action}"
        );

        List<String> rendered = ShopMenu.buildSharedItemLore(
                legacyTemplate,
                false,
                false,
                line -> line
                        .replace("{shop_price}", "$85")
                        .replace("{auction_line}", "&8Best auction: unavailable")
                        .replace("{auction_action}", "")
                        .replace("{favorite_line}", "&7☆ Not favorited")
                        .replace("{favorite_action}", "")
        );

        assertEquals(List.of(
                "&7Shop price: $85",
                "",
                "&eLeft-click to buy from the shop"
        ), rendered);
    }

    @Test
    void omitsEmptyNoAuctionAndNoAuctionActionWithoutLeavingTrailingBlanks() {
        List<String> template = List.of(
                "&7Price: {shop_price}",
                "{auction_line}",
                "{auction_action}"
        );

        List<String> rendered = ShopMenu.buildSharedItemLore(
                template,
                false,
                true,
                line -> line
                        .replace("{shop_price}", "$100")
                        .replace("{auction_line}", "")
                        .replace("{auction_action}", "")
        );

        assertEquals(List.of("&7Price: $100"), rendered);
    }

    @Test
    void keepsAuctionLineWhenEnabledAndNonEmpty() {
        List<String> template = List.of(
                "&7Price: {shop_price}",
                "{auction_line}",
                "{auction_action}"
        );

        List<String> rendered = ShopMenu.buildSharedItemLore(
                template,
                false,
                true,
                line -> line
                        .replace("{shop_price}", "$100")
                        .replace("{auction_line}", "&7Best auction: $50")
                        .replace("{auction_action}", "&bRight-click to buy the best auction")
        );

        assertEquals(List.of(
                "&7Price: $100",
                "&7Best auction: $50",
                "&bRight-click to buy the best auction"
        ), rendered);
    }

    @Test
    void emptyItemLoreProducesEmptyListWithoutSpacers() {
        assertEquals(List.of(), ShopMenu.buildSharedItemLore(List.of(), false, false, s -> s));
    }

    @Test
    void legacyShardShopBindingOffByDefaultAndResolvesConfiguredPageWhenEnabled() throws Exception {
        YamlConfiguration shipped = YamlConfiguration.loadConfiguration(new File("src/main/resources/shop.yml"));
        assertFalse(shipped.getBoolean("SHOP-GUI.USE-LEGACY-SHARD-SHOP"));
        assertNull(ShardShopMenu.resolveLegacyShardSection(shipped));

        shipped.set("SHOP-GUI.USE-LEGACY-SHARD-SHOP", true);
        assertEquals("SHARD-SHOP-PAGE", ShardShopMenu.resolveLegacyShardSection(shipped));

        YamlConfiguration custom = new YamlConfiguration();
        custom.loadFromString("""
                SHOP-GUI:
                  USE-LEGACY-SHARD-SHOP: true
                CATEGORIES:
                  SHARD:
                    OPENS-PAGE: CUSTOM-SHARDS-PAGE
                CUSTOM-SHARDS-PAGE:
                  TITLE: '&8Custom Shards'
                  ITEMS: {}
                """);
        assertEquals("CUSTOM-SHARDS-PAGE", ShardShopMenu.resolveLegacyShardSection(custom));

        custom.set("CATEGORIES.SHARD.OPENS-PAGE", "MISSING-PAGE");
        assertNull(ShardShopMenu.resolveLegacyShardSection(custom));
    }
}
