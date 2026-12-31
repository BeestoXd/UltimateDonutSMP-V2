package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.PlayerSkinManager;
import com.bx.ultimateDonutSmp2.managers.SkinsRestorerSkinLookup;
import com.bx.ultimateDonutSmp2.managers.TablistManager;
import com.bx.ultimateDonutSmp2.utils.SpigotScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogPlayerHeadsNonBlockingTest {

    private final List<Runnable> asyncTasks = new CopyOnWriteArrayList<>();
    private Server previousServer;
    private UltimateDonutSmp2 previousPlugin;
    private boolean serverReplaced;
    private boolean pluginReplaced;

    @AfterEach
    void restoreGlobals() throws Exception {
        DialogPlayerHeads.clearCacheForTests();
        if (serverReplaced) {
            setBukkitServer(previousServer);
        }
        if (pluginReplaced) {
            setPluginInstance(previousPlugin);
        }
    }

    @Test
    void primaryThreadLookupReturnsCachedSkinAndSchedulesDeduplicatedAsyncWarmupForMisses() throws Exception {
        DialogPlayerHeads.clearCacheForTests();
        AtomicInteger asyncCalls = new AtomicInteger();
        installPrimaryThreadServer(asyncCalls);

        UltimateDonutSmp2 plugin = allocate(UltimateDonutSmp2.class);
        setField(plugin, "isEnabled", true);
        PlayerSkinManager skinManager = new PlayerSkinManager(plugin, Path.of("target/test-skins-" + UUID.randomUUID()).toFile());
        SpigotScheduler scheduler = new SpigotScheduler(plugin);

        setField(plugin, "playerSkinManager", skinManager);
        setField(plugin, "SpigotScheduler", scheduler);
        installPluginInstance(plugin);

        // 1. Cached skin hits immediately on the primary thread without queueing async work
        UUID cachedId = UUID.randomUUID();
        TablistManager.SkinTexture cachedTexture = new TablistManager.SkinTexture("dGV4dHVyZQ==", "sig");
        skinManager.cacheSkin(cachedId, cachedTexture);

        TablistManager.SkinTexture resolved = DialogPlayerHeads.resolveSkinTexture(cachedId, "CachedPlayer");
        assertNotNull(resolved);
        assertEquals("dGV4dHVyZQ==", resolved.value());
        assertEquals(0, asyncCalls.get(), "cached skin should not trigger async lookup");

        // 2. Skinless / uncached player returns null immediately and queues only one async lookup
        UUID skinlessId = UUID.randomUUID();
        assertNull(DialogPlayerHeads.resolveSkinTexture(skinlessId, "Silverkif"));
        assertNull(DialogPlayerHeads.resolveSkinTexture(skinlessId, "Silverkif"));
        assertNull(DialogPlayerHeads.resolveSkinTexture(skinlessId, "Silverkif"));
        assertEquals(1, asyncCalls.get(), "repeated opens for a skinless player must be deduplicated and negative-cached");

        // 3. SkinsRestorerSkinLookup itself refuses to run on the primary thread
        assertNull(SkinsRestorerSkinLookup.resolve(skinlessId, "Silverkif"));
    }

    @Test
    void theListWaitsOnlyForSkinsThatAreNotKnownYet() throws Exception {
        DialogPlayerHeads.clearCacheForTests();
        AtomicInteger asyncCalls = new AtomicInteger();
        installPrimaryThreadServer(asyncCalls);
        UltimateDonutSmp2 plugin = allocate(UltimateDonutSmp2.class);
        setField(plugin, "isEnabled", true);
        UUID offline = UUID.randomUUID();
        PlayerSkinManager skins = new PlayerSkinManager(
                plugin, Path.of("target/test-skins-" + UUID.randomUUID()).toFile()) {
            @Override
            public TablistManager.SkinTexture lookUpSkinTexture(UUID uuid, String name) {
                TablistManager.SkinTexture found = new TablistManager.SkinTexture("b2ZmbGluZQ==", null);
                cacheSkin(uuid, found);
                return found;
            }
        };
        setField(plugin, "playerSkinManager", skins);
        setField(plugin, "SpigotScheduler", new SpigotScheduler(plugin));
        installPluginInstance(plugin);
        UUID known = UUID.randomUUID();
        skins.cacheSkin(known, new TablistManager.SkinTexture("a25vd24=", null));
        asyncTasks.clear();

        assertNull(DialogPlayerHeads.lookUpMissing(Map.of(known, "Known")), "nothing to wait for");

        CompletableFuture<Void> missing = DialogPlayerHeads.lookUpMissing(Map.of(known, "Known", offline, "Offline"));
        assertNotNull(missing);
        assertFalse(missing.isDone());
        assertNull(DialogPlayerHeads.resolveSkinTexture(offline, "Offline"));

        assertEquals(1, asyncTasks.size());
        Thread worker = new Thread(asyncTasks.getFirst());
        worker.start();
        missing.get(5, TimeUnit.SECONDS);
        assertEquals("b2ZmbGluZQ==", DialogPlayerHeads.resolveSkinTexture(offline, "Offline").value());
        assertNull(DialogPlayerHeads.lookUpMissing(Map.of(offline, "Offline")));
    }

    @Test
    void blockingSkinPathsGuardPrimaryThread() throws Exception {
        String dialogHeads = Files.readString(Path.of(
                "src/main/java/com/bx/ultimateDonutSmp2/dialogs/screens/DialogHeads.java"));
        assertFalse(dialogHeads.contains("Bukkit.getOfflinePlayer"),
                "DialogHeads must not call setOwningPlayer(Bukkit.getOfflinePlayer) on the tick thread");

        String tablist = Files.readString(Path.of(
                "src/main/java/com/bx/ultimateDonutSmp2/managers/TablistManager.java")).replace("\r\n", "\n");
        int storedSyncIdx = tablist.indexOf("private SkinTexture resolveSkinsRestorerStoredTextureSync(");
        assertTrue(storedSyncIdx >= 0);
        String storedSyncHead = tablist.substring(storedSyncIdx, Math.min(tablist.length(), storedSyncIdx + 200));
        assertTrue(storedSyncHead.contains("Bukkit.isPrimaryThread()"),
                "resolveSkinsRestorerStoredTextureSync must bail out on the primary thread");

        String playerSkin = Files.readString(Path.of(
                "src/main/java/com/bx/ultimateDonutSmp2/managers/PlayerSkinManager.java")).replace("\r\n", "\n");
        int resolveIdx = playerSkin.indexOf("public SkinTexture resolveSkinTexture(");
        int asyncIdx = playerSkin.indexOf("public void resolveSkinTextureAsync(");
        assertTrue(resolveIdx >= 0 && asyncIdx > resolveIdx);
        String resolveBody = playerSkin.substring(resolveIdx, asyncIdx);
        assertTrue(resolveBody.contains("!isPrimaryThread()") && playerSkin.contains("Bukkit.isPrimaryThread()"),
                "PlayerSkinManager.resolveSkinTexture must guard blocking SkinsRestorer/OfflinePlayer lookups");
    }

    @Test
    void resolveSkinTextureHandlesMinimalServerProxyReturningNullForPrimaryThread() throws Exception {
        previousServer = Bukkit.getServer();
        serverReplaced = true;
        Server minimalServer = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (proxy, method, args) -> null
        );
        setBukkitServer(minimalServer);

        PlayerSkinManager skinManager = new PlayerSkinManager(null, Path.of("target/test-skins-" + UUID.randomUUID()).toFile());
        assertNull(skinManager.resolveSkinTexture(UUID.randomUUID(), "Steve"));
    }

    private void installPrimaryThreadServer(AtomicInteger asyncCalls) throws Exception {
        previousServer = Bukkit.getServer();
        serverReplaced = true;

        PluginManager pm = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (proxy, method, args) -> "isPluginEnabled".equals(method.getName()) ? Boolean.TRUE : null
        );
        BukkitScheduler bukkitScheduler = (BukkitScheduler) Proxy.newProxyInstance(
                BukkitScheduler.class.getClassLoader(),
                new Class<?>[]{BukkitScheduler.class},
                (proxy, method, args) -> {
                    if ("runTaskAsynchronously".equals(method.getName())) {
                        asyncCalls.incrementAndGet();
                        asyncTasks.add((Runnable) args[1]);
                    }
                    return null;
                }
        );
        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isPrimaryThread" -> Boolean.TRUE;
                    case "getPluginManager" -> pm;
                    case "getScheduler" -> bukkitScheduler;
                    case "getPlayer", "getPlayerExact" -> null;
                    case "getLogger" -> java.util.logging.Logger.getAnonymousLogger();
                    default -> null;
                }
        );
        setBukkitServer(server);
    }

    private void installPluginInstance(UltimateDonutSmp2 plugin) throws Exception {
        previousPlugin = UltimateDonutSmp2.getInstance();
        pluginReplaced = true;
        setPluginInstance(plugin);
    }

    private static void setBukkitServer(Server server) throws Exception {
        Field field = Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        field.set(null, server);
    }

    private static void setPluginInstance(UltimateDonutSmp2 plugin) throws Exception {
        Field field = UltimateDonutSmp2.class.getDeclaredField("instance");
        field.setAccessible(true);
        field.set(null, plugin);
    }

    @SuppressWarnings("unchecked")
    private static <T> T allocate(Class<T> type) throws Exception {
        ReflectionFactory rf = ReflectionFactory.getReflectionFactory();
        return (T) rf.newConstructorForSerialization(type, Object.class.getDeclaredConstructor()).newInstance();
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
