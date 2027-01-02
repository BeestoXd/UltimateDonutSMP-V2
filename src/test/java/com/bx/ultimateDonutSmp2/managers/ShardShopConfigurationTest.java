package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.amethyst.AmethystToolAppearance;
import com.bx.ultimateDonutSmp2.amethyst.AmethystToolType;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shard shop as it was on donutsmp.net on 2 January 2027: every slot, price, name and line. */
class ShardShopConfigurationTest {

    private static final String PRICE = "<shard> &#B34BFF&l";

    private static final List<ExpectedItem> ITEMS = List.of(
            tool("SWORD-AUTOATTACK", "NETHERITE_SWORD", 0, "SHARD_SWORD", "Shard Sword", "Attacks Mobs For You",
                    "Sharpness V", "Sweeping Edge III", "Fire Aspect II", "Knockback II", "Looting III",
                    "Unbreaking III", "Mending"),
            tool("PICKAXE-SILK", "NETHERITE_PICKAXE", 1, "DRILL", "Shard Pickaxe", "Breaks 9 Blocks at Once",
                    "Silk Touch", "Efficiency V", "Unbreaking III", "Mending"),
            tool("AXE-TREECHOP", "NETHERITE_AXE", 2, "CHOPPER", "Shard Axe", "Breaks Full Tree",
                    "Efficiency V", "Unbreaking III", "Mending"),
            tool("AXE-SELL", "NETHERITE_AXE", 3, "SELL_AXE", "Shard Sell Axe", "Sell Full Chests",
                    "Efficiency V", "Unbreaking III", "Mending"),
            new ExpectedItem("POTION-HASTE", "POTION", 4, 250, "HASTE_POTION", "&#B34BFFShard Potion of Haste",
                    List.of("&9Haste II (00:08:00)", "", "&5When Applied:", "&9+40% Mining Speed",
                            "&cSelf Destructs in 24h", PRICE + "250"), List.of()),
            gear("ARMOR-HELMET", "NETHERITE_HELMET", 9, 750, "Netherite Helmet",
                    "PROTECTION:4", "RESPIRATION:3", "AQUA_AFFINITY:1", "UNBREAKING:3", "MENDING:1"),
            gear("ARMOR-CHESTPLATE", "NETHERITE_CHESTPLATE", 10, 750, "Netherite Chestplate",
                    "PROTECTION:4", "UNBREAKING:3", "MENDING:1"),
            gear("ARMOR-LEGGINGS", "NETHERITE_LEGGINGS", 11, 750, "Netherite Leggings",
                    "PROTECTION:4", "SWIFT_SNEAK:3", "UNBREAKING:3", "MENDING:1"),
            gear("ARMOR-BOOTS", "NETHERITE_BOOTS", 12, 750, "Netherite Boots",
                    "PROTECTION:4", "FEATHER_FALLING:4", "SOUL_SPEED:3", "DEPTH_STRIDER:3", "UNBREAKING:3", "MENDING:1"),
            gear("WEAPON-SWORD", "NETHERITE_SWORD", 13, 750, "Netherite Sword",
                    "SHARPNESS:5", "SWEEPING_EDGE:3", "FIRE_ASPECT:2", "KNOCKBACK:2", "LOOTING:3", "UNBREAKING:3",
                    "MENDING:1"),
            gear("TOOL-PICKAXE-SILK", "NETHERITE_PICKAXE", 14, 500, "Netherite Pickaxe",
                    "SILK_TOUCH:1", "EFFICIENCY:5", "UNBREAKING:3", "MENDING:1"),
            gear("TOOL-PICKAXE-FORTUNE", "NETHERITE_PICKAXE", 15, 500, "Netherite Pickaxe",
                    "FORTUNE:3", "EFFICIENCY:5", "UNBREAKING:3", "MENDING:1"),
            gear("TOOL-SHOVEL", "NETHERITE_SHOVEL", 16, 400, "Netherite Shovel",
                    "EFFICIENCY:5", "UNBREAKING:3", "MENDING:1"),
            gear("TOOL-AXE", "NETHERITE_AXE", 17, 300, "Netherite Axe",
                    "EFFICIENCY:5", "UNBREAKING:3", "MENDING:1"),
            gear("WEAPON-MACE", "MACE", 18, 1000, "Mace",
                    "WIND_BURST:3", "DENSITY:5", "FIRE_ASPECT:2", "UNBREAKING:3", "MENDING:1"),
            gear("WEAPON-SPEAR", "NETHERITE_SPEAR", 19, 750, "Netherite Spear",
                    "LUNGE:3", "SHARPNESS:5", "FIRE_ASPECT:2", "KNOCKBACK:2", "LOOTING:3", "UNBREAKING:3", "MENDING:1"),
            gear("TOOL-HOE", "NETHERITE_HOE", 20, 250, "Netherite Hoe",
                    "SILK_TOUCH:1", "EFFICIENCY:5", "UNBREAKING:3", "MENDING:1"),
            gear("WEAPON-CROSSBOW", "CROSSBOW", 21, 250, "Crossbow",
                    "PIERCING:4", "QUICK_CHARGE:3", "UNBREAKING:3", "MENDING:1"),
            // Minecraft shows Flame without its level, so this tooltip is written out.
            new ExpectedItem("WEAPON-BOW", "BOW", 22, 250, null, "&fBow",
                    List.of("&7Power V", "&7Flame I", "&7Punch II", "&7Unbreaking III", "&7Mending", PRICE + "250"),
                    List.of("POWER:5", "FLAME:1", "PUNCH:2", "UNBREAKING:3", "MENDING:1")));

    private static ConfigurationSection shop;

    @BeforeAll
    static void load() {
        shop = YamlConfiguration.loadConfiguration(new File("src/main/resources/shop.yml"))
                .getConfigurationSection("SHARD-STORE");
    }

    @Test
    void theChestAndItsBottomRowMatch() {
        assertEquals("Shard Shop", shop.getString("TITLE"), "without a color, like the title of any chest");
        assertEquals(54, shop.getInt("SIZE"));
        assertEquals("SHARD", shop.getString("CURRENCY"));

        assertEquals(49, shop.getInt("BUTTONS.BALANCE.SLOT"));
        assertEquals("AMETHYST_SHARD", shop.getString("BUTTONS.BALANCE.MATERIAL"));
        assertEquals("&fShard Shop", shop.getString("BUTTONS.BALANCE.NAME"));
        assertEquals(List.of("&7You have " + PRICE + "{shards}", "", "&7&oVisit our website to purchase shards"),
                shop.getStringList("BUTTONS.BALANCE.LORE"));

        assertEquals(50, shop.getInt("BUTTONS.RANKS.SLOT"));
        assertEquals("PLAYER_HEAD", shop.getString("BUTTONS.RANKS.MATERIAL"));
        assertTrue(shop.getString("BUTTONS.RANKS.HEAD-TEXTURE", "").isBlank(), "the default Steve head");
        assertEquals("&fRanks", shop.getString("BUTTONS.RANKS.NAME"));
        assertEquals(List.of("&7&oClick to view"), shop.getStringList("BUTTONS.RANKS.LORE"));
    }

    @Test
    void nothingIsMissingAndNothingIsTooMuch() {
        Map<Integer, String> bySlot = new TreeMap<>();
        for (String key : shop.getKeys(false)) {
            if (shop.contains(key + ".MATERIAL")) {
                bySlot.put(shop.getInt(key + ".SLOT"), key);
            }
        }
        Map<Integer, String> expected = new TreeMap<>();
        ITEMS.forEach(item -> expected.put(item.slot(), item.key()));
        assertEquals(expected, bySlot);
    }

    @Test
    void everyItemLooksAndCostsTheSame() {
        for (ExpectedItem expected : ITEMS) {
            ConfigurationSection item = shop.getConfigurationSection(expected.key());
            assertNotNull(item, expected.key());
            assertEquals(expected.material(), item.getString("MATERIAL"), expected.key());
            assertEquals(expected.price(), item.getDouble("UNIT-PRICE"), 0.001, expected.key());
            assertEquals("SHARD", item.getString("CURRENCY"), expected.key());
            assertEquals(expected.name(), item.getString("DISPLAY-NAME"), expected.key());
            assertEquals(expected.lore(), item.getStringList("LORE"), expected.key());
            assertEquals(expected.enchantments(), item.getStringList("ENCHANTMENTS"), expected.key());
            assertEquals(1, item.getInt("MIN-QUANTITY"), expected.key());
            assertEquals(1, item.getInt("MAX-QUANTITY"), expected.key());
            assertEquals(1, item.getInt("DEFAULT-QUANTITY"), expected.key());
            assertTrue(item.getBoolean("HIDE-QUANTITY-BUTTONS"), expected.key());
        }
    }

    /** With the enchantments in the lore and below the name by themselves, each of them would show up twice. */
    @Test
    void enchantmentsShowUpOnce() {
        for (ExpectedItem expected : ITEMS) {
            ConfigurationSection item = shop.getConfigurationSection(expected.key());
            boolean writtenOut = expected.lore().size() > 1;
            assertEquals(writtenOut, item.getBoolean("HIDE-ENCHANTS"), expected.key());
            assertEquals(expected.tool() == null, item.getBoolean("VANILLA-NAME"), expected.key());
            assertEquals(expected.tool() == null ? "&f" : null, item.getString("NAME-COLOR"), expected.key());
        }
        assertTrue(shop.getBoolean("POTION-HASTE.HIDE-EFFECTS"));
    }

    @Test
    void shardToolsAreHandedOutAsAmethystToolsForADay() {
        for (ExpectedItem expected : ITEMS) {
            ConfigurationSection item = shop.getConfigurationSection(expected.key());
            assertEquals(expected.tool(), item.getString("AMETHYST-TOOL"), expected.key());
            boolean saysHowLongItLasts = expected.lore().stream()
                    .anyMatch(line -> AmethystToolAppearance.isTimerLine(ColorUtils.strip(line)));
            assertEquals(expected.tool() != null, saysHowLongItLasts, expected.key());
            if (expected.tool() == null) {
                continue;
            }
            assertNotNull(AmethystToolType.fromString(expected.tool()), expected.key());
            assertEquals(86400L, item.getLong("AMETHYST-DURATION"), expected.key());
            assertTrue(item.getBoolean("HAND-OVER-ITEM", true), expected.key());
            assertTrue(item.getBoolean("KEEP-DISPLAY"), expected.key());
            assertTrue(item.getString("COMMAND", "").isBlank(), expected.key() + " must not also run a give command");
        }
    }

    @Test
    void thePotionHasTheColorTheGlintAndTheEffect() {
        ConfigurationSection potion = shop.getConfigurationSection("POTION-HASTE");
        assertEquals(List.of("haste:1:9600"), potion.getStringList("POTION-EFFECTS"));
        assertEquals("AA00FF", potion.getString("POTION-COLOR"));
        assertTrue(potion.getBoolean("GLINT"));
    }

    @Test
    void whatThePlayerGetsHasNoPriceOnIt() {
        for (ExpectedItem expected : ITEMS) {
            List<String> owned = AmethystToolAppearance.stripPriceLines(expected.lore());
            assertEquals(expected.lore().subList(0, expected.lore().size() - 1), owned, expected.key());
            assertFalse(owned.stream().anyMatch(line -> line.contains("<shard>")), expected.key());
        }
    }

    private static ExpectedItem tool(String key, String material, int slot, String tool, String name, String... lines) {
        List<String> lore = new ArrayList<>();
        for (String line : lines) {
            lore.add("&7" + line);
        }
        lore.add("&cSelf Destruct: 24h");
        lore.add(PRICE + "1.5K");
        List<String> enchantments = switch (key) {
            case "SWORD-AUTOATTACK" -> List.of("SHARPNESS:5", "SWEEPING_EDGE:3", "FIRE_ASPECT:2", "KNOCKBACK:2",
                    "LOOTING:3", "UNBREAKING:3", "MENDING:1");
            case "PICKAXE-SILK" -> List.of("EFFICIENCY:5", "SILK_TOUCH:1", "UNBREAKING:3", "MENDING:1");
            default -> List.of("EFFICIENCY:5", "UNBREAKING:3", "MENDING:1");
        };
        return new ExpectedItem(key, material, slot, 1500, tool, "&#B34BFF" + name, lore, enchantments);
    }

    private static ExpectedItem gear(
            String key, String material, int slot, double price, String name, String... enchantments) {
        return new ExpectedItem(key, material, slot, price, null, "&f" + name,
                List.of(PRICE + (price == 1000 ? "1K" : String.valueOf((int) price))), List.of(enchantments));
    }

    private record ExpectedItem(String key, String material, int slot, double price, String tool, String name,
                                List<String> lore, List<String> enchantments) {
    }
}
