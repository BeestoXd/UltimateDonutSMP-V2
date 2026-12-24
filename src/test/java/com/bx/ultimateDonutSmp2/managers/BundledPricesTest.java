package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shipped prices must not let anybody buy something and sell it, or what it makes, for more. */
class BundledPricesTest {

    private static final Map<String, Double> PRICES = new HashMap<>();
    private static final Map<String, String> CATEGORIES = new HashMap<>();
    private static double highestMultiplier;

    @BeforeAll
    static void load() {
        ConfigurationSection prices = yaml("worth.yml").getConfigurationSection("PRICES");
        for (String category : prices.getKeys(false)) {
            ConfigurationSection items = prices.getConfigurationSection(category);
            for (String item : items.getKeys(false)) {
                assertNull(PRICES.put(item, items.getDouble(item)), item + " is priced in two categories");
                CATEGORIES.put(item, category);
            }
        }
        highestMultiplier = 1 + yaml("menus.yml").getLongList("SELL-PROGRESS-MENU.LEVEL").size() * 0.1;
    }

    @Test
    void shopNeverSellsBelowTheHighestResalePrice() {
        YamlConfiguration shop = yaml("shop.yml");
        int checked = 0;
        for (String page : new String[]{"END-PAGE", "NETHER-PAGE", "GEAR-PAGE", "FOOD-PAGE"}) {
            ConfigurationSection items = shop.getConfigurationSection(page + ".ITEMS");
            for (String key : items.getKeys(false)) {
                double resale = PRICES.getOrDefault(items.getString(key + ".MATERIAL"), 0D) * highestMultiplier;
                double cost = items.getDouble(key + ".UNIT-PRICE");
                assertTrue(cost > resale, page + "." + key + " costs " + cost + " and resells for " + resale);
                checked++;
            }
        }
        assertTrue(checked > 30);
    }

    @Test
    void storageBlocksAreWorthTheirContentsInTheSameCategory() {
        storage("IRON_BLOCK", "IRON_INGOT", 9);
        storage("GOLD_BLOCK", "GOLD_INGOT", 9);
        storage("DIAMOND_BLOCK", "DIAMOND", 9);
        storage("EMERALD_BLOCK", "EMERALD", 9);
        storage("COAL_BLOCK", "COAL", 9);
        storage("REDSTONE_BLOCK", "REDSTONE", 9);
        storage("LAPIS_BLOCK", "LAPIS_LAZULI", 9);
        storage("COPPER_BLOCK", "COPPER_INGOT", 9);
        storage("RAW_IRON_BLOCK", "RAW_IRON", 9);
        storage("HAY_BLOCK", "WHEAT", 9);
        storage("SLIME_BLOCK", "SLIME_BALL", 9);
        storage("BONE_BLOCK", "BONE_MEAL", 9);
        storage("GLOWSTONE", "GLOWSTONE_DUST", 4);
        storage("CLAY", "CLAY_BALL", 4);
        storage("SNOW_BLOCK", "SNOWBALL", 4);
        storage("MELON", "MELON_SLICE", 9);
    }

    @Test
    void craftingFromAnotherCategoryStaysBelowTheIngredients() {
        crafted("DIAMOND_CHESTPLATE", Map.of("DIAMOND", 8));
        crafted("IRON_PICKAXE", Map.of("IRON_INGOT", 3, "STICK", 2));
        crafted("HOPPER", Map.of("IRON_INGOT", 5, "CHEST", 1));
        crafted("TNT", Map.of("GUNPOWDER", 5, "SAND", 4));
        crafted("END_CRYSTAL", Map.of("GLASS", 7, "ENDER_EYE", 1, "GHAST_TEAR", 1));
        crafted("BREAD", Map.of("WHEAT", 3));
        crafted("NAME_TAG", Map.of("PAPER", 1, "IRON_NUGGET", 1));
    }

    @Test
    void oreBlocksAreWorthWhatFortuneGetsOutOfThem() {
        ore("DIAMOND_ORE", "DIAMOND", 2.2);
        ore("COAL_ORE", "COAL", 2.2);
        ore("IRON_ORE", "RAW_IRON", 2.2);
        ore("GOLD_ORE", "RAW_GOLD", 2.2);
        ore("REDSTONE_ORE", "REDSTONE", 6);
        ore("LAPIS_ORE", "LAPIS_LAZULI", 14.3);
        ore("EMERALD_ORE", "EMERALD", 2.2);
        ore("NETHER_QUARTZ_ORE", "QUARTZ", 2.2);
    }

    /** Older files list hay under BLOCKS. A second entry under CROPS would replace the owner's price. */
    @Test
    void anItemTheOwnerPricesElsewhereIsNotAddedAgain() {
        YamlConfiguration owner = new YamlConfiguration();
        owner.set("PRICES.BLOCKS.HAY_BLOCK", 170.0);
        owner.set("PRICES.CROPS.WHEAT", 18.0);

        assertTrue(ConfigManager.isPricedInAnotherCategory("worth.yml", owner, "PRICES.CROPS.HAY_BLOCK"));
        assertFalse(ConfigManager.isPricedInAnotherCategory("worth.yml", owner, "PRICES.CROPS.MELON"));
        assertFalse(ConfigManager.isPricedInAnotherCategory("worth.yml", owner, "PRICES.CROPS"));
        assertFalse(ConfigManager.isPricedInAnotherCategory("shop.yml", owner, "PRICES.CROPS.HAY_BLOCK"));
    }

    private static void storage(String block, String content, int amount) {
        assertEquals(CATEGORIES.get(content), CATEGORIES.get(block), block + " and " + content + " turn into each other");
        double contents = PRICES.get(content) * amount;
        assertTrue(PRICES.get(block) <= contents + 1e-6, block + " is worth more than what goes in");
        assertTrue(PRICES.get(block) >= contents * 0.99, block + " is worth less than what comes out");
    }

    private static void crafted(String result, Map<String, Integer> ingredients) {
        double cost = ingredients.entrySet().stream().mapToDouble(e -> PRICES.get(e.getKey()) * e.getValue()).sum();
        assertTrue(PRICES.get(result) <= cost, result + " sells for more than its ingredients");
    }

    private static void ore(String block, String drop, double average) {
        assertTrue(PRICES.get(block) >= PRICES.get(drop) * average, block + " costs less than what Fortune III drops");
    }

    private static YamlConfiguration yaml(String name) {
        return YamlConfiguration.loadConfiguration(new File("src/main/resources", name));
    }
}
