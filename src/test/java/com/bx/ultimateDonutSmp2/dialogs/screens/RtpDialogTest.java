package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogActions;
import com.bx.ultimateDonutSmp2.dialogs.DialogConfig;
import com.bx.ultimateDonutSmp2.dialogs.DialogSession;
import com.bx.ultimateDonutSmp2.dialogs.DialogText;
import com.bx.ultimateDonutSmp2.managers.CombatManager;
import com.bx.ultimateDonutSmp2.managers.ConfigManager;
import com.bx.ultimateDonutSmp2.managers.PingManager;
import com.bx.ultimateDonutSmp2.managers.RTPManager;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RtpDialogTest {

    @Test
    void resolveChoicesReadsOverworldNetherAndTheEndFromShippedDialogYml() throws Exception {
        YamlConfiguration dialog = YamlConfiguration.loadConfiguration(new File("src/main/resources/dialog.yml"));
        YamlConfiguration rtp = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));

        RtpDialog screen = createScreen(dialog, rtp, StubRtpManager.create(), null);
        List<RtpDialog.WorldChoice> choices = screen.resolveChoices(false);

        assertEquals(3, choices.size());
        assertEquals("OVERWORLD", choices.get(0).id());
        assertEquals("world", choices.get(0).world());
        assertEquals("NETHER", choices.get(1).id());
        assertEquals("world_nether", choices.get(1).world());
        assertEquals("THE_END", choices.get(2).id());
        assertEquals("world_the_end", choices.get(2).world());
    }

    @Test
    void resolveChoicesFallsBackToDefaultsWhenButtonsSectionIsMissing() throws Exception {
        YamlConfiguration dialog = new YamlConfiguration();
        YamlConfiguration rtp = new YamlConfiguration();

        RtpDialog screen = createScreen(dialog, rtp, StubRtpManager.create(), null);
        List<RtpDialog.WorldChoice> choices = screen.resolveChoices(false);

        assertEquals(3, choices.size());
        assertEquals(List.of("OVERWORLD", "NETHER", "THE_END"),
                choices.stream().map(RtpDialog.WorldChoice::id).toList());
    }

    @Test
    void resolveChoicesRespectsDialogAndRtpMenuEnabledFlags() throws Exception {
        YamlConfiguration dialog = YamlConfiguration.loadConfiguration(new File("src/main/resources/dialog.yml"));
        YamlConfiguration rtp = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        rtp.set("RTP-PICKER-MENU.BUTTONS.THE_END.ENABLED", false);
        dialog.set("RTP-SCREEN.BUTTONS.NETHER.ENABLED", false);

        RtpDialog screen = createScreen(dialog, rtp, StubRtpManager.create(), null);
        List<RtpDialog.WorldChoice> visible = screen.resolveChoices(false);

        assertEquals(List.of("OVERWORLD"), visible.stream().map(RtpDialog.WorldChoice::id).toList());
    }

    @Test
    void replacePlaceholdersMatchesRtpMenuValues() throws Exception {
        YamlConfiguration dialog = YamlConfiguration.loadConfiguration(new File("src/main/resources/dialog.yml"));
        YamlConfiguration rtp = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));

        StubRtpManager rtpManager = StubRtpManager.create();
        rtpManager.playersInWorld = 12;
        rtpManager.minRadius = 500;
        rtpManager.maxRadius = 5000;
        rtpManager.cooldown = 30;
        rtpManager.requiredPlaytimeHours = 5.0;
        rtpManager.describedWorld = "Nether";

        RtpDialog screen = createScreen(dialog, rtp, rtpManager, null);
        FakePlayer player = new FakePlayer();
        RtpDialog.WorldChoice nether = screen.resolveChoices(false).get(1);

        String resolved = screen.replacePlaceholders(player.proxy(), nether, nether.tooltip());
        assertTrue(resolved.contains("12"), resolved);
        assertTrue(resolved.contains("500-5000"), resolved);
        assertTrue(resolved.contains("30s"), resolved);
        assertTrue(resolved.contains("5.0 hours"), resolved);

        rtpManager.requiredPlaytimeHours = 0.0;
        String resolvedNone = screen.replacePlaceholders(player.proxy(), nether, "{required_playtime} {status} {world} {ping}");
        assertEquals("None &aEnabled Nether 42", resolvedNone);
    }

    @Test
    void openReturnsFalseWithoutPrefetchWhenAllChoicesAreDisabled() throws Exception {
        YamlConfiguration dialog = YamlConfiguration.loadConfiguration(new File("src/main/resources/dialog.yml"));
        dialog.set("RTP-SCREEN.BUTTONS.OVERWORLD.ENABLED", false);
        dialog.set("RTP-SCREEN.BUTTONS.NETHER.ENABLED", false);
        dialog.set("RTP-SCREEN.BUTTONS.THE_END.ENABLED", false);
        YamlConfiguration rtp = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        StubRtpManager rtpManager = StubRtpManager.create();
        RtpDialog screen = createScreen(dialog, rtp, rtpManager, null);

        assertFalse(screen.open(new FakePlayer().proxy()));
        assertEquals(0, rtpManager.prefetchCalls.get());
    }

    @Test
    void bedrockLabelsStripBlockSpritesAndColorCodesCleanly() {
        Component overworld = DialogText.bedrockLabel(DialogText.of("<item:block/grass_block_side> &#4B72FFOverworld", null));
        Component nether = DialogText.bedrockLabel(DialogText.of("<item:block/netherrack> &#FF4B4BNether", null));
        Component theEnd = DialogText.bedrockLabel(DialogText.of("<item:block/end_stone> &#A84BFFThe End", null));

        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
        assertEquals("Overworld", plain.serialize(overworld));
        assertEquals("Nether", plain.serialize(nether));
        assertEquals("The End", plain.serialize(theEnd));
    }

    @Test
    void clickingWorldActionClosesDialogAndQueuesTeleportForConfiguredWorld() throws Exception {
        YamlConfiguration dialog = YamlConfiguration.loadConfiguration(new File("src/main/resources/dialog.yml"));
        YamlConfiguration rtp = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        StubRtpManager rtpManager = StubRtpManager.create();
        RtpDialog screen = createScreen(dialog, rtp, rtpManager, null);
        FakePlayer player = new FakePlayer();

        assertTrue(screen.handle(player.proxy(), DialogActions.RTP_WORLD + "overworld", null));
        assertTrue(screen.handle(player.proxy(), DialogActions.RTP_WORLD + "nether", null));
        assertTrue(screen.handle(player.proxy(), DialogActions.RTP_WORLD + "the_end", null));
        assertFalse(screen.handle(player.proxy(), "unrelated_action", null));

        assertEquals(List.of("world", "world_nether", "world_the_end"), rtpManager.queuedSelectors);
    }

    @Test
    void clickingWorldActionBlocksTeleportWhenPlayerIsInCombat() throws Exception {
        YamlConfiguration dialog = YamlConfiguration.loadConfiguration(new File("src/main/resources/dialog.yml"));
        YamlConfiguration rtp = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        StubRtpManager rtpManager = StubRtpManager.create();
        StubCombatManager combat = StubCombatManager.create(true);
        RtpDialog screen = createScreen(dialog, rtp, rtpManager, combat);
        FakePlayer player = new FakePlayer();

        assertTrue(screen.handle(player.proxy(), DialogActions.RTP_WORLD + "overworld", null));
        assertTrue(rtpManager.queuedSelectors.isEmpty(), "combat check must stop the teleport");
        assertEquals(1, player.messages.size());
    }

    @Test
    void clickingExplicitlyDisabledDialogChoiceSendsDestinationClosed() throws Exception {
        YamlConfiguration dialog = YamlConfiguration.loadConfiguration(new File("src/main/resources/dialog.yml"));
        dialog.set("RTP-SCREEN.BUTTONS.THE_END.ENABLED", false);
        YamlConfiguration rtp = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        StubRtpManager rtpManager = StubRtpManager.create();
        RtpDialog screen = createScreen(dialog, rtp, rtpManager, null);
        FakePlayer player = new FakePlayer();

        assertTrue(screen.handle(player.proxy(), DialogActions.RTP_WORLD + "the_end", null));
        assertTrue(rtpManager.queuedSelectors.isEmpty());
        assertEquals(1, player.messages.size());
    }

    private static RtpDialog createScreen(
            YamlConfiguration dialogYml,
            YamlConfiguration rtpYml,
            StubRtpManager rtpManager,
            CombatManager combatManager
    ) throws Exception {
        Constructor<Object> objectConstructor = Object.class.getConstructor();
        ReflectionFactory rf = ReflectionFactory.getReflectionFactory();
        UltimateDonutSmp2 plugin = (UltimateDonutSmp2) rf
                .newConstructorForSerialization(UltimateDonutSmp2.class, objectConstructor)
                .newInstance();

        ConfigManager configManager = new ConfigManager(plugin);
        setField(configManager, "dialog", dialogYml);
        setField(configManager, "rtp", rtpYml);
        setField(configManager, "config", new YamlConfiguration());

        setField(plugin, "configManager", configManager);
        setField(plugin, "rtpManager", rtpManager);
        setField(plugin, "combatManager", combatManager);

        PingManager pingManager = (PingManager) rf
                .newConstructorForSerialization(PingManager.class, objectConstructor)
                .newInstance();
        setField(pingManager, "pingCache", new java.util.concurrent.ConcurrentHashMap<>());
        setField(plugin, "pingManager", pingManager);

        return new RtpDialog(plugin, new DialogConfig(plugin), new DialogSession.Store());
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

    private static final class StubRtpManager extends RTPManager {
        boolean enabled;
        int playersInWorld;
        int minRadius;
        int maxRadius;
        int cooldown;
        double requiredPlaytimeHours;
        String describedWorld;
        List<String> queuedSelectors;
        AtomicInteger prefetchCalls;

        StubRtpManager() {
            super(null);
        }

        static StubRtpManager create() throws Exception {
            ReflectionFactory rf = ReflectionFactory.getReflectionFactory();
            StubRtpManager stub = (StubRtpManager) rf
                    .newConstructorForSerialization(StubRtpManager.class, Object.class.getConstructor())
                    .newInstance();
            stub.enabled = true;
            stub.describedWorld = "Overworld";
            stub.queuedSelectors = new ArrayList<>();
            stub.prefetchCalls = new AtomicInteger();
            return stub;
        }

        @Override
        public boolean isEnabled() {
            return enabled;
        }

        @Override
        public void prefetchMenuDestinations() {
            prefetchCalls.incrementAndGet();
        }

        @Override
        public String resolveWorldSelector(String selector) {
            return selector;
        }

        @Override
        public SearchSettings getWorldSearchSettings(String worldName) {
            return new SearchSettings(worldName, minRadius, maxRadius, 0, 0, 64, 128, 1);
        }

        @Override
        public double getWorldRequiredPlaytimeHours(String worldName) {
            return requiredPlaytimeHours;
        }

        @Override
        public int getPlayersInWorld(String worldName) {
            return playersInWorld;
        }

        @Override
        public int getPlayerCooldownSeconds(Player player, String worldName) {
            return cooldown;
        }

        @Override
        public String describeWorld(String worldName) {
            return describedWorld;
        }

        @Override
        public boolean queueCommandTeleport(Player player, String selector) {
            queuedSelectors.add(selector);
            return true;
        }
    }

    private static final class StubCombatManager extends CombatManager {
        boolean inCombat;

        StubCombatManager() {
            super(null);
        }

        static StubCombatManager create(boolean inCombat) throws Exception {
            ReflectionFactory rf = ReflectionFactory.getReflectionFactory();
            StubCombatManager stub = (StubCombatManager) rf
                    .newConstructorForSerialization(StubCombatManager.class, Object.class.getConstructor())
                    .newInstance();
            stub.inCombat = inCombat;
            return stub;
        }

        @Override
        public boolean isInCombat(UUID playerId) {
            return inCombat;
        }

        @Override
        public String getBlockMessage() {
            return "&cYou cannot do that while in combat.";
        }
    }

    private static final class FakePlayer {
        final UUID uuid = UUID.randomUUID();
        final List<String> messages = new ArrayList<>();
        private final Player proxy;

        FakePlayer() {
            Inventory top = (Inventory) Proxy.newProxyInstance(
                    Inventory.class.getClassLoader(),
                    new Class<?>[]{Inventory.class},
                    (p, m, a) -> null
            );
            InventoryView view = (InventoryView) Proxy.newProxyInstance(
                    InventoryView.class.getClassLoader(),
                    new Class<?>[]{InventoryView.class},
                    (p, m, a) -> "getTopInventory".equals(m.getName()) ? top : null
            );
            this.proxy = (Player) Proxy.newProxyInstance(
                    Player.class.getClassLoader(),
                    new Class<?>[]{Player.class, Audience.class},
                    (p, method, args) -> switch (method.getName()) {
                        case "getUniqueId" -> uuid;
                        case "getName" -> "Tester";
                        case "getPing" -> 42;
                        case "isOnline" -> true;
                        case "getOpenInventory" -> view;
                        case "sendMessage" -> {
                            if (args != null && args.length > 0 && args[0] != null) {
                                messages.add(String.valueOf(args[0]));
                            }
                            yield null;
                        }
                        case "equals" -> p == args[0];
                        case "hashCode" -> System.identityHashCode(p);
                        default -> null;
                    }
            );
        }

        Player proxy() {
            return proxy;
        }
    }
}
