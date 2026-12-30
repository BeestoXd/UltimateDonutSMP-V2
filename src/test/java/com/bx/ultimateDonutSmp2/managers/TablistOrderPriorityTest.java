package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.admin.DonutRankSetup;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TablistOrderPriorityTest {

    @Test
    void donutRankWeightsOrderPlusPlusPlusAbovePlusPlusAbovePlusAboveDefault() {
        int plus1 = DonutRankSetup.rank("donutplus").weight();
        int plus2 = DonutRankSetup.rank("donutplusplus").weight();
        int plus3 = DonutRankSetup.rank("donutplusplusplus").weight();

        int orderDefault = TablistManager.computeTablistOrder(OptionalInt.empty(), OptionalInt.empty(), 0);
        int orderPlus1 = TablistManager.computeTablistOrder(OptionalInt.empty(), OptionalInt.empty(), plus1);
        int orderPlus2 = TablistManager.computeTablistOrder(OptionalInt.empty(), OptionalInt.empty(), plus2);
        int orderPlus3 = TablistManager.computeTablistOrder(OptionalInt.empty(), OptionalInt.empty(), plus3);

        assertEquals(0, orderDefault);
        assertEquals(10, orderPlus1);
        assertEquals(20, orderPlus2);
        assertEquals(30, orderPlus3);
        assertTrue(orderPlus3 > orderPlus2 && orderPlus2 > orderPlus1 && orderPlus1 > orderDefault);
    }

    @Test
    void customPositiveLuckPermsWeightsTakePrecedenceOverBuiltInFallback() {
        assertEquals(100, TablistManager.computeTablistOrder(OptionalInt.of(100), OptionalInt.of(0), 30));
        assertEquals(5, TablistManager.computeTablistOrder(OptionalInt.of(5), OptionalInt.empty(), 10));
        assertEquals(20, TablistManager.computeTablistOrder(OptionalInt.of(0), OptionalInt.empty(), 20));
        assertEquals(0, TablistManager.computeTablistOrder(OptionalInt.of(-10), OptionalInt.empty(), 0));
        assertEquals(10, TablistManager.computeTablistOrder(OptionalInt.empty(), OptionalInt.of(1), 10));
    }

    @Test
    void weightNodeKeysParseIntegersCaseInsensitively() {
        assertEquals(OptionalInt.of(30), TablistManager.parseWeightNodeKey("weight.30"));
        assertEquals(OptionalInt.of(100), TablistManager.parseWeightNodeKey("WEIGHT.100"));
        assertEquals(OptionalInt.empty(), TablistManager.parseWeightNodeKey("weight."));
        assertEquals(OptionalInt.empty(), TablistManager.parseWeightNodeKey("weight.abc"));
        assertEquals(OptionalInt.empty(), TablistManager.parseWeightNodeKey("group.donutplus"));
    }

    @Test
    void updateTablistOrderAppliesRankOrderAndResetsWhenSortingDisabled() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("TABLIST.ENABLED", true);
        config.set("TABLIST.SORT-BY-LUCKPERMS-WEIGHT", true);

        TablistManager manager = createManager(config);
        AtomicInteger plus1Order = new AtomicInteger(0);
        AtomicInteger plus2Order = new AtomicInteger(0);
        AtomicInteger plus3Order = new AtomicInteger(0);
        AtomicInteger defaultOrder = new AtomicInteger(0);

        Player defaultPlayer = stubPlayer("Alex", Set.of(), defaultOrder);
        Player plus1Player = stubPlayer("Charlie", Set.of("ultimatedonutsmp2.donutplus"), plus1Order);
        Player plus2Player = stubPlayer("Bob", Set.of("ultimatedonutsmp2.donutplusplus"), plus2Order);
        Player plus3Player = stubPlayer("Zoe", Set.of("ultimatedonutsmp2.donutplusplusplus"), plus3Order);

        manager.updateTablistOrder(defaultPlayer);
        manager.updateTablistOrder(plus1Player);
        manager.updateTablistOrder(plus2Player);
        manager.updateTablistOrder(plus3Player);

        assertEquals(0, defaultOrder.get());
        assertEquals(10, plus1Order.get());
        assertEquals(20, plus2Order.get());
        assertEquals(30, plus3Order.get());

        // Switching SORT-BY-LUCKPERMS-WEIGHT off resets previously applied orders back to 0.
        config.set("TABLIST.SORT-BY-LUCKPERMS-WEIGHT", false);
        manager.updateTablistOrder(plus3Player);
        assertEquals(0, plus3Order.get());
    }

    @Test
    void wildcardOrOpDoesNotFalselyAssignDonutPlusPlusPlusOrder() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("TABLIST.ENABLED", true);
        config.set("TABLIST.SORT-BY-LUCKPERMS-WEIGHT", true);

        TablistManager manager = createManager(config);
        AtomicInteger opOrder = new AtomicInteger(0);
        Player opPlayer = stubPlayer("Operator", Set.of("*"), opOrder, true);

        manager.updateTablistOrder(opPlayer);
        assertEquals(0, opOrder.get());
    }

    private static TablistManager createManager(YamlConfiguration config) throws Exception {
        UltimateDonutSmp2 plugin = allocate(UltimateDonutSmp2.class);
        ConfigManager configManager = new ConfigManager(plugin);
        setField(ConfigManager.class, configManager, "config", config);
        setField(UltimateDonutSmp2.class, plugin, "configManager", configManager);

        FeatureManager featureManager = allocate(FeatureManager.class);
        setField(FeatureManager.class, featureManager, "plugin", plugin);
        setField(FeatureManager.class, featureManager, "featureCache", new java.util.concurrent.ConcurrentHashMap<>());
        setField(UltimateDonutSmp2.class, plugin, "featureManager", featureManager);

        return new TablistManager(plugin);
    }

    private static Player stubPlayer(String name, Set<String> grantedNodes, AtomicInteger orderHolder) {
        return stubPlayer(name, grantedNodes, orderHolder, false);
    }

    private static Player stubPlayer(String name, Set<String> grantedNodes, AtomicInteger orderHolder, boolean op) {
        UUID id = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "isOnline" -> true;
                    case "isOp" -> op;
                    case "getEffectivePermissions" -> grantedNodes.stream()
                            .map(node -> new PermissionAttachmentInfo((Player) proxy, node, null, true))
                            .collect(java.util.stream.Collectors.toSet());
                    case "hasPermission" -> {
                        if (op) {
                            yield true;
                        }
                        if (args != null && args.length == 1 && args[0] instanceof String perm) {
                            yield grantedNodes.stream().anyMatch(n -> n.equalsIgnoreCase(perm) || n.equals("*"));
                        }
                        yield false;
                    }
                    case "getPlayerListOrder" -> orderHolder.get();
                    case "setPlayerListOrder" -> {
                        int next = (Integer) args[0];
                        if (next < 0) {
                            throw new IllegalArgumentException("order cannot be negative");
                        }
                        orderHolder.set(next);
                        yield null;
                    }
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> "StubPlayer(" + name + ")";
                    default -> defaultReturn(method.getReturnType());
                }
        );
    }

    private static Object defaultReturn(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0D;
        if (type == float.class) return 0.0F;
        return null;
    }

    @SuppressWarnings("unchecked")
    private static <T> T allocate(Class<T> type) throws Exception {
        Constructor<Object> objectConstructor = Object.class.getConstructor();
        Constructor<?> constructor = ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(type, objectConstructor);
        return (T) constructor.newInstance();
    }

    private static void setField(Class<?> owner, Object instance, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(instance, value);
    }
}
