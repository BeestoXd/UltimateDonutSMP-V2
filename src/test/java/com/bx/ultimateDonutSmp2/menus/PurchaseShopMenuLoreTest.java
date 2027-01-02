package com.bx.ultimateDonutSmp2.menus;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PurchaseShopMenuLoreTest {

    @Test
    void shardBuyPriceDoesNotAppendXShards() {
        String collapsed = PurchaseShopMenu.collapseRedundantShardSuffix("&fBUY PRICE: &5${price}X &lShards");
        assertEquals("&fBUY PRICE: &5{price_formatted}", collapsed);

        String resolved = PurchaseShopMenu.replacePricePlaceholders(
                collapsed,
                "1.5K",
                "★ 1.5K Shards"
        );
        assertEquals("&fBUY PRICE: &5★ 1.5K Shards", resolved);
        assertFalse(resolved.contains("ShardsX"));
        assertFalse(resolved.contains("X Shards"));
    }

    @Test
    void confirmationKeepsShardShopPickaxeLoreOnce() throws Exception {
        YamlConfiguration shop = new YamlConfiguration();
        shop.load(Path.of("src/main/resources/shop.yml").toFile());
        List<String> shopLore = shop.getStringList("SHARD-STORE.PICKAXE-SILK.LORE");

        List<String> lore = PurchaseShopMenu.previewLore(
                shopLore,
                "&fBUY PRICE: &#A303F9★ 1.5K Shards",
                false,
                1,
                1,
                1,
                "Shards"
        );

        assertEquals(shopLore, lore);
        assertEquals(1, lore.stream().filter(line -> line.contains("Silk Touch")).count());
        assertEquals(1, lore.stream().filter(line -> line.contains("Efficiency V")).count());
        assertFalse(lore.stream().anyMatch(line -> line.contains("BUY PRICE")));
        assertFalse(lore.stream().anyMatch(line -> line.contains("Quantity:")));
        assertFalse(lore.stream().anyMatch(line -> line.contains("ShardsX")));
    }

    @Test
    void confirmationKeepsHastePotionShopLore() throws Exception {
        YamlConfiguration shop = new YamlConfiguration();
        shop.load(Path.of("src/main/resources/shop.yml").toFile());
        List<String> shopLore = shop.getStringList("SHARD-STORE.POTION-HASTE.LORE");

        List<String> lore = PurchaseShopMenu.previewLore(
                shopLore,
                "&fBUY PRICE: &#A303F9★ 250 Shards",
                false,
                1,
                1,
                1,
                "Shards"
        );

        assertEquals(shopLore, lore);
        assertEquals("<shard> &#B34BFF&l250", lore.getLast());
        assertFalse(lore.stream().anyMatch(line -> line.contains("BUY PRICE")));
        assertFalse(lore.stream().anyMatch(line -> line.contains("No Effects")));
    }

    /** Shops from earlier versions write the price out, and an update leaves their shop.yml alone. */
    @Test
    void bothWaysToWriteAShardPriceCountAsOne() {
        for (String price : List.of("<shard> &#B34BFF&l1.5K", "&#A303F91.5K Shards")) {
            assertTrue(PurchaseShopMenu.isShopPriceLine(price), price);
            assertEquals(List.of("&7Silk Touch", price), PurchaseShopMenu.previewLore(
                    List.of("&7Silk Touch", price), "&fCost: 1.5K", false, 1, 1, 1, "Shards"));
        }
        assertFalse(PurchaseShopMenu.isShopPriceLine("&7Breaks 9 Blocks at Once"));
        assertFalse(PurchaseShopMenu.isShopPriceLine("&7You have <shard>"));
    }

    @Test
    void adjustableMoneyItemsStillGetBuyPriceAndQuantity() {
        List<String> lore = PurchaseShopMenu.previewLore(
                List.of("&7A useful item"),
                "&fBUY PRICE: &a$10",
                true,
                2,
                1,
                64,
                "dollars"
        );
        assertEquals(List.of(
                "&7A useful item",
                "",
                "&fBUY PRICE: &a$10",
                "&7Quantity: &f2",
                "&7Allowed: &f1&7 - &f64",
                "&7Currency: &fdollars"
        ), lore);
    }

    @Test
    void bundledShardPriceLineUsesFormattedPlaceholder() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.load(Path.of("src/main/resources/menus.yml").toFile());
        String shardLine = menus.getString("CHECKOUT-MENU.BUTTONS.MAIN.LORE.SHARD");
        assertTrue(shardLine.contains("{price_formatted}"), shardLine);
        assertFalse(shardLine.contains("${price}X"), shardLine);
    }

    @Test
    void successfulPurchaseReturnsToShardShopNotConfirmation() {
        assertEquals("SHARD-STORE", PurchaseShopMenu.originAfterPurchase("SHARD-STORE", false));
        assertEquals("SHARD-STORE", PurchaseShopMenu.originAfterPurchase("shard-store", false));
        assertEquals("FAVORITES", PurchaseShopMenu.originAfterPurchase("SHARD-STORE", true));
        assertEquals("MONEY-MENU", PurchaseShopMenu.originAfterPurchase("MONEY-MENU", false));
        assertFalse("CHECKOUT-MENU".equalsIgnoreCase(
                PurchaseShopMenu.originAfterPurchase("SHARD-STORE", false)
        ));
    }
}
