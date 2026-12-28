package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.ConfigManager;
import com.bx.ultimateDonutSmp2.managers.ShopManager;
import com.bx.ultimateDonutSmp2.models.EconomyReason;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SellMenuTest {

    private Object previousServer;

    @BeforeEach
    void installFakeServer() throws Exception {
        Field serverField = Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        previousServer = serverField.get(null);

        ItemFactory itemFactory = (ItemFactory) Proxy.newProxyInstance(
                ItemFactory.class.getClassLoader(),
                new Class<?>[]{ItemFactory.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "equals" -> Objects.equals(args[0], args[1]);
                    case "isApplicable" -> true;
                    default -> null;
                }
        );

        Object[] registryHolder = new Object[1];
        Server fakeServer = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getItemFactory" -> itemFactory;
                    case "getRegistry" -> {
                        if (registryHolder[0] == null) {
                            Class<?> registryClass = Class.forName("org.bukkit.Registry");
                            registryHolder[0] = Proxy.newProxyInstance(
                                    registryClass.getClassLoader(),
                                    new Class<?>[]{registryClass},
                                    (rProxy, rMethod, rArgs) -> null
                            );
                        }
                        yield registryHolder[0];
                    }
                    case "createInventory" -> null;
                    default -> null;
                }
        );
        serverField.set(null, fakeServer);
    }

    @AfterEach
    void restoreServer() throws Exception {
        Field serverField = Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(null, previousServer);
    }

    @Test
    void theSellButtonSlotAlsoBoundsTheSellableGrid() {
        assertEquals(53, SellMenu.clampSellButtonSlot(53));
        assertEquals(
                45,
                SellMenu.clampSellButtonSlot(45),
                "moving the button up must shrink the grid rather than leave a hole in it"
        );
    }

    @Test
    void anOutOfRangeSlotFallsBackToTheLastSlot() {
        assertEquals(53, SellMenu.clampSellButtonSlot(54), "slot 54 is past the end of a 54-slot menu");
        assertEquals(53, SellMenu.clampSellButtonSlot(-1));
        assertEquals(
                53,
                SellMenu.clampSellButtonSlot(0),
                "slot 0 would leave no sellable slots at all"
        );
    }

    @Test
    void modeParsingDefaultsToConfirmAndAcceptsAutoCaseInsensitively() {
        assertEquals(SellMenu.SellMode.CONFIRM, SellMenu.SellMode.parse(null));
        assertEquals(SellMenu.SellMode.CONFIRM, SellMenu.SellMode.parse(""));
        assertEquals(SellMenu.SellMode.CONFIRM, SellMenu.SellMode.parse("confirm"));
        assertEquals(SellMenu.SellMode.CONFIRM, SellMenu.SellMode.parse("CONFIRM"));
        assertEquals(SellMenu.SellMode.CONFIRM, SellMenu.SellMode.parse("unknown"));
        assertEquals(SellMenu.SellMode.AUTO, SellMenu.SellMode.parse("auto"));
        assertEquals(SellMenu.SellMode.AUTO, SellMenu.SellMode.parse("  AUTO "));
    }

    @Test
    void shippedMenusYmlShipsConfirmModeAsDefault() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.load(Path.of("src/main/resources/menus.yml").toFile());

        assertEquals("confirm", menus.getString("SELL-CHEST-MENU.MODE"));
        assertNull(menus.get("SELL-CHEST-MENU.AUTO-SELL"), "AUTO-SELL is not used");
        assertTrue(menus.contains("SELL-CHEST-MENU.SELL-NOW-BUTTON"), "confirm mode still uses the sell button");

        String wiki = Files.readString(Path.of("docs/wiki/Config-menus.yml.md"));
        assertTrue(wiki.contains("`SELL-CHEST-MENU.MODE`"));
        assertTrue(wiki.contains("`SELL-CHEST-MENU.SELL-ON-CLOSE`"));
    }

    @Test
    void sellOnCloseShipsOffSoClosingStillHandsItemsBack() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.load(Path.of("src/main/resources/menus.yml").toFile());

        assertTrue(menus.contains("SELL-CHEST-MENU.SELL-ON-CLOSE"), "owners need the switch to be visible in menus.yml");
        assertFalse(menus.getBoolean("SELL-CHEST-MENU.SELL-ON-CLOSE"));
    }

    @Test
    void shippedSellButtonShowsTheRunningTotal() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.load(Path.of("src/main/resources/menus.yml").toFile());

        String title = menus.getString("SELL-CHEST-MENU.SELL-NOW-BUTTON.TITLE", "");
        assertTrue(
                title.contains("{worth}"),
                "the player has to see the price before agreeing to it, so the label carries the total"
        );
        assertEquals(53, menus.getInt("SELL-CHEST-MENU.SELL-NOW-BUTTON.SLOT"));
    }

    @Test
    void autoModeOpensAll54SlotsWithoutASellButtonAndAllowsSlot53Interactions() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.set("SELL-CHEST-MENU.MODE", "auto");
        menus.set("SELL-CHEST-MENU.SELL-NOW-BUTTON.SLOT", 53);

        StubShopManager shop = StubShopManager.create();
        UltimateDonutSmp2 plugin = createPlugin(menus, shop);
        SellMenu menu = new SellMenu(plugin);
        FakeInventory inv = new FakeInventory(54, menu);
        menu.inventory = inv.proxy();

        FakePlayer player = new FakePlayer(inv.proxy());
        menu.build(player.proxy());

        assertEquals(SellMenu.SellMode.AUTO, menu.getMode());
        assertEquals(54, menu.getSellableSlotCount());
        assertNull(inv.slots[53], "auto mode must not place the green glass pane in slot 53");

        InventoryView view = fakeView(inv.proxy(), player.playerInventoryProxy(), player.proxy());
        InventoryDragEvent drag = new InventoryDragEvent(
                view,
                null,
                new ItemStack(Material.DIAMOND, 2),
                false,
                Map.of(52, new ItemStack(Material.DIAMOND, 1), 53, new ItemStack(Material.DIAMOND, 1))
        );
        menu.handleInventoryDrag(drag);
        assertFalse(drag.isCancelled(), "dragging onto slot 53 must be allowed in auto mode");

        InventoryClickEvent click = new InventoryClickEvent(
                view, InventoryType.SlotType.CONTAINER, 53, ClickType.LEFT, InventoryAction.PLACE_ALL
        );
        menu.handleInventoryClick(click);
        assertFalse(click.isCancelled(), "clicking slot 53 must be allowed in auto mode");
    }

    @Test
    void confirmModeKeepsSlot53ProtectedFromDrags() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.set("SELL-CHEST-MENU.MODE", "confirm");
        menus.set("SELL-CHEST-MENU.SELL-NOW-BUTTON.SLOT", 53);

        StubShopManager shop = StubShopManager.create();
        UltimateDonutSmp2 plugin = createPlugin(menus, shop);
        SellMenu menu = new SellMenu(plugin);
        FakeInventory inv = new FakeInventory(54, menu);
        menu.inventory = inv.proxy();

        FakePlayer player = new FakePlayer(inv.proxy());
        assertEquals(SellMenu.SellMode.CONFIRM, menu.getMode());
        assertEquals(53, menu.getSellableSlotCount());

        InventoryView view = fakeView(inv.proxy(), player.playerInventoryProxy(), player.proxy());
        InventoryDragEvent drag = new InventoryDragEvent(
                view,
                null,
                new ItemStack(Material.DIAMOND, 2),
                false,
                Map.of(52, new ItemStack(Material.DIAMOND, 1), 53, new ItemStack(Material.DIAMOND, 1))
        );
        menu.handleInventoryDrag(drag);
        assertTrue(drag.isCancelled(), "confirm mode must block dragging over the sell button slot");
    }

    @Test
    void autoModeSellsSellableItemsImmediatelyAndKeepsUnsellableItemsSafeUntilClose() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.set("SELL-CHEST-MENU.MODE", "auto");

        StubShopManager shop = StubShopManager.create();
        shop.sellableMaterials = Set.of(Material.DIAMOND);
        UltimateDonutSmp2 plugin = createPlugin(menus, shop);
        SellMenu menu = new SellMenu(plugin);
        FakeInventory inv = new FakeInventory(54, menu);
        menu.inventory = inv.proxy();
        FakePlayer player = new FakePlayer(inv.proxy());
        menu.build(player.proxy());

        // Drop a sellable diamond into slot 53: auto-sell clears it and pays out.
        inv.slots[53] = new ItemStack(Material.DIAMOND, 8);
        menu.processAutoSell(player.proxy());

        assertEquals(1, shop.sellCalls.get());
        assertEquals(54, shop.lastEndExclusive);
        assertNull(inv.slots[53], "sellable item in slot 53 should be consumed by auto-sell");
        assertEquals(0, player.messages.size());
        assertTrue(player.updateInventoryCalls.get() >= 1);

        // Drop an unsellable bedrock into slot 0: stays safely in the grid and notifies once.
        inv.slots[0] = new ItemStack(Material.BEDROCK, 1);
        menu.processAutoSell(player.proxy());

        assertNotNull(inv.slots[0], "unsellable item must remain safely in the grid");
        assertEquals(1, player.messages.size(), "should notify once with WORTH.NOTHING-TO-SELL");

        // Another tick without adding anything new (e.g. player clicks own inventory): no repeat spam.
        menu.processAutoSell(player.proxy());
        assertEquals(1, player.messages.size(), "unchanged unsellable item must not repeat the message");

        // Closing the menu hands the unsellable item back to the player's inventory.
        menu.onClose(player.proxy());
        assertNull(inv.slots[0]);
        assertEquals(1, player.returnedItems.size());
        assertEquals(Material.BEDROCK, player.returnedItems.getFirst().getType());
    }

    @Test
    void autoModeSellsPendingItemsOnCloseBeforeReturningUnsellableOnes() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.set("SELL-CHEST-MENU.MODE", "auto");
        menus.set("SELL-CHEST-MENU.SELL-ON-CLOSE", false);

        StubShopManager shop = StubShopManager.create();
        shop.sellableMaterials = Set.of(Material.EMERALD);
        UltimateDonutSmp2 plugin = createPlugin(menus, shop);
        SellMenu menu = new SellMenu(plugin);
        FakeInventory inv = new FakeInventory(54, menu);
        menu.inventory = inv.proxy();
        FakePlayer player = new FakePlayer(inv.proxy());
        menu.build(player.proxy());

        // Placed on the closing tick before the 1-tick auto-sell ran.
        inv.slots[0] = new ItemStack(Material.EMERALD, 4);
        inv.slots[1] = new ItemStack(Material.BARRIER, 1);
        menu.onClose(player.proxy());

        assertEquals(1, shop.sellCalls.get());
        assertNull(inv.slots[0]);
        assertNull(inv.slots[1]);
        assertEquals(1, player.returnedItems.size());
        assertEquals(Material.BARRIER, player.returnedItems.getFirst().getType());
    }

    @Test
    void autoModePromptsBeforeSellingFilledShulkersAndKeepsThemOutOfTheImmediateSale() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.set("SELL-CHEST-MENU.MODE", "auto");

        ItemStack fakeShulker = new ItemStack(Material.SHULKER_BOX, 1);
        StubShopManager shop = StubShopManager.create();
        shop.sellableMaterials = Set.of(Material.DIAMOND);
        shop.promptedShulkers = List.of(fakeShulker);

        UltimateDonutSmp2 plugin = createPlugin(menus, shop);
        List<List<ItemStack>> promptedCalls = new ArrayList<>();
        SellMenu menu = new SellMenu(plugin) {
            @Override
            void openShulkerConfirm(Player player, List<ItemStack> boxes) {
                promptedCalls.add(boxes);
                onClose(player);
            }
        };
        FakeInventory inv = new FakeInventory(54, menu);
        menu.inventory = inv.proxy();
        FakePlayer player = new FakePlayer(inv.proxy());
        menu.build(player.proxy());

        inv.slots[0] = fakeShulker;
        inv.slots[1] = new ItemStack(Material.DIAMOND, 3);
        menu.processAutoSell(player.proxy());

        assertEquals(1, shop.sellCalls.get(), "other sellable items sell once; onClose must not double-sell");
        assertNull(inv.slots[1], "regular diamond still sells immediately");
        assertEquals(1, promptedCalls.size(), "filled shulker triggers the shulker confirmation menu");
        assertEquals(1, promptedCalls.getFirst().size());
        assertEquals(Material.SHULKER_BOX, promptedCalls.getFirst().getFirst().getType());
        assertEquals(1, player.returnedItems.size(), "shulker is returned to player inventory while the prompt is open");
        assertEquals(Material.SHULKER_BOX, player.returnedItems.getFirst().getType());
    }

    @Test
    void hasAddedOrChangedItemIgnoresRemovalsAndPartialPickups() {
        ItemStack[] empty = new ItemStack[54];
        ItemStack[] withBedrock = new ItemStack[54];
        withBedrock[0] = new ItemStack(Material.BEDROCK, 4);

        assertFalse(SellMenu.hasAddedOrChangedItem(empty, empty));
        assertTrue(SellMenu.hasAddedOrChangedItem(empty, withBedrock));
        assertFalse(SellMenu.hasAddedOrChangedItem(withBedrock, withBedrock));
        assertFalse(SellMenu.hasAddedOrChangedItem(withBedrock, empty));

        ItemStack[] halfRemoved = new ItemStack[54];
        halfRemoved[0] = new ItemStack(Material.BEDROCK, 2);
        assertFalse(SellMenu.hasAddedOrChangedItem(withBedrock, halfRemoved));

        ItemStack[] addedMore = new ItemStack[54];
        addedMore[0] = new ItemStack(Material.BEDROCK, 6);
        assertTrue(SellMenu.hasAddedOrChangedItem(withBedrock, addedMore));
    }

    private static UltimateDonutSmp2 createPlugin(YamlConfiguration menusConfig, ShopManager shopManager) throws Exception {
        Constructor<Object> objectConstructor = Object.class.getConstructor();
        sun.reflect.ReflectionFactory rf = sun.reflect.ReflectionFactory.getReflectionFactory();
        UltimateDonutSmp2 plugin = (UltimateDonutSmp2) rf
                .newConstructorForSerialization(UltimateDonutSmp2.class, objectConstructor)
                .newInstance();

        ConfigManager configManager = new ConfigManager(plugin);
        setField(configManager, "menus", menusConfig);
        setField(configManager, "config", new YamlConfiguration());
        setField(plugin, "configManager", configManager);
        setField(plugin, "shopManager", shopManager);

        // Stub scheduler that safely ignores delayed runnables in unit tests (plugin.isEnabled() is false).
        com.bx.ultimateDonutSmp2.utils.SpigotScheduler scheduler =
                (com.bx.ultimateDonutSmp2.utils.SpigotScheduler) rf
                        .newConstructorForSerialization(com.bx.ultimateDonutSmp2.utils.SpigotScheduler.class, objectConstructor)
                        .newInstance();
        setField(scheduler, "plugin", plugin);
        setField(plugin, "SpigotScheduler", scheduler);
        return plugin;
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Class<?> current = target.getClass();
        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static final class StubShopManager extends ShopManager {
        Set<Material> sellableMaterials;
        List<ItemStack> promptedShulkers;
        AtomicInteger sellCalls;
        int lastEndExclusive;

        StubShopManager() {
            super(null);
        }

        static StubShopManager create() throws Exception {
            Constructor<Object> objectConstructor = Object.class.getConstructor();
            sun.reflect.ReflectionFactory rf = sun.reflect.ReflectionFactory.getReflectionFactory();
            StubShopManager stub = (StubShopManager) rf
                    .newConstructorForSerialization(StubShopManager.class, objectConstructor)
                    .newInstance();
            stub.sellableMaterials = Set.of();
            stub.promptedShulkers = List.of();
            stub.sellCalls = new AtomicInteger();
            stub.lastEndExclusive = -1;
            return stub;
        }

        @Override
        public double previewSellWorth(Player player, Inventory inventory, int startInclusive, int endExclusive) {
            double total = 0D;
            for (int slot = startInclusive; slot < endExclusive; slot++) {
                ItemStack item = inventory.getItem(slot);
                if (item != null && sellableMaterials.contains(item.getType())) {
                    total += item.getAmount() * 10D;
                }
            }
            return total;
        }

        @Override
        public List<ItemStack> shulkersToAskAbout(Player player, ItemStack[] stacks) {
            return promptedShulkers;
        }

        @Override
        public SellResult sellInventoryContents(
                Player player,
                Inventory inventory,
                int startInclusive,
                int endExclusive,
                Predicate<ItemStack> takes,
                EconomyReason reason,
                boolean sendFeedback
        ) {
            sellCalls.incrementAndGet();
            lastEndExclusive = endExclusive;
            double total = 0D;
            for (int slot = startInclusive; slot < endExclusive; slot++) {
                ItemStack item = inventory.getItem(slot);
                if (item != null && takes.test(item) && sellableMaterials.contains(item.getType())) {
                    total += item.getAmount() * 10D;
                    inventory.setItem(slot, null);
                }
            }
            return total > 0D
                    ? new SellResult(SellStatus.SUCCESS, total, Set.of())
                    : new SellResult(SellStatus.NO_SELLABLE_ITEMS, 0D, Set.of());
        }
    }

    private static final class FakeInventory {
        final ItemStack[] slots;
        final Object holder;
        private final Inventory proxy;

        FakeInventory(int size, Object holder) {
            this.slots = new ItemStack[size];
            this.holder = holder;
            this.proxy = (Inventory) Proxy.newProxyInstance(
                    Inventory.class.getClassLoader(),
                    new Class<?>[]{Inventory.class},
                    (p, method, args) -> switch (method.getName()) {
                        case "getSize" -> slots.length;
                        case "getItem" -> slots[(int) args[0]];
                        case "setItem" -> {
                            slots[(int) args[0]] = (ItemStack) args[1];
                            yield null;
                        }
                        case "clear" -> {
                            java.util.Arrays.fill(slots, null);
                            yield null;
                        }
                        case "getHolder" -> holder;
                        case "equals" -> p == args[0];
                        case "hashCode" -> System.identityHashCode(p);
                        default -> null;
                    }
            );
        }

        Inventory proxy() {
            return proxy;
        }
    }

    private static final class FakePlayer {
        final UUID uuid = UUID.randomUUID();
        final List<String> messages = new ArrayList<>();
        final List<ItemStack> returnedItems = new ArrayList<>();
        final AtomicInteger updateInventoryCalls = new AtomicInteger();
        final AtomicBoolean online = new AtomicBoolean(true);
        private final PlayerInventory playerInventoryProxy;
        private final Player proxy;

        FakePlayer(Inventory topInventory) {
            this.playerInventoryProxy = (PlayerInventory) Proxy.newProxyInstance(
                    PlayerInventory.class.getClassLoader(),
                    new Class<?>[]{PlayerInventory.class},
                    (p, method, args) -> switch (method.getName()) {
                        case "addItem" -> {
                            for (ItemStack item : (ItemStack[]) args[0]) {
                                returnedItems.add(item);
                            }
                            yield new HashMap<Integer, ItemStack>();
                        }
                        case "getSize" -> 36;
                        case "equals" -> p == args[0];
                        case "hashCode" -> System.identityHashCode(p);
                        default -> null;
                    }
            );
            this.proxy = (Player) Proxy.newProxyInstance(
                    Player.class.getClassLoader(),
                    new Class<?>[]{Player.class},
                    (p, method, args) -> switch (method.getName()) {
                        case "getUniqueId" -> uuid;
                        case "isOnline" -> online.get();
                        case "isDead" -> false;
                        case "getInventory" -> playerInventoryProxy;
                        case "updateInventory" -> {
                            updateInventoryCalls.incrementAndGet();
                            yield null;
                        }
                        case "sendMessage" -> {
                            if (args != null && args.length > 0 && args[0] != null) {
                                messages.add(String.valueOf(args[0]));
                            }
                            yield null;
                        }
                        case "getOpenInventory" -> fakeView(topInventory, playerInventoryProxy, (Player) p);
                        case "equals" -> p == args[0];
                        case "hashCode" -> System.identityHashCode(p);
                        default -> null;
                    }
            );
        }

        Player proxy() {
            return proxy;
        }

        PlayerInventory playerInventoryProxy() {
            return playerInventoryProxy;
        }
    }

    private static InventoryView fakeView(Inventory top, Inventory bottom, Player player) {
        return (InventoryView) Proxy.newProxyInstance(
                InventoryView.class.getClassLoader(),
                new Class<?>[]{InventoryView.class},
                (p, method, args) -> switch (method.getName()) {
                    case "getTopInventory" -> top;
                    case "getBottomInventory" -> bottom;
                    case "getPlayer" -> player;
                    case "getType" -> InventoryType.CHEST;
                    case "getInventory" -> {
                        int raw = (int) args[0];
                        yield raw < top.getSize() ? top : bottom;
                    }
                    case "convertSlot" -> {
                        int raw = (int) args[0];
                        yield raw < top.getSize() ? raw : raw - top.getSize();
                    }
                    default -> null;
                }
        );
    }
}
