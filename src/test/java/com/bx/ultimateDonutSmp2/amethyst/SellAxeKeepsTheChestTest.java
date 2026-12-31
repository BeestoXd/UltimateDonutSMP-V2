package com.bx.ultimateDonutSmp2.amethyst;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.managers.ShopManager;
import com.bx.ultimateDonutSmp2.models.EconomyReason;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** With RIGHT-CLICK: false the Sell Axe sells by breaking, but the chest itself stays (#565). */
class SellAxeKeepsTheChestTest {

    private final List<String> chat = new ArrayList<>();
    private Server previousServer;
    private Shop shop;
    private Tools tools;
    private AmethystToolsListener listener;

    @BeforeEach
    void setUp() throws Exception {
        previousServer = Bukkit.getServer();
        ItemFactory items = proxy(ItemFactory.class, name -> null);
        setBukkitServer(proxy(Server.class, name -> name.equals("getItemFactory") ? args -> items : null));

        shop = allocate(Shop.class);
        tools = allocate(Tools.class);
        UltimateDonutSmp2 plugin = allocate(UltimateDonutSmp2.class);
        setField(plugin, "shopManager", shop);
        setField(plugin, "currencyManager", allocate(Currency.class));
        setField(plugin, "amethystToolsManager", tools);
        listener = new AmethystToolsListener(plugin);
    }

    @AfterEach
    void tearDown() throws Exception {
        setBukkitServer(previousServer);
    }

    @Test
    void aSaleLeavesTheChestAndShowsWhatItPaidInChatAndAboveTheHotbar() {
        shop.status = ShopManager.SellStatus.SUCCESS;

        BlockBreakEvent event = breakBlock(Material.CHEST);

        assertTrue(event.isCancelled(), "the chest must not break");
        assertEquals(1, shop.sales);
        assertEquals(List.of(250D), List.of(shop.shownAboveHotbar));
        assertEquals(1, chat.size());
    }

    @Test
    void aChestNobodyBuysAnythingFromStaysAsWell() {
        shop.status = ShopManager.SellStatus.NO_SELLABLE_ITEMS;

        assertTrue(breakBlock(Material.BARREL).isCancelled());
        assertEquals(1, shop.sales);
        assertEquals(0D, shop.shownAboveHotbar);
    }

    @Test
    void theCooldownBlocksTheSaleAndNotTheProtection() {
        tools.coolingDown = true;

        assertTrue(breakBlock(Material.TRAPPED_CHEST).isCancelled());
        assertEquals(0, shop.sales);
    }

    @Test
    void otherBlocksStillBreak() {
        assertFalse(breakBlock(Material.OAK_LOG).isCancelled());
        assertEquals(0, shop.sales);
    }

    private BlockBreakEvent breakBlock(Material material) {
        World world = proxy(World.class, name -> name.equals("getName") ? args -> "world" : null);
        Inventory content = proxy(Inventory.class, name -> name.equals("getSize") ? args -> 27 : null);
        Container state = proxy(Container.class, name -> name.equals("getInventory") ? args -> content : null);
        Block block = proxy(Block.class, name -> switch (name) {
            case "getType" -> args -> material;
            case "getState" -> args -> state;
            case "getLocation" -> args -> new Location(world, 1, 64, 1);
            default -> null;
        });
        ItemStack axe = new ItemStack(Material.NETHERITE_AXE);
        PlayerInventory inventory = proxy(PlayerInventory.class,
                name -> name.equals("getItemInMainHand") ? args -> axe : null);
        UUID id = UUID.randomUUID();
        Player player = proxy(Player.class, name -> switch (name) {
            case "getUniqueId" -> args -> id;
            case "getInventory" -> args -> inventory;
            case "getGameMode" -> args -> GameMode.SURVIVAL;
            case "getWorld" -> args -> world;
            case "isOp", "hasPermission" -> args -> true;
            case "sendMessage" -> args -> chat.add(String.valueOf(args[0]));
            default -> null;
        });
        BlockBreakEvent event = new BlockBreakEvent(block, player);
        listener.onBlockBreak(event);
        return event;
    }

    static class Shop extends ShopManager {
        SellStatus status;
        int sales;
        double shownAboveHotbar;

        Shop() {
            super(null);
        }

        @Override
        public SellResult sellInventoryContents(Player player, Inventory inventory, int start, int end,
                                                EconomyReason reason, boolean sendFeedback) {
            sales++;
            return new SellResult(status, status == SellStatus.SUCCESS ? 250D : 0D, Set.of());
        }

        @Override
        public void showSaleAboveHotbar(Player player, double totalPayout) {
            shownAboveHotbar = totalPayout;
        }
    }

    static class Currency extends CurrencyManager {
        Currency() {
            super(null);
        }

        @Override
        public String formatCompactAmount(CurrencyType type, double amount) {
            return String.valueOf(amount);
        }

        @Override
        public String formatMoney(double amount) {
            return String.valueOf(amount);
        }
    }

    static class Tools extends AmethystToolsManager {
        boolean coolingDown;

        Tools() {
            super(null);
        }

        @Override
        public boolean isAmethystTool(ItemStack item) {
            return true;
        }

        @Override
        public boolean hasValidSignature(ItemStack item) {
            return true;
        }

        @Override
        public AmethystToolType getToolType(ItemStack item) {
            return AmethystToolType.SELL_AXE;
        }

        @Override
        public boolean isExpired(ItemStack item) {
            return false;
        }

        @Override
        public boolean ensureIdentity(ItemStack item, UUID defaultOwner, boolean forceNewId) {
            return false;
        }

        @Override
        public boolean isOwnedBy(Player player, ItemStack item) {
            return true;
        }

        @Override
        public boolean isOnCooldown(UUID uuid) {
            return coolingDown;
        }

        @Override
        public void stampCooldown(UUID uuid) {
        }

        @Override
        public ConfigurationSection getToolSection(AmethystToolType type) {
            YamlConfiguration section = new YamlConfiguration();
            section.set("RIGHT-CLICK", false);
            return section;
        }

        @Override
        public boolean isExcludedWorld(String worldName) {
            return false;
        }

        @Override
        public String getMessage(String key) {
            return key;
        }

        @Override
        public String getMessage(String key, String... replacements) {
            return key;
        }

        @Override
        public String getSound(String key) {
            return "";
        }

        @Override
        public String getToolPermission(AmethystToolType type) {
            return "";
        }

        @Override
        public void suppressVisualSync(UUID uuid) {
        }

        @Override
        public void suppressVisualSync(UUID uuid, long durationMs) {
        }

        @Override
        public void spawnAmethystParticles(Location location) {
        }
    }

    private static void setBukkitServer(Server server) throws Exception {
        Field field = Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        field.set(null, server);
    }

    @SuppressWarnings("unchecked")
    private static <T> T allocate(Class<T> type) throws Exception {
        return (T) ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(type, Object.class.getDeclaredConstructor()).newInstance();
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                // The field is in a class above this one.
            }
        }
        throw new NoSuchFieldException(name);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Function<String, Function<Object[], Object>> answers) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) -> {
            Function<Object[], Object> answer = answers.apply(method.getName());
            if (answer != null) {
                return answer.apply(args);
            }
            Class<?> result = method.getReturnType();
            if (method.getName().equals("equals")) {
                return self == args[0];
            }
            if (result == boolean.class) {
                return false;
            }
            return result == int.class ? (Object) 0 : result == long.class ? (Object) 0L
                    : result == float.class ? (Object) 0F : result == double.class ? (Object) 0D : null;
        });
    }
}
