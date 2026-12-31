package com.bx.ultimateDonutSmp2.listeners;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.ConfigManager;
import com.bx.ultimateDonutSmp2.managers.DatabaseManager;
import com.bx.ultimateDonutSmp2.managers.FeatureManager;
import com.bx.ultimateDonutSmp2.managers.PlayerDataManager;
import com.bx.ultimateDonutSmp2.managers.PlayerVisibilityManager;
import com.bx.ultimateDonutSmp2.managers.StaffModeManager;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.models.StaffModeState;
import com.bx.ultimateDonutSmp2.utils.SpigotScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The join and leave messages everybody gets, when staff mode ends with its player joining or quitting. */
class VanishedStaffJoinQuitMessagesTest {

    private static final String SEE_VANISHED = "ultimatedonutsmp2.staff.mode.seevanished";

    private final Map<String, List<String>> read = new HashMap<>();
    private final Map<UUID, StaffModeState> staffStates = new HashMap<>();
    private final Set<UUID> endsOnJoin = new HashSet<>();
    private final YamlConfiguration staffMode = new YamlConfiguration();
    private final Player ghost = player("Ghost");
    private final Player fan = player("Fan");
    private final Player seer = player("Seer");
    private Server previousServer;
    private StaffModeManager staff;
    private PlayerJoinQuitListener listener;

    @BeforeEach
    void setUp() throws Exception {
        staffMode.load(Path.of("src/main/resources/staff-mode.yml").toFile());
        staffMode.set("STAFF-MODE.RESTORE-INVENTORY-ON-DISABLE", false);
        BukkitScheduler scheduler = proxy(BukkitScheduler.class, name -> name.equals("runTask") ? args -> {
            ((Runnable) args[1]).run();
            return null;
        } : null);
        previousServer = Bukkit.getServer();
        setBukkitServer(proxy(Server.class, name -> switch (name) {
            case "getScheduler" -> args -> scheduler;
            case "getOnlinePlayers" -> args -> List.of(ghost, fan, seer);
            case "getLogger" -> args -> java.util.logging.Logger.getAnonymousLogger();
            default -> null;
        }));

        UltimateDonutSmp2 plugin = allocate(UltimateDonutSmp2.class);
        setField(plugin, "isEnabled", true);
        ConfigManager configs = new ConfigManager(plugin);
        setField(configs, "config", new YamlConfiguration());
        setField(configs, "messages", new YamlConfiguration());
        setField(configs, "staffMode", staffMode);
        setField(plugin, "configManager", configs);
        setField(plugin, "featureManager", allocate(EverythingOn.class));
        setField(plugin, "databaseManager", allocate(NothingStored.class));
        setField(plugin, "playerDataManager", allocate(NoPlayerData.class));
        setField(plugin, "playerVisibilityManager", new PlayerVisibilityManager(plugin));
        setField(plugin, "SpigotScheduler", new SpigotScheduler(plugin));
        staff = allocate(StaffModeManager.class);
        setField(staff, "plugin", plugin);
        setField(staff, "activeStates", staffStates);
        setField(staff, "runtimeSessions", new HashMap<>());
        setField(staff, "restartRecoveryOnly", endsOnJoin);
        setField(plugin, "staffModeManager", staff);
        listener = new PlayerJoinQuitListener(plugin);
        vanish(ghost);
    }

    @AfterEach
    void tearDown() throws Exception {
        setBukkitServer(previousServer);
    }

    @Test
    void quittingEndsStaffModeWithoutAFakeJoinMessage() {
        staffMode.set("STAFF-MODE.PERSIST-ON-QUIT", false);

        staff.handleQuit(ghost);

        assertFalse(staff.isVanished(ghost.getUniqueId()));
        assertEquals(null, read.get("Fan"));
        assertEquals(null, read.get("Seer"));
    }

    @Test
    void joiningAfterARestartEndsStaffModeWithoutAFakeJoinMessage() {
        endsOnJoin.add(ghost.getUniqueId());

        staff.handleJoin(ghost);

        assertFalse(staff.isVanished(ghost.getUniqueId()));
        assertEquals(null, read.get("Fan"), "the real join message follows");
    }

    @Test
    void turningStaffModeOffWhileOnlineKeepsTheFakeJoinMessage() {
        staff.disable(ghost, false);

        assertEquals(1, read.get("Fan").size());
        assertTrue(read.get("Fan").getFirst().endsWith("Ghost joined the game"), read.get("Fan").getFirst());
        assertEquals(null, read.get("Seer"));
    }

    @Test
    void theLeaveMessageOfVanishedStaffIsOnlyForWhoMaySeeThem() {
        staffStates.clear();
        listener.broadcastQuit(ghost, true, () -> "Ghost left the game");

        assertEquals(null, read.get("Fan"));
        assertEquals(List.of("Ghost left the game"), read.get("Seer"));
    }

    @Test
    void theLeaveMessageOfEverybodyElseIsForEverybody() {
        staffStates.clear();
        listener.broadcastQuit(ghost, false, () -> "Ghost left the game");

        assertEquals(List.of("Ghost left the game"), read.get("Fan"));
        assertEquals(List.of("Ghost left the game"), read.get("Seer"));
    }

    @Test
    void theVanishIsLookedUpBeforeStaffModeCanEnd() throws Exception {
        String source = Files.readString(
                Path.of("src/main/java/com/bx/ultimateDonutSmp2/listeners/PlayerJoinQuitListener.java"));
        String quit = source.substring(source.indexOf("public void onQuit("));

        int lookedUp = quit.indexOf("boolean vanished = isVanished(player)");
        assertTrue(lookedUp >= 0 && lookedUp < quit.indexOf("getStaffModeManager().handleQuit(player)"));
    }

    private void vanish(Player player) {
        staffStates.put(player.getUniqueId(), new StaffModeState(player.getUniqueId(), player.getName(), 0L, "local",
                true, false, true, false, false, 0, false, null));
    }

    private Player player(String name) {
        UUID id = UUID.randomUUID();
        PlayerInventory inventory = proxy(PlayerInventory.class, method -> null);
        return proxy(Player.class, method -> switch (method) {
            case "getUniqueId" -> args -> id;
            case "getName" -> args -> name;
            case "isOnline" -> args -> true;
            case "getInventory" -> args -> inventory;
            case "hasPermission" -> args -> SEE_VANISHED.equals(args[0]) && name.equals("Seer");
            case "getEffectivePermissions" -> args -> Set.of();
            case "sendMessage" -> args -> name.equals("Ghost")
                    || read.computeIfAbsent(name, key -> new ArrayList<>()).add((String) args[0]);
            default -> null;
        });
    }

    static class EverythingOn extends FeatureManager {
        EverythingOn() {
            super(null);
        }

        @Override
        public boolean isEnabled(Feature feature) {
            return true;
        }
    }

    static class NothingStored extends DatabaseManager {
        NothingStored() {
            super(null);
        }

        @Override
        public boolean deleteStaffModeState(UUID staffUuid) {
            return true;
        }

        @Override
        public boolean deleteStaffModeSnapshot(UUID staffUuid) {
            return true;
        }
    }

    static class NoPlayerData extends PlayerDataManager {
        NoPlayerData() {
            super(null);
        }

        @Override
        public PlayerData get(Player player) {
            return null;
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
                Object value = answer.apply(args);
                return method.getReturnType() == void.class ? null : value;
            }
            if (method.getName().equals("equals")) {
                return self == args[0];
            }
            if (method.getName().equals("hashCode")) {
                return System.identityHashCode(self);
            }
            Class<?> result = method.getReturnType();
            return result == boolean.class ? (Object) false : result == int.class ? (Object) 0
                    : result == long.class ? (Object) 0L : result == float.class ? (Object) 0F
                    : result == double.class ? (Object) 0D : null;
        });
    }
}
