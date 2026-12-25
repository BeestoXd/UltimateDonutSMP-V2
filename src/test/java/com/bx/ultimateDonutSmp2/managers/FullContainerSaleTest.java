package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.ItemContents;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Selling a full shulker box used to take the whole slot, so whatever nobody buys was gone with it.
 * A bundle holds its items without a block behind it and goes the same way, which makes it easy to
 * build here.
 */
class FullContainerSaleTest {

    private final YamlConfiguration worth = new YamlConfiguration();
    private Object serverBefore;
    private WorthManager worthManager;

    @BeforeEach
    void setUp() throws Exception {
        Field server = Bukkit.class.getDeclaredField("server");
        server.setAccessible(true);
        serverBefore = server.get(null);
        server.set(null, server());

        worth.set("PRICES.BLOCKS.DIRT", 2D);
        worth.set("PRICES.BLOCKS.BUNDLE", 5D);
        worth.set("UNSELLABLE-ITEMS", List.of("SPAWNER"));
        worthManager = new WorthManager(plugin());
    }

    @AfterEach
    void tearDown() throws Exception {
        Field server = Bukkit.class.getDeclaredField("server");
        server.setAccessible(true);
        server.set(null, serverBefore);
    }

    @Test
    void whatNobodyBuysStaysInTheBoxAndTheBoxStaysToo() {
        WorthManager.Sale sale = worthManager.resolveSale(
                bundle(new ItemStack(Material.DIRT, 10), new ItemStack(Material.SPAWNER, 3)), true);

        assertEquals(20D, paid(sale), "only the dirt is paid for");
        ItemStack[] left = ItemContents.of(sale.left());
        assertEquals(1, left.length);
        assertEquals(Material.SPAWNER, left[0].getType());
        assertEquals(3, left[0].getAmount());
    }

    @Test
    void aBoxWithNothingAnybodyBuysIsNotSold() {
        ItemStack full = bundle(new ItemStack(Material.SPAWNER, 3));
        WorthManager.Sale sale = worthManager.resolveSale(full, true);

        assertTrue(sale.entries().isEmpty());
        assertSame(full, sale.left());
        assertFalse(worthManager.resolveWorth(full).sellable());
    }

    @Test
    void theEmptiedBoxComesBackIfTheServerWantsThat() {
        worth.set("CONTAINER.RETURN-EMPTY-CONTAINER", true);
        ItemStack full = bundle(new ItemStack(Material.DIRT, 10));
        WorthManager.Sale sale = worthManager.resolveSale(full, true);

        assertEquals(20D, paid(sale));
        assertEquals(Material.BUNDLE, sale.left().getType());
        assertFalse(ItemContents.hasAny(sale.left()));
        assertEquals(20D, worthManager.resolveWorth(full).totalWorth(), "the price tag says what is paid");
        assertEquals(5D, paid(worthManager.resolveSale(bundle(), true)), "an empty one is still for sale");
    }

    @Test
    void otherwiseTheEmptiedBoxIsSoldAsWell() {
        WorthManager.Sale sale = worthManager.resolveSale(bundle(new ItemStack(Material.DIRT, 10)), true);

        assertEquals(25D, paid(sale));
        assertNull(sale.left());
    }

    @Test
    void aBoxThatNobodyPaysForIsNotTakenEither() {
        worth.set("CONTAINER.INCLUDE-CONTAINER-BASE-PRICE", false);
        WorthManager.Sale sale = worthManager.resolveSale(bundle(new ItemStack(Material.DIRT, 10)), true);

        assertEquals(20D, paid(sale));
        assertEquals(Material.BUNDLE, sale.left().getType());
    }

    @Test
    void playersWhoKeepTheirBoxesClosedKeepThem() {
        ItemStack full = bundle(new ItemStack(Material.DIRT, 10));

        assertSame(full, worthManager.resolveSale(full, false).left());
    }

    private static double paid(WorthManager.Sale sale) {
        return sale.entries().stream().mapToDouble(WorthManager.SellWorthEntry::totalWorth).sum();
    }

    private static ItemStack bundle(ItemStack... contents) {
        return ItemContents.with(new ItemStack(Material.BUNDLE), contents);
    }

    private UltimateDonutSmp2 plugin() throws Exception {
        UltimateDonutSmp2 plugin = (UltimateDonutSmp2) sun.reflect.ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(UltimateDonutSmp2.class, Object.class.getConstructor())
                .newInstance();
        ConfigManager configManager = new ConfigManager(plugin);
        set(ConfigManager.class, configManager, "worth", worth);
        set(UltimateDonutSmp2.class, plugin, "configManager", configManager);
        set(org.bukkit.plugin.java.JavaPlugin.class, plugin, "description",
                new org.bukkit.plugin.PluginDescriptionFile(
                        "UltimateDonutSmp2", "1.0", "com.bx.ultimateDonutSmp2.UltimateDonutSmp2"));
        return plugin;
    }

    private static void set(Class<?> owner, Object target, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Server server() {
        ItemFactory items = proxy(ItemFactory.class, (proxy, method, args) -> switch (method.getName()) {
            case "getItemMeta" -> args[0] == Material.BUNDLE ? bundleMeta(List.of()) : plainMeta();
            case "isApplicable" -> true;
            case "asMetaFor" -> args[0];
            case "equals" -> args.length == 2 ? args[0] == args[1] : proxy == args[0];
            default -> nothing(method);
        });
        Object[] registry = new Object[1];
        return proxy(Server.class, (proxy, method, args) -> switch (method.getName()) {
            case "getItemFactory" -> items;
            case "getRegistry" -> {
                // Material.isAir() asks for the block registry, which needs a server to be built.
                if (registry[0] == null) {
                    registry[0] = proxy(Class.forName("org.bukkit.Registry"),
                            (self, asked, values) -> nothing(asked));
                }
                yield registry[0];
            }
            default -> nothing(method);
        });
    }

    private static ItemMeta plainMeta() {
        return proxy(ItemMeta.class, (proxy, method, args) -> switch (method.getName()) {
            case "clone" -> proxy;
            case "equals" -> proxy == args[0];
            case "getEnchants" -> java.util.Map.of();
            default -> nothing(method);
        });
    }

    private static BundleMeta bundleMeta(List<ItemStack> contents) {
        Object[] items = {contents};
        return proxy(BundleMeta.class, (proxy, method, args) -> switch (method.getName()) {
            case "getItems" -> items[0];
            case "setItems" -> {
                items[0] = List.copyOf((List<?>) args[0]);
                yield null;
            }
            case "clone" -> bundleMeta(castItems(items[0]));
            case "getAsString" -> Arrays.toString(castItems(items[0]).stream().map(ItemStack::getType).toArray());
            case "getEnchants" -> java.util.Map.of();
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            default -> nothing(method);
        });
    }

    @SuppressWarnings("unchecked")
    private static List<ItemStack> castItems(Object items) {
        return (List<ItemStack>) items;
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<?> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }

    private static Object nothing(Method method) {
        Class<?> type = method.getReturnType();
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        return type == double.class ? (Object) 0D : type == float.class ? (Object) 0F : type == long.class ? (Object) 0L : null;
    }
}
