package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.managers.ConfigManager;
import com.bx.ultimateDonutSmp2.managers.CrossServerManager;
import com.bx.ultimateDonutSmp2.managers.EconomyManager;
import com.bx.ultimateDonutSmp2.managers.FriendsManager;
import com.bx.ultimateDonutSmp2.managers.HideManager;
import com.bx.ultimateDonutSmp2.managers.StaffModeManager;
import com.bx.ultimateDonutSmp2.models.FollowEntry;
import com.bx.ultimateDonutSmp2.models.StaffModeState;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who /friends shows as online, with a staff member in vanish among them. */
class FriendsDialogVanishedStaffTest {

    private static final String SEE_VANISHED = "ultimatedonutsmp2.staff.mode.seevanished";

    private final Map<UUID, Player> online = new HashMap<>();
    private final Player ghost = online("Ghost");
    private final Player zoe = online("Zoe");
    private final UUID anna = UUID.randomUUID();
    private Server previousServer;
    private FriendsManager friends;
    private FriendsDialog dialog;

    @BeforeEach
    void setUp() throws Exception {
        previousServer = Bukkit.getServer();
        setBukkitServer(proxy(Server.class, name -> switch (name) {
            case "getPlayer" -> args -> online.get(args[0]);
            case "getLogger" -> args -> java.util.logging.Logger.getAnonymousLogger();
            default -> null;
        }));

        YamlConfiguration texts = new YamlConfiguration();
        texts.load(Path.of("src/main/resources/dialog.yml").toFile());
        YamlConfiguration staffMode = new YamlConfiguration();
        staffMode.load(Path.of("src/main/resources/staff-mode.yml").toFile());
        UltimateDonutSmp2 plugin = allocate(UltimateDonutSmp2.class);
        ConfigManager configs = new ConfigManager(plugin);
        setField(configs, "dialog", texts);
        setField(configs, "staffMode", staffMode);
        setField(plugin, "configManager", configs);
        setField(plugin, "economyManager", allocate(NoNames.class));
        setField(plugin, "hideManager", allocate(NobodyHidden.class));
        setField(plugin, "crossServerManager", allocate(CrossServerManager.class));
        StaffModeManager staff = allocate(StaffModeManager.class);
        setField(staff, "plugin", plugin);
        setField(staff, "activeStates", Map.of(ghost.getUniqueId(), new StaffModeState(ghost.getUniqueId(), "Ghost",
                0L, "local", true, false, true, false, false, 0, false, null)));
        setField(plugin, "staffModeManager", staff);
        friends = new FriendsManager(plugin);
        setField(plugin, "friendsManager", friends);
        dialog = new FriendsDialog(plugin, new DialogConfig(plugin), new DialogSession.Store());
    }

    @AfterEach
    void tearDown() throws Exception {
        setBukkitServer(previousServer);
    }

    @Test
    void vanishedStaffLookOfflineAndAreNotSortedToTheTop() {
        List<FriendsDialog.FriendRow> rows = rowsFor(online("Fan"));

        assertEquals(List.of("Zoe", "Anna", "Ghost"), rows.stream().map(FriendsDialog.FriendRow::name).toList());
    }

    @Test
    void theStatusOfVanishedStaffIsOffline() {
        Player fan = online("Fan");
        List<FriendsDialog.FriendRow> rows = rowsFor(fan);

        assertEquals(Map.of("Zoe", true, "Anna", false, "Ghost", false), shownOnline(fan, rows));
    }

    @Test
    void whoMaySeeVanishedStaffSeesThemOnline() {
        Player seer = online("Seer");
        List<FriendsDialog.FriendRow> rows = rowsFor(seer);

        assertEquals(List.of("Ghost", "Zoe", "Anna"), rows.stream().map(FriendsDialog.FriendRow::name).toList());
        assertEquals(Map.of("Zoe", true, "Anna", false, "Ghost", true), shownOnline(seer, rows));
    }

    private Map<String, Boolean> shownOnline(Player viewer, List<FriendsDialog.FriendRow> rows) {
        Map<String, Boolean> shown = new HashMap<>();
        for (FriendsDialog.FriendRow row : rows) {
            String tooltip = dialog.relationshipTooltip(viewer, row);
            assertTrue(tooltip.contains("Online") != tooltip.contains("Offline"), tooltip);
            shown.put(row.name(), tooltip.contains("Online"));
        }
        return shown;
    }

    private List<FriendsDialog.FriendRow> rowsFor(Player viewer) {
        UUID id = viewer.getUniqueId();
        friends.applyPreloaded(id, List.of(follow(id, anna, "Anna"), follow(id, ghost.getUniqueId(), "Ghost"),
                follow(id, zoe.getUniqueId(), "Zoe")), List.of());
        return dialog.collect(viewer, DialogSession.FriendFilter.ALL, null);
    }

    private static FollowEntry follow(UUID follower, UUID followed, String name) {
        return new FollowEntry(follower, followed, name, true, true, true, true, false, true, true, 0L);
    }

    private Player online(String name) {
        UUID id = UUID.randomUUID();
        Player player = proxy(Player.class, method -> switch (method) {
            case "getUniqueId" -> args -> id;
            case "getName" -> args -> name;
            case "isOnline" -> args -> true;
            case "hasPermission" -> args -> SEE_VANISHED.equals(args[0]) && name.equals("Seer");
            case "getEffectivePermissions" -> args -> Set.of();
            default -> null;
        });
        online.put(id, player);
        return player;
    }

    static class NoNames extends EconomyManager {
        NoNames() {
            super(null);
        }

        @Override
        public String getDisplayName(UUID uuid) {
            return null;
        }
    }

    static class NobodyHidden extends HideManager {
        NobodyHidden() {
            super(null);
        }

        @Override
        public String visibleName(CommandSender viewer, Player target) {
            return target.getName();
        }

        @Override
        public String publicName(UUID playerUuid, String fallback) {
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
                return answer.apply(args);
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
