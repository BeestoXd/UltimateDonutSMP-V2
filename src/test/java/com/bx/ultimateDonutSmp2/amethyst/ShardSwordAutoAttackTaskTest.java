package com.bx.ultimateDonutSmp2.amethyst;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShardSwordAutoAttackTaskTest {

    private Server previousServer;
    private World world;

    @BeforeEach
    void setUp() throws Exception {
        previousServer = Bukkit.getServer();
        ItemFactory items = (ItemFactory) Proxy.newProxyInstance(
                ItemFactory.class.getClassLoader(),
                new Class<?>[]{ItemFactory.class},
                (proxy, method, args) -> null
        );
        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getItemFactory" -> items;
                    case "getName" -> "TestServer";
                    default -> defaultValue(method.getReturnType());
                }
        );
        setBukkitServer(server);
        world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getName" -> "world";
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> defaultValue(method.getReturnType());
                }
        );
    }

    @AfterEach
    void tearDown() throws Exception {
        setBukkitServer(previousServer);
    }

    @Test
    void parsesShardSwordFromSpacedAndUnderscoredNames() {
        assertEquals(AmethystToolType.SHARD_SWORD, AmethystToolType.fromString("Shard Sword"));
        assertEquals(AmethystToolType.SHARD_SWORD, AmethystToolType.fromString("SHARD_SWORD"));
        assertEquals(AmethystToolType.SHARD_SWORD, AmethystToolType.fromString("shard-sword"));
        assertEquals("SHARD-SWORD", AmethystToolType.SHARD_SWORD.getConfigKey());
    }

    @Test
    void selectTargetsIgnoresPlayersTamedPetsSkippedMobsAndOutOfRangeEntities() {
        Player holder = stubPlayer(new Location(world, 0, 64, 0), List.of(), null, 0, new ArrayList<>(), new AtomicInteger(), new ArrayList<>(), Set.of());
        Player otherPlayer = stubPlayer(new Location(world, 1, 64, 0), List.of(), null, 0, new ArrayList<>(), new AtomicInteger(), new ArrayList<>(), Set.of());

        Zombie closeZombie = stubMob(Zombie.class, EntityType.ZOMBIE, new Location(world, 2, 64, 0), false, 0, false, null);
        Zombie farZombie = stubMob(Zombie.class, EntityType.ZOMBIE, new Location(world, 6, 64, 0), false, 0, false, null);
        Zombie deadZombie = stubMob(Zombie.class, EntityType.ZOMBIE, new Location(world, 1, 64, 0), true, 0, false, null);
        Zombie iFrameZombie = stubMob(Zombie.class, EntityType.ZOMBIE, new Location(world, 1, 64, 0), false, 15, false, null);
        Wolf tamedWolf = stubMob(Wolf.class, EntityType.WOLF, new Location(world, 1, 64, 0), false, 0, true, null);
        Villager villager = stubMob(Villager.class, EntityType.VILLAGER, new Location(world, 1, 64, 0), false, 0, false, null);
        Cow cow = stubMob(Cow.class, EntityType.COW, new Location(world, 3, 64, 0), false, 0, false, null);

        List<Entity> nearby = List.of(otherPlayer, farZombie, deadZombie, iFrameZombie, tamedWolf, villager, cow, closeZombie);

        List<Mob> picked = ShardSwordAutoAttackTask.selectTargets(
                holder,
                nearby,
                4.5D,
                2,
                false,
                true,
                false,
                false,
                Set.of(EntityType.VILLAGER)
        );
        assertEquals(List.of(closeZombie, cow), picked);

        List<Mob> hostileOnly = ShardSwordAutoAttackTask.selectTargets(
                holder,
                nearby,
                4.5D,
                2,
                true,
                true,
                false,
                false,
                Set.of(EntityType.VILLAGER)
        );
        assertEquals(List.of(closeZombie), hostileOnly);
    }

    @Test
    void selectTargetsRespectsIgnoreNamedAndLineOfSightWhenEnabled() {
        Zombie named = stubMob(Zombie.class, EntityType.ZOMBIE, new Location(world, 2, 64, 0), false, 0, false, "Boss");
        Zombie hidden = stubMob(Zombie.class, EntityType.ZOMBIE, new Location(world, 2, 64, 1), false, 0, false, null);
        Zombie visible = stubMob(Zombie.class, EntityType.ZOMBIE, new Location(world, 3, 64, 0), false, 0, false, null);

        Player holder = stubPlayer(
                new Location(world, 0, 64, 0),
                List.of(named, hidden, visible),
                null,
                0,
                new ArrayList<>(),
                new AtomicInteger(),
                new ArrayList<>(),
                Set.of(visible)
        );

        List<Mob> picked = ShardSwordAutoAttackTask.selectTargets(
                holder,
                List.of(named, hidden, visible),
                4.5D,
                3,
                false,
                true,
                true,
                true,
                Set.of()
        );
        assertEquals(List.of(visible), picked);
    }

    @Test
    void tickPlayerAutoAttacksSilentlyAndRespectsAttackInterval() throws Exception {
        Zombie target = stubMob(Zombie.class, EntityType.ZOMBIE, new Location(world, 2, 64, 0), false, 0, false, null);
        ItemStack sword = new ItemStack(Material.NETHERITE_SWORD, 1);
        List<Entity> attacked = new ArrayList<>();
        AtomicInteger swings = new AtomicInteger();
        List<Object> messages = new ArrayList<>();

        Player holder = stubPlayer(new Location(world, 0, 64, 0), List.of(target), sword, 0, attacked, swings, messages, Set.of(target));
        StubTools tools = allocate(StubTools.class);
        tools.expired = false;

        AtomicLong now = new AtomicLong(10_000L);
        ShardSwordAutoAttackTask task = new ShardSwordAutoAttackTask(allocate(UltimateDonutSmp2.class), tools, now::get);

        task.tickPlayer(holder);
        assertEquals(1, swings.get());
        assertEquals(List.of(target), attacked);
        assertTrue(messages.isEmpty(), "Shard Sword must not send chat messages on attack");

        // Still inside 750ms cooldown (15 ticks)
        now.set(10_500L);
        task.tickPlayer(holder);
        assertEquals(1, attacked.size());

        // Cooldown elapsed
        now.set(10_750L);
        task.tickPlayer(holder);
        assertEquals(2, attacked.size());
        assertEquals(2, swings.get());
    }

    @Test
    void tickPlayerExpiresExpiredSwordInsteadOfAttacking() throws Exception {
        Zombie target = stubMob(Zombie.class, EntityType.ZOMBIE, new Location(world, 2, 64, 0), false, 0, false, null);
        ItemStack sword = new ItemStack(Material.NETHERITE_SWORD, 1);
        List<Entity> attacked = new ArrayList<>();
        AtomicInteger swings = new AtomicInteger();
        List<Object> messages = new ArrayList<>();

        Player holder = stubPlayer(new Location(world, 0, 64, 0), List.of(target), sword, 3, attacked, swings, messages, Set.of(target));
        StubTools tools = allocate(StubTools.class);
        tools.expired = true;

        ShardSwordAutoAttackTask task = new ShardSwordAutoAttackTask(allocate(UltimateDonutSmp2.class), tools, () -> 10_000L);
        task.tickPlayer(holder);

        assertEquals(3, tools.expiredSlot);
        assertTrue(attacked.isEmpty());
        assertEquals(0, swings.get());
    }

    private Player stubPlayer(
            Location location,
            List<Entity> nearby,
            ItemStack mainHand,
            int heldSlot,
            List<Entity> attacked,
            AtomicInteger swings,
            List<Object> messages,
            Set<Entity> lineOfSight
    ) {
        UUID uuid = UUID.randomUUID();
        PlayerInventory inventory = (PlayerInventory) Proxy.newProxyInstance(
                PlayerInventory.class.getClassLoader(),
                new Class<?>[]{PlayerInventory.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getItemInMainHand" -> mainHand;
                    case "getHeldItemSlot" -> heldSlot;
                    default -> defaultValue(method.getReturnType());
                }
        );
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "isOnline" -> true;
                    case "isDead" -> false;
                    case "getGameMode" -> GameMode.SURVIVAL;
                    case "getWorld" -> location.getWorld();
                    case "getLocation" -> location;
                    case "getInventory" -> inventory;
                    case "getNearbyEntities" -> nearby;
                    case "hasLineOfSight" -> args != null && args.length == 1 && lineOfSight.contains(args[0]);
                    case "swingMainHand" -> {
                        swings.incrementAndGet();
                        yield null;
                    }
                    case "attack" -> {
                        if (args != null && args.length == 1 && args[0] instanceof Entity target) {
                            attacked.add(target);
                        }
                        yield null;
                    }
                    case "sendMessage" -> {
                        if (args != null && args.length > 0) {
                            messages.add(args[0]);
                        }
                        yield null;
                    }
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> defaultValue(method.getReturnType());
                }
        );
    }

    @SuppressWarnings("unchecked")
    private <T extends Mob> T stubMob(
            Class<T> type,
            EntityType entityType,
            Location location,
            boolean dead,
            int noDamageTicks,
            boolean tamed,
            String customName
    ) {
        return (T) Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getType" -> entityType;
                    case "isValid" -> true;
                    case "isDead" -> dead;
                    case "isInvulnerable" -> false;
                    case "getWorld" -> location.getWorld();
                    case "getLocation" -> location;
                    case "getNoDamageTicks" -> noDamageTicks;
                    case "getMaximumNoDamageTicks" -> 20;
                    case "isTamed" -> tamed;
                    case "getCustomName" -> customName;
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> defaultValue(method.getReturnType());
                }
        );
    }

    private static Object defaultValue(Class<?> returnType) {
        if (returnType == boolean.class) return false;
        if (returnType == byte.class) return (byte) 0;
        if (returnType == short.class) return (short) 0;
        if (returnType == int.class) return 0;
        if (returnType == long.class) return 0L;
        if (returnType == float.class) return 0f;
        if (returnType == double.class) return 0d;
        if (returnType == char.class) return '\0';
        return null;
    }

    @SuppressWarnings("unchecked")
    private static <T> T allocate(Class<T> type) throws Exception {
        var ctor = ReflectionFactory.getReflectionFactory()
                .newConstructorForSerialization(type, Object.class.getDeclaredConstructor());
        return (T) ctor.newInstance();
    }

    private static void setBukkitServer(Server server) throws Exception {
        Field field = Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        field.set(null, server);
    }

    private static final class StubTools extends AmethystToolsManager {
        boolean expired;
        int expiredSlot = -1;

        StubTools() {
            super(null);
        }

        @Override
        public boolean isAmethystTool(ItemStack item) {
            return item != null && item.getType() == Material.NETHERITE_SWORD;
        }

        @Override
        public AmethystToolType getToolType(ItemStack item) {
            return AmethystToolType.SHARD_SWORD;
        }

        @Override
        public boolean hasValidSignature(ItemStack item) {
            return true;
        }

        @Override
        public boolean isExcludedWorld(String worldName) {
            return false;
        }

        @Override
        public boolean isExpired(ItemStack item) {
            return expired;
        }

        @Override
        public void expireItemInSlot(Player player, int slot) {
            expiredSlot = slot;
        }

        @Override
        public String getToolPermission(AmethystToolType type) {
            return "";
        }

        @Override
        public boolean isOwnedBy(Player player, ItemStack item) {
            return true;
        }

        @Override
        public long getShardSwordAttackIntervalTicks() {
            return 15L;
        }

        @Override
        public double getShardSwordRange() {
            return 4.5D;
        }

        @Override
        public int getShardSwordMaxTargets() {
            return 1;
        }

        @Override
        public boolean isShardSwordOnlyHostile() {
            return false;
        }

        @Override
        public boolean isShardSwordIgnoreTamed() {
            return true;
        }

        @Override
        public boolean isShardSwordIgnoreNamed() {
            return false;
        }

        @Override
        public boolean isShardSwordRequireLineOfSight() {
            return false;
        }

        @Override
        public Set<EntityType> getShardSwordSkippedMobs() {
            return Set.of(EntityType.VILLAGER);
        }

        @Override
        public void suppressVisualSync(UUID uuid, long durationMs) {
            // no-op
        }
    }
}
