package com.bx.ultimateDonutSmp2.menus;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuGridLayoutAndCommandTest {

    @Test
    void inactiveLayoutKeepsNumericSlotsAndSize() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("GUI.BROWSE.SIZE", 54);
        yaml.set("GUI.BROWSE.CONTROLS.FILTER.SLOT", 46);
        yaml.set("GUI.BROWSE.CONTROLS.QUICK_BUY.SLOT", 48);

        MenuGridLayout layout = MenuGridLayout.parse(
                yaml.getConfigurationSection("GUI.BROWSE"),
                AuctionHouseBrowseMenu.CONTROL_SPECS
        );

        assertFalse(layout.isActive());
        assertEquals(54, layout.inventorySize(54));
        assertEquals(List.of(46), layout.slotsFor("FILTER"));
        assertEquals(List.of(48), layout.slotsFor("QUICK_BUY"));
        assertEquals(List.of(49), layout.slotsFor("REFRESH"));
        assertEquals(5, layout.contentSlotAt(5));
        assertEquals(5, layout.contentIndexForSlot(5));
        assertEquals(45, layout.contentCapacity(45));
    }

    @Test
    void activeLayoutMapsFillerItemsAndDefaultControlLetters() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("GUI.BROWSE.LAYOUT", List.of(
                "XXXXXXXXX",
                "XIIIIIIIX",
                "XIIIIIIIX",
                "X.......X",
                "X.......X",
                "PXFQRSMXN"
        ));

        MenuGridLayout layout = MenuGridLayout.parse(
                yaml.getConfigurationSection("GUI.BROWSE"),
                AuctionHouseBrowseMenu.CONTROL_SPECS
        );

        assertTrue(layout.isActive());
        assertEquals(54, layout.inventorySize(27));
        assertEquals(Material.LIGHT_GRAY_STAINED_GLASS_PANE, layout.fillerMaterial());
        assertEquals(28, layout.contentSlots().size());
        assertEquals(10, layout.contentSlotAt(0));
        assertEquals(43, layout.contentSlotAt(27));
        assertEquals(0, layout.contentIndexForSlot(10));
        assertEquals(-1, layout.contentIndexForSlot(0));
        assertTrue(layout.fillerSlots().contains(0));
        assertTrue(layout.fillerSlots().contains(46));
        assertTrue(layout.fillerSlots().contains(52));
        assertEquals(List.of(45), layout.slotsFor("PREVIOUS"));
        assertEquals(List.of(47), layout.slotsFor("FILTER"));
        assertEquals(List.of(48), layout.slotsFor("QUICK_BUY"));
        assertEquals(List.of(49), layout.slotsFor("REFRESH"));
        assertEquals(List.of(50), layout.slotsFor("SEARCH"));
        assertEquals(List.of(51), layout.slotsFor("PLAYER_ITEMS"));
        assertEquals(List.of(53), layout.slotsFor("NEXT"));
    }

    @Test
    void customControlSymbolAndFillerMaterialOverrideDefaultsWithoutConflict() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("GUI.BROWSE.FILLER-MATERIAL", "BLACK_STAINED_GLASS_PANE");
        yaml.set("GUI.BROWSE.CONTROLS.FILTER.SYMBOL", "S");
        yaml.set("GUI.BROWSE.CONTROLS.REFRESH.SYMBOL", "G");
        yaml.set("GUI.BROWSE.CONTROLS.SEARCH.SYMBOL", "C");
        yaml.set("GUI.BROWSE.LAYOUT", List.of(
                "IIIIIIIII",
                "IIIIIIIII",
                "IIIIIIIII",
                "XXS GCXXX"
        ));

        MenuGridLayout layout = MenuGridLayout.parse(
                yaml.getConfigurationSection("GUI.BROWSE"),
                AuctionHouseBrowseMenu.CONTROL_SPECS
        );

        assertTrue(layout.isActive());
        assertEquals(36, layout.inventorySize(54));
        assertEquals(Material.BLACK_STAINED_GLASS_PANE, layout.fillerMaterial());
        assertEquals(27, layout.contentSlots().size());
        assertEquals(List.of(29), layout.slotsFor("FILTER"));
        assertEquals(List.of(31), layout.slotsFor("REFRESH"));
        assertEquals(List.of(32), layout.slotsFor("SEARCH"));
        assertEquals(List.of(), layout.slotsFor("QUICK_BUY"));
        assertFalse(layout.fillerSlots().contains(30));
    }

    @Test
    void twoSectionParseInheritsMainButtonSymbolsForMyOrdersLayout() {
        YamlConfiguration orders = new YamlConfiguration();
        orders.set("GUI.MAIN.BUTTONS.FILTER.SYMBOL", "G");
        orders.set("GUI.MY_ORDERS.LAYOUT", List.of(
                "XXXXXXXXX",
                "XIIIIIIIX",
                "PXGXHXMXN"
        ));

        MenuGridLayout layout = MenuGridLayout.parse(
                orders.getConfigurationSection("GUI.MY_ORDERS"),
                orders.getConfigurationSection("GUI.MAIN"),
                OrdersMenuSupport.NAVIGATION_SPECS
        );

        assertTrue(layout.isActive());
        assertEquals(27, layout.inventorySize(54));
        assertEquals(7, layout.contentSlots().size());
        assertEquals(List.of(20), layout.slotsFor("FILTER"));
        assertEquals(List.of(22), layout.slotsFor("SHARD_SHOP"));
        assertEquals(List.of(24), layout.slotsFor("MY_ORDERS"));
    }

    @Test
    void buttonCommandParsesPlayerConsoleAndPlaceholderVariants() {
        assertNull(MenuButtonCommand.parse(null, "Steve"));
        assertNull(MenuButtonCommand.parse("   ", "Steve"));
        assertNull(MenuButtonCommand.parse("[player]   ", "Steve"));

        MenuButtonCommand.ParsedCommand bare = MenuButtonCommand.parse("warp shop", "Steve");
        assertNotNull(bare);
        assertFalse(bare.console());
        assertEquals("warp shop", bare.command());

        MenuButtonCommand.ParsedCommand slashed = MenuButtonCommand.parse("/shop {player}", "Steve");
        assertNotNull(slashed);
        assertFalse(slashed.console());
        assertEquals("shop Steve", slashed.command());

        MenuButtonCommand.ParsedCommand explicitPlayer = MenuButtonCommand.parse("[player] /gui open main", "Steve");
        assertNotNull(explicitPlayer);
        assertFalse(explicitPlayer.console());
        assertEquals("gui open main", explicitPlayer.command());

        MenuButtonCommand.ParsedCommand console = MenuButtonCommand.parse("[console] /dm open shop %player%", "Steve");
        assertNotNull(console);
        assertTrue(console.console());
        assertEquals("dm open shop Steve", console.command());
    }

    @Test
    void bundledConfigsShipLayoutFillerAndCommandKeys() throws Exception {
        YamlConfiguration ah = loadYaml("src/main/resources/auction-house.yml");
        assertEquals("LIGHT_GRAY_STAINED_GLASS_PANE", ah.getString("GUI.BROWSE.FILLER-MATERIAL"));
        assertTrue(ah.isList("GUI.BROWSE.LAYOUT"));
        assertTrue(ah.contains("GUI.BROWSE.CONTROLS.QUICK_BUY.COMMAND"));

        YamlConfiguration orders = loadYaml("src/main/resources/orders.yml");
        assertEquals("LIGHT_GRAY_STAINED_GLASS_PANE", orders.getString("GUI.MAIN.FILLER-MATERIAL"));
        assertTrue(orders.isList("GUI.MAIN.LAYOUT"));
        assertTrue(orders.contains("GUI.MAIN.BUTTONS.SHARD_SHOP.COMMAND"));
        assertTrue(orders.isList("GUI.MY_ORDERS.LAYOUT"));

        YamlConfiguration shop = loadYaml("src/main/resources/shop.yml");
        assertEquals("LIGHT_GRAY_STAINED_GLASS_PANE", shop.getString("QUICK-BUY.FILLER-MATERIAL"));
        assertTrue(shop.isList("QUICK-BUY.LAYOUT"));
        assertTrue(shop.contains("QUICK-BUY.BUTTONS.AUCTION.COMMAND"));
        assertEquals("LIGHT_GRAY_STAINED_GLASS_PANE", shop.getString("YOUR-ITEMS.FILLER-MATERIAL"));
        assertTrue(shop.isList("YOUR-ITEMS.LAYOUT"));
        assertTrue(shop.contains("YOUR-ITEMS.BUTTONS.QUICK-BUY.COMMAND"));

        YamlConfiguration menus = loadYaml("src/main/resources/menus.yml");
        assertEquals("LIGHT_GRAY_STAINED_GLASS_PANE", menus.getString("BOUNTY-BOARD-MENU.FILLER-MATERIAL"));
        assertTrue(menus.isList("BOUNTY-BOARD-MENU.LAYOUT"));
        assertTrue(menus.contains("BOUNTY-BOARD-MENU.RELOAD-BUTTON.COMMAND"));
    }

    private static YamlConfiguration loadYaml(String path) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(Path.of(path).toFile());
        return yaml;
    }
}
