package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.SpigotScheduler;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RtpFastModeTest {

    private Server originalServer;
    private AtomicInteger timersScheduled;

    @BeforeEach
    void setUp() throws Exception {
        originalServer = Bukkit.getServer();
        timersScheduled = new AtomicInteger();

        BukkitScheduler mockScheduler = (BukkitScheduler) Proxy.newProxyInstance(
                BukkitScheduler.class.getClassLoader(),
                new Class<?>[]{BukkitScheduler.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("runTask".equals(name) && args != null && args.length >= 2 && args[1] instanceof Runnable r) {
                        r.run();
                        return null;
                    }
                    if ("runTaskTimer".equals(name)) {
                        timersScheduled.incrementAndGet();
                        return null;
                    }
                    return null;
                }
        );

        Server mockServer = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getScheduler" -> mockScheduler;
                    case "getLogger" -> Logger.getLogger("RtpFastModeTest");
                    case "isPrimaryThread" -> true;
                    case "getOnlinePlayers" -> List.of();
                    case "getWorlds" -> List.of();
                    default -> {
                        Class<?> rt = method.getReturnType();
                        if (rt == boolean.class) yield false;
                        if (rt == int.class) yield 0;
                        if (rt == long.class) yield 0L;
                        yield null;
                    }
                }
        );

        Field serverField = Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(null, mockServer);
    }

    @AfterEach
    void tearDown() throws Exception {
        Field serverField = Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(null, originalServer);
    }

    @Test
    void shippedRtpYmlDefaultsRtpFastToFalse() {
        YamlConfiguration rtp = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        assertTrue(rtp.contains("SETTINGS.RTP-FAST"), "rtp.yml must declare SETTINGS.RTP-FAST");
        assertFalse(rtp.getBoolean("SETTINGS.RTP-FAST", true), "SETTINGS.RTP-FAST must default to false");
    }

    @Test
    void fastModeSuppressesSearchAndFoundFeedbackAndDisplayDelays() throws Exception {
        YamlConfiguration rtpYml = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        rtpYml.set("SETTINGS.RTP-FAST", true);
        rtpYml.set("SETTINGS.SEARCH-DISPLAY-MIN-TICKS", 40);
        rtpYml.set("SETTINGS.FOUND-DISPLAY-TICKS", 30);

        RTPManager rtpManager = createRtpManager(rtpYml);

        assertTrue(rtpManager.isFastRtpEnabled());
        assertEquals(0L, rtpManager.getMinSearchDisplayTicks());
        assertEquals(0L, rtpManager.getFoundDisplayTicks());

        List<String> chat = new ArrayList<>();
        List<String> actionBars = new ArrayList<>();
        Player player = fakePlayer(chat, actionBars, new AtomicInteger());

        rtpManager.sendSearchingFeedback(player, "world", true);
        rtpManager.sendSearchingFeedback(player, "world", false);

        Method sendFoundActionBar = RTPManager.class.getDeclaredMethod(
                "sendFoundActionBar", Player.class, String.class, Location.class, long.class);
        sendFoundActionBar.setAccessible(true);
        sendFoundActionBar.invoke(rtpManager, player, "world", new Location(fakeWorld("world"), 100, 64, 100), 0L);

        assertTrue(chat.isEmpty(), "fast RTP must not send searching chat messages: " + chat);
        assertTrue(actionBars.isEmpty(), "fast RTP must not send searching or found action bars: " + actionBars);
    }

    @Test
    void fastModeSkipsChunkPreloadEvenWhenPreloadIsEnabled() throws Exception {
        YamlConfiguration rtpYml = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        rtpYml.set("SETTINGS.PRELOAD-TELEPORT-CHUNKS", true);
        rtpYml.set("SETTINGS.RTP-FAST", true);

        RTPManager rtpManager = createRtpManager(rtpYml);

        CompletableFuture<Void> preload = rtpManager.preloadTeleportChunks(new Location(fakeWorld("world"), 256, 70, 256));
        assertTrue(preload.isDone(), "fast RTP must complete preload immediately");
        assertEquals(0, timersScheduled.get(), "fast RTP must not schedule a chunk preload timer");
    }

    @Test
    void disabledFastModeHonorsConfiguredDisplayDelays() throws Exception {
        YamlConfiguration rtpYml = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        rtpYml.set("SETTINGS.RTP-FAST", false);
        rtpYml.set("SETTINGS.SEARCH-DISPLAY-MIN-TICKS", 25);
        rtpYml.set("SETTINGS.FOUND-DISPLAY-TICKS", 15);

        RTPManager rtpManager = createRtpManager(rtpYml);

        assertFalse(rtpManager.isFastRtpEnabled());
        assertEquals(25L, rtpManager.getMinSearchDisplayTicks());
        assertEquals(15L, rtpManager.getFoundDisplayTicks());
    }

    @Test
    void effectiveWarmupSecondsBypassesRtpOnlyWhenFastModeEnabled() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("TELEPORT-WARMUP.RTP", 5);
        config.set("TELEPORT-WARMUP.SPAWN", 5);
        config.set("TELEPORT-WARMUP.HOME", 3);

        YamlConfiguration rtpFast = new YamlConfiguration();
        rtpFast.set("SETTINGS.RTP-FAST", true);

        assertEquals(0, TeleportManager.effectiveWarmupSeconds(config, rtpFast, "RTP"));
        assertEquals(5, TeleportManager.effectiveWarmupSeconds(config, rtpFast, "SPAWN"));
        assertEquals(3, TeleportManager.effectiveWarmupSeconds(config, rtpFast, "HOME"));

        YamlConfiguration rtpNormal = new YamlConfiguration();
        rtpNormal.set("SETTINGS.RTP-FAST", false);

        assertEquals(5, TeleportManager.effectiveWarmupSeconds(config, rtpNormal, "RTP"));
    }

    @Test
    void teleportManagerSkipsWarmupAndSuccessChatMessageForFastRtp() throws Exception {
        List<String> fastChat = new ArrayList<>();
        List<String> fastActionBars = new ArrayList<>();
        AtomicInteger fastTeleports = new AtomicInteger();
        runTeleport(true, "RTP", fastChat, fastActionBars, fastTeleports);

        assertEquals(1, fastTeleports.get(), "fast RTP must teleport immediately");
        assertTrue(fastChat.isEmpty(), "fast RTP must not send warmup or TELEPORT.SUCCESS chat messages: " + fastChat);
        assertTrue(fastActionBars.isEmpty(), "fast RTP must not send countdown action bar: " + fastActionBars);

        List<String> normalChat = new ArrayList<>();
        List<String> normalActionBars = new ArrayList<>();
        AtomicInteger normalTeleports = new AtomicInteger();
        runTeleport(false, "RTP", normalChat, normalActionBars, normalTeleports);

        assertEquals(1, normalTeleports.get(), "normal RTP with 0 warmup must teleport");
        assertEquals(1, normalChat.size(), "normal RTP should still send TELEPORT.SUCCESS in chat: " + normalChat);

        List<String> homeChat = new ArrayList<>();
        List<String> homeActionBars = new ArrayList<>();
        AtomicInteger homeTeleports = new AtomicInteger();
        runTeleport(true, "HOME", homeChat, homeActionBars, homeTeleports);

        assertEquals(1, homeTeleports.get(), "HOME teleport must still work while RTP-FAST is enabled");
        assertEquals(1, homeChat.size(), "HOME teleport must still send TELEPORT.SUCCESS while RTP-FAST is enabled");
    }

    private void runTeleport(
            boolean fastRtp,
            String type,
            List<String> chat,
            List<String> actionBars,
            AtomicInteger teleports
    ) throws Exception {
        ReflectionFactory rf = ReflectionFactory.getReflectionFactory();
        Constructor<Object> objectCtor = Object.class.getConstructor();
        UltimateDonutSmp2 plugin = (UltimateDonutSmp2) rf
                .newConstructorForSerialization(UltimateDonutSmp2.class, objectCtor)
                .newInstance();
        attachServerAndLogger(plugin);

        YamlConfiguration config = new YamlConfiguration();
        config.set("TELEPORT-WARMUP.RTP", fastRtp ? 5 : 0);
        config.set("TELEPORT-WARMUP.HOME", 0);

        YamlConfiguration rtp = new YamlConfiguration();
        rtp.set("SETTINGS.RTP-FAST", fastRtp);
        rtp.set("SETTINGS.POST-TELEPORT-CHUNK-THROTTLE", false);
        rtp.set("SETTINGS.PRELOAD-TELEPORT-CHUNKS", false);

        YamlConfiguration messages = new YamlConfiguration();
        messages.set("TELEPORT.SUCCESS", "&aTeleported!");
        messages.set("TELEPORT.COUNTDOWN", "&eTeleporting in {seconds}s");
        messages.set("TELEPORT.WARNING", "&7Don't move for {seconds}s");

        ConfigManager configManager = new ConfigManager(plugin);
        setField(configManager, "config", config);
        setField(configManager, "rtp", rtp);
        setField(configManager, "messages", messages);
        setField(configManager, "sounds", new YamlConfiguration());
        setField(plugin, "configManager", configManager);

        PlayerDataManager playerDataManager = (PlayerDataManager) rf
                .newConstructorForSerialization(PlayerDataManager.class, objectCtor)
                .newInstance();
        setField(playerDataManager, "cache", new ConcurrentHashMap<>());
        setField(plugin, "playerDataManager", playerDataManager);
        setField(plugin, "SpigotScheduler", new SpigotScheduler(plugin));

        TeleportManager teleportManager = new TeleportManager(plugin);
        Player player = fakePlayer(chat, actionBars, teleports);
        teleportManager.queue(player, new Location(fakeWorld("world"), 500, 70, 500), type, null);
    }

    private RTPManager createRtpManager(YamlConfiguration rtpYml) throws Exception {
        ReflectionFactory rf = ReflectionFactory.getReflectionFactory();
        Constructor<Object> objectCtor = Object.class.getConstructor();
        UltimateDonutSmp2 plugin = (UltimateDonutSmp2) rf
                .newConstructorForSerialization(UltimateDonutSmp2.class, objectCtor)
                .newInstance();
        attachServerAndLogger(plugin);

        ConfigManager configManager = new ConfigManager(plugin);
        setField(configManager, "rtp", rtpYml);
        setField(configManager, "config", new YamlConfiguration());
        setField(plugin, "configManager", configManager);

        PlayerDataManager playerDataManager = (PlayerDataManager) rf
                .newConstructorForSerialization(PlayerDataManager.class, objectCtor)
                .newInstance();
        setField(playerDataManager, "cache", new ConcurrentHashMap<>());
        setField(plugin, "playerDataManager", playerDataManager);
        setField(plugin, "SpigotScheduler", new SpigotScheduler(plugin));

        RTPManager rtpManager = (RTPManager) rf
                .newConstructorForSerialization(RTPManager.class, objectCtor)
                .newInstance();
        setField(rtpManager, "plugin", plugin);
        setField(rtpManager, "configuredDestinations", List.of(
                new RTPManager.RTPDestination("OVERWORLD", 11, Material.GRASS_BLOCK, "&#4B72FFOverworld", List.of(), "world", true)
        ));
        setField(rtpManager, "menuDestinations", List.of());
        return rtpManager;
    }

    private void attachServerAndLogger(UltimateDonutSmp2 plugin) throws Exception {
        setField(plugin, "server", Bukkit.getServer());
        setField(plugin, "isEnabled", true);
        setField(plugin, "description", new org.bukkit.plugin.PluginDescriptionFile(
                "UltimateDonutSmp2", "1.2", UltimateDonutSmp2.class.getName()));
        setField(plugin, "logger", new org.bukkit.plugin.PluginLogger(plugin));
    }

    private static World fakeWorld(String name) {
        return (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getName" -> name;
                    case "getEnvironment" -> World.Environment.NORMAL;
                    case "isChunkLoaded" -> false;
                    default -> null;
                }
        );
    }

    private static Player fakePlayer(List<String> chatMessages, List<String> actionBars, AtomicInteger teleports) {
        UUID uuid = UUID.randomUUID();
        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class, Audience.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "getName" -> "ZarxND";
                    case "isOnline" -> true;
                    case "getPassengers" -> List.of();
                    case "teleport" -> {
                        teleports.incrementAndGet();
                        yield true;
                    }
                    case "teleportAsync" -> {
                        teleports.incrementAndGet();
                        yield CompletableFuture.completedFuture(true);
                    }
                    case "sendMessage" -> {
                        if (args != null && args.length > 0 && args[0] != null) {
                            chatMessages.add(String.valueOf(args[0]));
                        }
                        yield null;
                    }
                    case "sendActionBar" -> {
                        if (args != null && args.length > 0) {
                            if (args[0] instanceof Component c) {
                                actionBars.add(plain.serialize(c));
                            } else if (args[0] != null) {
                                actionBars.add(String.valueOf(args[0]));
                            }
                        }
                        yield null;
                    }
                    default -> {
                        Class<?> rt = method.getReturnType();
                        if (rt == boolean.class) yield false;
                        if (rt == int.class) yield 0;
                        if (rt == long.class) yield 0L;
                        yield null;
                    }
                }
        );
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
}
