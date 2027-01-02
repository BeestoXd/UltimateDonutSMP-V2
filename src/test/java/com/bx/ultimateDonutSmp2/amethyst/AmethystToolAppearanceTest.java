package com.bx.ultimateDonutSmp2.amethyst;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AmethystToolAppearanceTest {

    @Test
    void purchasedPickaxeKeepsShopLoreMinusPrice() throws Exception {
        YamlConfiguration shop = new YamlConfiguration();
        shop.load(Path.of("src/main/resources/shop.yml").toFile());

        List<String> shopLore = shop.getStringList("SHARD-STORE.PICKAXE-SILK.LORE");
        AmethystToolAppearance appearance = AmethystToolAppearance.fromShop(
                shop.getString("SHARD-STORE.PICKAXE-SILK.DISPLAY-NAME"),
                shopLore,
                shop.getStringList("SHARD-STORE.PICKAXE-SILK.ENCHANTMENTS")
        );

        assertEquals("&#B34BFFShard Pickaxe", appearance.name());
        assertEquals(List.of(
                "&7Breaks 9 Blocks at Once",
                "&7Silk Touch",
                "&7Efficiency V",
                "&7Unbreaking III",
                "&7Mending",
                "&cSelf Destruct: {time}"
        ), appearance.loreTemplate());
        assertFalse(appearance.loreTemplate().stream().anyMatch(line -> line.contains("<shard>")));
        assertFalse(appearance.loreTemplate().stream().anyMatch(line -> line.contains("Amethyst Drill")));
        assertEquals(List.of("EFFICIENCY:5", "SILK_TOUCH:1", "UNBREAKING:3", "MENDING:1"), appearance.enchantments());

        List<String> owned = AmethystToolAppearance.resolveLore(appearance.loreTemplate(), 86399L);
        assertEquals(shopLore.subList(0, 5), owned.subList(0, 5));
        assertEquals("&cSelf Destruct: 23h 59m 59s", owned.get(5));
        assertFalse(owned.stream().anyMatch(line -> line.contains("<shard>")));
    }

    @Test
    void otherTimedShardToolsKeepTheirShopIdentity() throws Exception {
        YamlConfiguration shop = new YamlConfiguration();
        shop.load(Path.of("src/main/resources/shop.yml").toFile());

        assertEquals(
                List.of(
                        "&7Breaks Full Tree",
                        "&7Efficiency V",
                        "&7Unbreaking III",
                        "&7Mending",
                        "&cSelf Destruct: {time}"
                ),
                AmethystToolAppearance.ownedLoreTemplate(shop.getStringList("SHARD-STORE.AXE-TREECHOP.LORE"))
        );
        assertEquals(
                List.of(
                        "&7Sell Full Chests",
                        "&7Efficiency V",
                        "&7Unbreaking III",
                        "&7Mending",
                        "&cSelf Destruct: {time}"
                ),
                AmethystToolAppearance.ownedLoreTemplate(shop.getStringList("SHARD-STORE.AXE-SELL.LORE"))
        );
        assertEquals(
                List.of(
                        "&7Attacks Mobs For You",
                        "&7Sharpness V",
                        "&7Sweeping Edge III",
                        "&7Fire Aspect II",
                        "&7Knockback II",
                        "&7Looting III",
                        "&7Unbreaking III",
                        "&7Mending",
                        "&cSelf Destruct: {time}"
                ),
                AmethystToolAppearance.ownedLoreTemplate(
                        shop.getStringList("SHARD-STORE.SWORD-AUTOATTACK.LORE")
                )
        );
    }

    @Test
    void liveCountdownStaysOnTheSelfDestructLine() {
        List<String> resolved = AmethystToolAppearance.resolveLore(
                List.of("&fBreaks 9 Blocks at Once", "&cLasts {time}"),
                86399L
        );
        assertEquals("&fBreaks 9 Blocks at Once", resolved.get(0));
        assertTrue(resolved.get(1).startsWith("&cLasts "));
        assertFalse(resolved.get(1).contains("per strike"));
        assertFalse(resolved.get(1).contains("Powered by amethyst"));
    }

    @Test
    void loreTemplateRoundTripsThroughPersistentStorage() {
        List<String> template = List.of("&fBreaks 9 Blocks at Once", "", "&cLasts {time}");
        assertEquals(template, AmethystToolAppearance.decodeTemplate(AmethystToolAppearance.encodeTemplate(template)));
    }

    @Test
    void purchasedHastePotionDropsTheShopPrice() throws Exception {
        YamlConfiguration shop = new YamlConfiguration();
        shop.load(Path.of("src/main/resources/shop.yml").toFile());
        List<String> owned = AmethystToolAppearance.stripPriceLines(
                shop.getStringList("SHARD-STORE.POTION-HASTE.LORE")
        );
        assertEquals(List.of(
                "&9Haste II (00:08:00)",
                "",
                "&5When Applied:",
                "&9+40% Mining Speed",
                "&cSelf Destructs in 24h"
        ), owned);
        assertEquals("&cSelf Destructs in {time}", AmethystToolAppearance.ownedLoreTemplate(
                shop.getStringList("SHARD-STORE.POTION-HASTE.LORE")
        ).getLast());
        assertFalse(owned.stream().anyMatch(line -> line.contains("<shard>")));
        assertFalse(owned.stream().anyMatch(line -> line.contains("250")));
    }

    @Test
    void keepsTheCountdownOnLoreFromEarlierVersions() {
        assertEquals(
                List.of("&cLasts {time}", "&cSelf Destructs in {time}", "&cTime left: {time}"),
                AmethystToolAppearance.ownedLoreTemplate(List.of(
                        "&cLasts 24h", "&#A303F91.5K Shards", "&cSelf Destructs in 24h", "&cTime left: 5h"))
        );
        assertFalse(AmethystToolAppearance.isTimerLine("Breaks 9 Blocks at Once"));
    }
}
