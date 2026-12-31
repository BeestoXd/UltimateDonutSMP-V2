package com.bx.ultimateDonutSmp2.listeners;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CombatManager;
import com.bx.ultimateDonutSmp2.managers.ConfigManager;
import com.bx.ultimateDonutSmp2.managers.FeatureManager;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.SpigotScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who logs out in combat dies, and is told so when they are back (#567). */
class CombatLogoutDeathTest {

    private static final List<String> TITLE = List.of(
            ColorUtils.colorize("&cYou died"), ColorUtils.colorize("&fYou logged out in combat"));

    private final UUID id = UUID.randomUUID();
    private final Map<Object, Object> savedData = new HashMap<>();
    private final List<List<String>> titles = new ArrayList<>();
    private final YamlConfiguration config = new YamlConfiguration();
    private Server previousServer;
    private double health = 20D;
    private boolean online = true;
    private UltimateDonutSmp2 plugin;
    private CombatListener listener;
    private Player player;

    @BeforeEach
    void setUp() throws Exception {
        config.load(java.nio.file.Path.of("src/main/resources/config.yml").toFile());
        World world = proxy(World.class, name -> name.equals("getName") ? args -> "world" : null);
        PersistentDataContainer data = proxy(PersistentDataContainer.class, name -> switch (name) {
            case "set" -> args -> savedData.put(args[0], args[2]);
            case "has" -> args -> savedData.containsKey(args[0]);
            case "remove" -> args -> savedData.remove(args[0]);
            default -> null;
        });
        player = proxy(Player.class, name -> switch (name) {
            case "getUniqueId" -> args -> id;
            case "getName" -> args -> "Steve";
            case "getWorld" -> args -> world;
            case "getPersistentDataContainer" -> args -> data;
            case "isOnline" -> args -> online;
            case "isDead" -> args -> health <= 0D;
            case "setHealth" -> args -> health = (double) args[0];
            case "sendTitle" -> args -> titles.add(List.of((String) args[0], (String) args[1]));
            default -> null;
        });
        BukkitScheduler scheduler = proxy(BukkitScheduler.class, name -> name.equals("runTaskLater") ? args -> {
            ((Runnable) args[1]).run();
            return null;
        } : null);
        previousServer = Bukkit.getServer();
        setBukkitServer(proxy(Server.class, name -> switch (name) {
            case "getScheduler" -> args -> scheduler;
            case "getPlayer" -> args -> player;
            case "getLogger" -> args -> java.util.logging.Logger.getAnonymousLogger();
            default -> null;
        }));

        plugin = allocate(UltimateDonutSmp2.class);
        setField(plugin, "isEnabled", true);
        setField(plugin, "description", new PluginDescriptionFile("UltimateDonutSmp2", "1", "main"));
        ConfigManager configs = new ConfigManager(plugin);
        setField(configs, "config", config);
        setField(plugin, "configManager", configs);
        setField(plugin, "featureManager", new FeatureManager(plugin));
        setField(plugin, "combatManager", new CombatManager(plugin));
        setField(plugin, "SpigotScheduler", new SpigotScheduler(plugin));
        listener = new CombatListener(plugin);
    }

    @AfterEach
    void tearDown() throws Exception {
        setBukkitServer(previousServer);
    }

    @Test
    void whoLogsOutInCombatDiesAndSeesTheTitleOnceAfterRespawning() {
        logOutInCombat();

        assertEquals(0D, health);
        listener.onJoin(new PlayerJoinEvent(player, (String) null));
        assertEquals(List.of(), titles, "the death screen would cover it");

        respawn();
        respawn();
        assertEquals(List.of(TITLE), titles);
        assertTrue(savedData.isEmpty());
    }

    @Test
    void whoIsAliveAgainOnJoiningSeesTheTitleThen() {
        logOutInCombat();
        health = 20D;

        listener.onJoin(new PlayerJoinEvent(player, (String) null));

        assertEquals(List.of(TITLE), titles);
    }

    @Test
    void nothingHappensOutsideOfCombatOrWithTheSettingOff() {
        listener.onQuit(new PlayerQuitEvent(player, (String) null));
        assertEquals(20D, health);

        config.set("COMBAT-TAG.KILL-ON-LOGOUT", false);
        logOutInCombat();
        assertEquals(20D, health);
        respawn();
        assertEquals(List.of(), titles);
    }

    @Test
    void emptyTextsShowNoTitle() {
        config.set("COMBAT-TAG.LOGOUT-TITLE", "");
        config.set("COMBAT-TAG.LOGOUT-SUBTITLE", "");
        logOutInCombat();
        respawn();

        assertEquals(List.of(), titles);
        assertTrue(savedData.isEmpty());
    }

    @Test
    void anotherDeathShowsNoTitle() {
        health = 0D;
        respawn();

        assertEquals(List.of(), titles);
        assertFalse(plugin.getCombatManager().isInCombat(id));
    }

    private void logOutInCombat() {
        plugin.getCombatManager().tag(player);
        listener.onQuit(new PlayerQuitEvent(player, (String) null));
    }

    private void respawn() {
        health = 20D;
        listener.onRespawn(new PlayerRespawnEvent(player, new Location(null, 0, 64, 0), false, false));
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
