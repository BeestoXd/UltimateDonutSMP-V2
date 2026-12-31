package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.api.FriendsExpansion;
import com.bx.ultimateDonutSmp2.models.FollowEntry;
import com.bx.ultimateDonutSmp2.models.StaffModeState;
import com.bx.ultimateDonutSmp2.utils.SpigotScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What friends read when one of them joins or leaves (#573, #574), and that staff vanish stays a secret. */
class FriendsJoinMessagesTest {

    private static final String SETTING = "SERVER-NOTIFICATIONS.FRIENDS-JOIN-LEAVE";
    private static final String SEE_VANISHED = "ultimatedonutsmp2.staff.mode.seevanished";

    private final Map<UUID, Player> online = new HashMap<>();
    private final Map<String, List<String>> read = new HashMap<>();
    private final List<Runnable> later = new ArrayList<>();
    private final Set<String> maySeeVanished = new HashSet<>();
    private final Map<UUID, StaffModeState> staffStates = new HashMap<>();
    private final YamlConfiguration config = new YamlConfiguration();
    private final Player alpha = player("Alpha");
    private final Player bravo = player("Bravo");
    private Server previousServer;
    private FriendsManager friends;
    private FriendsExpansion placeholders;

    @BeforeEach
    void setUp() throws Exception {
        config.load(Path.of("src/main/resources/config.yml").toFile());
        YamlConfiguration messages = new YamlConfiguration();
        messages.set("FRIENDS.JOIN_BROADCAST", "{player} joined");
        messages.set("FRIENDS.QUIT_BROADCAST", "{player} left");
        messages.set("FRIENDS.ONLINE_FOLLOWED", "online: {players}");
        messages.set("FRIENDS.NO_ONLINE_FOLLOWED", "nobody online");

        BukkitScheduler scheduler = proxy(BukkitScheduler.class, name -> name.equals("runTaskLater") ? args -> {
            later.add((Runnable) args[1]);
            return null;
        } : null);
        previousServer = Bukkit.getServer();
        setBukkitServer(proxy(Server.class, name -> switch (name) {
            case "getScheduler" -> args -> scheduler;
            case "getPlayer" -> args -> online.get(args[0]);
            case "getLogger" -> args -> java.util.logging.Logger.getAnonymousLogger();
            default -> null;
        }));

        UltimateDonutSmp2 plugin = allocate(UltimateDonutSmp2.class);
        setField(plugin, "isEnabled", true);
        ConfigManager configs = new ConfigManager(plugin);
        setField(configs, "config", config);
        setField(configs, "messages", messages);
        YamlConfiguration staffMode = new YamlConfiguration();
        staffMode.load(Path.of("src/main/resources/staff-mode.yml").toFile());
        setField(configs, "staffMode", staffMode);
        setField(plugin, "configManager", configs);
        setField(plugin, "hideManager", allocate(NobodyHidden.class));
        setField(plugin, "SpigotScheduler", new SpigotScheduler(plugin));
        StaffModeManager staff = allocate(StaffModeManager.class);
        setField(staff, "plugin", plugin);
        setField(staff, "activeStates", staffStates);
        setField(plugin, "staffModeManager", staff);
        friends = new FriendsManager(plugin);
        setField(plugin, "friendsManager", friends);
        placeholders = new FriendsExpansion(plugin);
    }

    @AfterEach
    void tearDown() throws Exception {
        setBukkitServer(previousServer);
    }

    @Test
    void whoJoinsFirstReadsAboutAFriendWhoJoinsRightAfterThem() {
        join(bravo);
        join(alpha);
        aSecondPasses();

        assertEquals(List.of("Alpha joined", "online: Alpha"), read.get("Bravo"));
        assertEquals(List.of("online: Bravo"), read.get("Alpha"));
    }

    @Test
    void aFriendWhoJustLeftIsNotOnTheList() {
        join(bravo);
        join(alpha);
        quit(bravo);
        aSecondPasses();

        assertEquals(List.of("Bravo left", "nobody online"), read.get("Alpha"));
    }

    @Test
    void theJoinAndLeaveLinesCanBeTurnedOff() {
        config.set(SETTING, false);
        join(bravo);
        join(alpha);
        aSecondPasses();
        quit(alpha);

        assertEquals(List.of("online: Alpha"), read.get("Bravo"));
    }

    @Test
    void theyStayOnForEverybodyElse() {
        assertTrue(config.getBoolean(SETTING), "a new server has the lines");
        config.set(SETTING, null);
        assertTrue(friends.announcesJoinsAndLeaves(), "a config.yml from before the setting has them too");
    }

    @Test
    void nobodyReadsThatVanishedStaffJoinedOrLeft() {
        vanish(alpha);
        join(bravo);
        aSecondPasses();
        read.clear();

        join(alpha);
        quit(alpha);

        assertEquals(null, read.get("Bravo"));
    }

    @Test
    void whoMaySeeVanishedStaffReadsThatTheyJoinedAndLeft() {
        maySeeVanished.add("Bravo");
        vanish(alpha);
        join(bravo);
        aSecondPasses();
        read.clear();

        join(alpha);
        quit(alpha);

        assertEquals(List.of("Alpha joined", "Alpha left"), read.get("Bravo"));
    }

    @Test
    void theListLeavesVanishedStaffOut() {
        vanish(alpha);
        join(alpha);
        join(bravo);
        aSecondPasses();

        assertEquals(List.of("nobody online"), read.get("Bravo"));
        assertEquals(List.of("Bravo joined", "online: Bravo"), read.get("Alpha"), "staff read about everybody else");
    }

    @Test
    void theListNamesVanishedStaffForWhoMaySeeThem() {
        maySeeVanished.add("Bravo");
        vanish(alpha);
        join(alpha);
        join(bravo);
        aSecondPasses();

        assertEquals(List.of("online: Alpha"), read.get("Bravo"));
    }

    @Test
    void thePlaceholdersFollowTheSameRule() {
        join(alpha);
        join(bravo);
        assertEquals("Alpha", placeholders.onRequest(bravo, "online"));

        vanish(alpha);
        assertEquals("None", placeholders.onRequest(bravo, "online"));
        assertEquals("None", placeholders.onRequest(bravo, "list_3"));
        assertEquals("0", placeholders.onRequest(bravo, "online_count"));
        assertEquals("1", placeholders.onRequest(bravo, "count"), "they are still friends");

        maySeeVanished.add("Bravo");
        assertEquals("Alpha", placeholders.onRequest(bravo, "online"));
        assertEquals("1", placeholders.onRequest(bravo, "online_count"));
    }

    @Test
    void thePlaceholdersOfSomebodyOfflineLeaveVanishedStaffOut() {
        join(bravo);
        join(alpha);
        vanish(alpha);
        online.remove(bravo.getUniqueId());

        assertEquals("None", placeholders.onRequest(bravo, "online"));
    }

    /** Staff mode can end while its player joins or quits, and the vanish with it. */
    @Test
    void friendsAreToldWhileTheVanishIsStillKnown() throws Exception {
        String listener = Files.readString(
                Path.of("src/main/java/com/bx/ultimateDonutSmp2/listeners/PlayerJoinQuitListener.java"));

        assertTrue(listener.indexOf("getFriendsManager().handleQuit(player)")
                < listener.indexOf("getStaffModeManager().handleQuit(player)"), "without PERSIST-ON-QUIT");
        assertTrue(listener.indexOf("getStaffModeManager().handleJoin(player)")
                < listener.indexOf("getFriendsManager().handleJoin(player)"), "without PERSIST-ON-RESTART");
    }

    private void vanish(Player player) {
        staffStates.put(player.getUniqueId(), new StaffModeState(player.getUniqueId(), player.getName(), 0L, "local",
                true, false, true, false, false, 0, false, null));
    }

    private void join(Player player) {
        Player other = player == alpha ? bravo : alpha;
        online.put(player.getUniqueId(), player);
        friends.applyPreloaded(player.getUniqueId(), List.of(follow(player, other)), List.of(follow(other, player)));
        friends.handleJoin(player);
    }

    private void quit(Player player) {
        friends.handleQuit(player);
        online.remove(player.getUniqueId());
    }

    private void aSecondPasses() {
        List<Runnable> due = List.copyOf(later);
        later.clear();
        due.forEach(Runnable::run);
    }

    private static FollowEntry follow(Player follower, Player followed) {
        return new FollowEntry(follower.getUniqueId(), followed.getUniqueId(), followed.getName(),
                true, true, true, true, false, true, true, 0L);
    }

    private Player player(String name) {
        UUID id = UUID.randomUUID();
        return proxy(Player.class, method -> switch (method) {
            case "getUniqueId" -> args -> id;
            case "getName" -> args -> name;
            case "isOnline" -> args -> online.containsKey(id);
            case "getPlayer" -> args -> online.get(id);
            case "hasPermission" -> args -> SEE_VANISHED.equals(args[0]) && maySeeVanished.contains(name);
            case "getEffectivePermissions" -> args -> Set.of();
            case "sendMessage" -> args -> read.computeIfAbsent(name, key -> new ArrayList<>()).add((String) args[0]);
            default -> null;
        });
    }

    static class NobodyHidden extends HideManager {
        NobodyHidden() {
            super(null);
        }

        @Override
        public String publicName(Player player) {
            return player.getName();
        }

        @Override
        public String plainPublicName(UUID playerUuid, String fallback) {
            return fallback;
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
