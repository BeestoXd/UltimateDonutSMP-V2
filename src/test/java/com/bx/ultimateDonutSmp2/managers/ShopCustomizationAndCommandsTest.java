package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.menus.ShopMenu;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShopCustomizationAndCommandsTest {

    private Object previousServer;

    /** Items ask the server for their meta and registries, and no other test may have to leave one behind. */
    @BeforeEach
    void installFakeServer() throws Exception {
        ItemFactory items = proxy(ItemFactory.class, Map.of());
        Field server = serverField();
        previousServer = server.get(null);
        // Registry can only be loaded once there is a server, so it is made when somebody asks for it.
        Supplier<Object> registry = () -> proxy(Registry.class, Map.of());
        server.set(null, proxy(Server.class, Map.of("getItemFactory", () -> items, "getRegistry", registry)));
    }

    @AfterEach
    void restoreServer() throws Exception {
        serverField().set(null, previousServer);
    }

    private static Field serverField() throws Exception {
        Field field = Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        return field;
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Map<String, Supplier<Object>> answers) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (self, method, args) -> method.getReturnType() == boolean.class
                        ? (Object) false
                        : answers.getOrDefault(method.getName(), () -> null).get());
    }

    @Test
    void shopMenuResolvesSeparateSizesForHubAndEachCategoryAndLayout() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("""
                CATEGORIES:
                  HUB-SIZE: 45
                END-PAGE:
                  SIZE: 54
                NETHER-PAGE:
                  SIZE: 18
                CUSTOM-PAGE:
                  SIZE: 27
                  LAYOUT:
                    - 'XXXXXXXXX'
                    - 'XIIIIIIIX'
                    - 'XIIIIIIIX'
                    - 'BXXPXCXLN'
                """);

        Method resolveSize = ShopMenu.class.getDeclaredMethod(
                "resolveSize",
                org.bukkit.configuration.file.FileConfiguration.class,
                String.class,
                boolean.class
        );
        resolveSize.setAccessible(true);

        assertEquals(45, resolveSize.invoke(null, config, null, false));
        assertEquals(54, resolveSize.invoke(null, config, "END-PAGE", false));
        assertEquals(18, resolveSize.invoke(null, config, "NETHER-PAGE", false));
        assertEquals(36, resolveSize.invoke(null, config, "CUSTOM-PAGE", false));
    }

    @Test
    void readsSingleAndMultipleCommandsAndParsesConsoleAndPlayerPrefixes() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("""
                ITEM:
                  COMMAND: 'crate key {player} common {amount}'
                  COMMANDS:
                    - '[console] /broadcast {username} bought %amount%'
                    - '[player] /spawn'
                """);

        List<String> commands = ShopManager.readConfiguredCommands(config.getConfigurationSection("ITEM"));
        assertEquals(List.of(
                "crate key {player} common {amount}",
                "[console] /broadcast {username} bought %amount%",
                "[player] /spawn"
        ), commands);

        ShopManager.ParsedShopCommand first = ShopManager.parseShopRewardCommand(commands.get(0), "Alex", 3);
        assertNotNull(first);
        assertFalse(first.runAsPlayer());
        assertEquals("crate key Alex common 3", first.command());

        ShopManager.ParsedShopCommand second = ShopManager.parseShopRewardCommand(commands.get(1), "Alex", 3);
        assertNotNull(second);
        assertFalse(second.runAsPlayer());
        assertEquals("broadcast Alex bought 3", second.command());

        ShopManager.ParsedShopCommand third = ShopManager.parseShopRewardCommand(commands.get(2), "Alex", 3);
        assertNotNull(third);
        assertTrue(third.runAsPlayer());
        assertEquals("spawn", third.command());

        assertNull(ShopManager.parseShopRewardCommand("[player]   ", "Alex", 1));
    }

    @Test
    void managedSpawnerInsideCommandsListSkipsVanillaSpawnerDelivery() {
        ShopManager.ShopItem item = new ShopManager.ShopItem(
                "BLAZE",
                "SHARD-SHOP-PAGE",
                Material.SPAWNER,
                "&eBlaze Spawner",
                List.of(),
                10,
                1250D,
                ShopManager.Currency.SHARD,
                "",
                true,
                "",
                1,
                64,
                1,
                false,
                null,
                -1L,
                List.of(),
                null,
                null,
                2,
                List.of("[console] spawner give %player% BLAZE %amount%", "say thanks {player}")
        );

        assertEquals(2, item.page());
        assertEquals(2, item.commands().size());
        assertFalse(ShopManager.shouldDeliverConfiguredItem(item));
    }

    @Test
    void addShopPageCreatesCategoryAndCustomSizedPageAndRejectsBadSizes() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("""
                CATEGORIES:
                  HUB-TITLE: '&8Shop'
                  HUB-SIZE: 27
                  ORDER: [END]
                  END:
                    ENABLED: true
                    OPENS-PAGE: END-PAGE
                    MATERIAL: END_STONE
                    SLOT: 11
                END-PAGE:
                  TITLE: '&8Shop: The End'
                  SIZE: 27
                  ITEMS: {}
                """);

        ShopManager.ShopEditResult badSize = ShopManager.addShopPageToConfig(
                config, "blocks", 20, null, null, Material.BRICKS, null
        );
        assertFalse(badSize.success());

        ShopManager.ShopEditResult created = ShopManager.addShopPageToConfig(
                config, "blocks", 54, 15, 2, Material.BRICKS, "&6Building Blocks"
        );
        assertTrue(created.success());
        assertEquals("BLOCKS-PAGE", config.getString("CATEGORIES.BLOCKS.OPENS-PAGE"));
        assertEquals("BRICKS", config.getString("CATEGORIES.BLOCKS.MATERIAL"));
        assertEquals("&6Building Blocks", config.getString("CATEGORIES.BLOCKS.DISPLAY-NAME"));
        assertEquals(15, config.getInt("CATEGORIES.BLOCKS.SLOT"));
        assertEquals(2, config.getInt("CATEGORIES.BLOCKS.PAGE"));
        assertEquals(2, config.getInt("CATEGORIES.PAGES"));
        assertEquals(List.of("END", "BLOCKS"), config.getStringList("CATEGORIES.ORDER"));
        assertEquals(54, config.getInt("BLOCKS-PAGE.SIZE"));
        assertEquals(45, config.getInt("BLOCKS-PAGE.RETURN-BUTTON-SLOT"));
        assertTrue(config.isConfigurationSection("BLOCKS-PAGE.ITEMS"));

        ShopManager.ShopEditResult duplicate = ShopManager.addShopPageToConfig(
                config, "blocks", 27, null, null, Material.STONE, null
        );
        assertFalse(duplicate.success());
    }

    @Test
    void setShopGuiSizeUpdatesHubAndCategorySeparatelyAndMovesDefaultBackSlot() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("""
                CATEGORIES:
                  HUB-TITLE: '&8Shop'
                  HUB-SIZE: 27
                  END:
                    ENABLED: true
                    OPENS-PAGE: END-PAGE
                    MATERIAL: END_STONE
                    SLOT: 11
                  GEAR:
                    ENABLED: true
                    OPENS-PAGE: GEAR-PAGE
                    MATERIAL: TOTEM_OF_UNDYING
                    SLOT: 13
                END-PAGE:
                  TITLE: '&8Shop: The End'
                  SIZE: 27
                  RETURN-BUTTON-SLOT: 18
                GEAR-PAGE:
                  TITLE: '&8Shop: Gear'
                  SIZE: 27
                  RETURN-BUTTON-SLOT: 26
                """);

        assertTrue(ShopManager.setShopGuiSizeInConfig(config, "hub", 54).success());
        assertEquals(54, config.getInt("CATEGORIES.HUB-SIZE"));
        assertEquals(27, config.getInt("END-PAGE.SIZE"));

        assertTrue(ShopManager.setShopGuiSizeInConfig(config, "END", 45).success());
        assertEquals(45, config.getInt("END-PAGE.SIZE"));
        assertEquals(36, config.getInt("END-PAGE.RETURN-BUTTON-SLOT"));

        assertTrue(ShopManager.setShopGuiSizeInConfig(config, "GEAR", 54).success());
        assertEquals(54, config.getInt("GEAR-PAGE.SIZE"));
        assertEquals(26, config.getInt("GEAR-PAGE.RETURN-BUTTON-SLOT"),
                "a custom back slot should stay where the admin placed it");

        assertFalse(ShopManager.setShopGuiSizeInConfig(config, "END", 15).success());
    }

    @Test
    void writeItemToShopConfigSavesItemDataAutoOverflowsPagesAndSupportsCommands() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("""
                CATEGORIES:
                  HUB-TITLE: '&8Shop'
                  HUB-SIZE: 27
                  TINY:
                    ENABLED: true
                    OPENS-PAGE: TINY-PAGE
                    MATERIAL: DIAMOND
                    SLOT: 13
                TINY-PAGE:
                  TITLE: '&8Tiny'
                  SIZE: 9
                  CURRENCY: MONEY
                  RETURN-BUTTON-SLOT: 0
                  FIRST-PAGE-SLOT: 1
                  PREVIOUS-PAGE-SLOT: 2
                  PAGE-INFO-SLOT: 4
                  NEXT-PAGE-SLOT: 6
                  LAST-PAGE-SLOT: 7
                  ITEMS:
                    EXISTING_1:
                      MATERIAL: STONE
                      SLOT: 3
                      UNIT-PRICE: 10
                    EXISTING_2:
                      MATERIAL: DIRT
                      SLOT: 5
                      UNIT-PRICE: 10
                """);

        // Slot 8 is the last open content slot on page 1; the second add must overflow onto page 2.
        ItemStack firstItem = new ItemStack(Material.DIAMOND, 1);
        ShopManager.ShopEditResult first = ShopManager.writeItemToShopConfig(
                config, "TINY", firstItem, "BASE64_PAYLOAD_1", 250D, null, null, null
        );
        assertTrue(first.success());
        assertEquals(8, config.getInt("TINY-PAGE.ITEMS.DIAMOND.SLOT"));
        assertEquals("BASE64_PAYLOAD_1", config.getString("TINY-PAGE.ITEMS.DIAMOND.ITEM-DATA"));
        assertEquals("MONEY", config.getString("TINY-PAGE.ITEMS.DIAMOND.CURRENCY"));

        ItemStack secondItem = new ItemStack(Material.DIAMOND, 1);
        ShopManager.ShopEditResult second = ShopManager.writeItemToShopConfig(
                config, "TINY", secondItem, "BASE64_PAYLOAD_2", 500D, null, null, ShopManager.Currency.SHARD
        );
        assertTrue(second.success());
        assertEquals(2, config.getInt("TINY-PAGE.ITEMS.DIAMOND_2.PAGE"));
        assertEquals(3, config.getInt("TINY-PAGE.ITEMS.DIAMOND_2.SLOT"));
        assertEquals(2, config.getInt("TINY-PAGE.PAGES"));
        assertEquals("SHARD", config.getString("TINY-PAGE.ITEMS.DIAMOND_2.CURRENCY"));

        // Attaching commands promotes single COMMAND to COMMANDS list on the second command.
        assertTrue(ShopManager.addCommandToItemInConfig(config, "tiny", "diamond", "give {player} diamond 1").success());
        assertEquals("give {player} diamond 1", config.getString("TINY-PAGE.ITEMS.DIAMOND.COMMAND"));

        assertTrue(ShopManager.addCommandToItemInConfig(config, "tiny", "diamond", "[player] say bought!").success());
        assertNull(config.getString("TINY-PAGE.ITEMS.DIAMOND.COMMAND"));
        assertEquals(
                List.of("give {player} diamond 1", "[player] say bought!"),
                config.getStringList("TINY-PAGE.ITEMS.DIAMOND.COMMANDS")
        );

        assertFalse(ShopManager.writeItemToShopConfig(
                config, "TINY", firstItem, "PAYLOAD", 10D, 99, 1, null
        ).success());
        assertFalse(ShopManager.writeItemToShopConfig(
                config, "NO_SUCH_CATEGORY", firstItem, "PAYLOAD", 10D, null, null, null
        ).success());
    }
}
