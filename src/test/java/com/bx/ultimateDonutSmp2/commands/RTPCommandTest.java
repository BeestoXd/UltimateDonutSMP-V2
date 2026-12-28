package com.bx.ultimateDonutSmp2.commands;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogManager;
import com.bx.ultimateDonutSmp2.managers.ConfigManager;
import com.bx.ultimateDonutSmp2.managers.RTPManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RTPCommandTest {

    private UltimateDonutSmp2 createMockPlugin(YamlConfiguration rtpConfig) throws Exception {
        Constructor<Object> objectConstructor = Object.class.getConstructor();
        ReflectionFactory reflectionFactory = ReflectionFactory.getReflectionFactory();
        Constructor<?> newConstructor = reflectionFactory.newConstructorForSerialization(UltimateDonutSmp2.class, objectConstructor);
        UltimateDonutSmp2 plugin = (UltimateDonutSmp2) newConstructor.newInstance();

        ConfigManager configManager = new ConfigManager(plugin);
        Field rtpField = ConfigManager.class.getDeclaredField("rtp");
        rtpField.setAccessible(true);
        rtpField.set(configManager, rtpConfig);

        Field configField = ConfigManager.class.getDeclaredField("config");
        configField.setAccessible(true);
        configField.set(configManager, new YamlConfiguration());

        Field dialogField = ConfigManager.class.getDeclaredField("dialog");
        dialogField.setAccessible(true);
        dialogField.set(configManager, new YamlConfiguration());

        Field cmField = UltimateDonutSmp2.class.getDeclaredField("configManager");
        cmField.setAccessible(true);
        cmField.set(plugin, configManager);

        return plugin;
    }

    @Test
    void menuEnabledDefaultsToTrueWhenUnset() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        UltimateDonutSmp2 plugin = createMockPlugin(config);
        RTPCommand command = new RTPCommand(plugin);

        assertTrue(command.isMenuEnabled(), "RTP menu should be enabled by default when unconfigured");
    }

    @Test
    void menuEnabledReflectsConfigSetting() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("RTP-PICKER-MENU.ENABLED", false);
        UltimateDonutSmp2 plugin = createMockPlugin(config);
        RTPCommand command = new RTPCommand(plugin);

        assertFalse(command.isMenuEnabled(), "RTP menu should be disabled when configured as false");

        config.set("RTP-PICKER-MENU.ENABLED", true);
        assertTrue(command.isMenuEnabled(), "RTP menu should be enabled when configured as true");
    }

    @Test
    void newServersSearchRightAwayAndTheMenuIsDocumented() throws Exception {
        YamlConfiguration shipped = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        assertFalse(shipped.getBoolean("RTP-PICKER-MENU.ENABLED", true), "/rtp should not open the menu on a new server");

        String wiki = Files.readString(Path.of("docs/wiki/Config-rtp.yml.md"));
        assertTrue(wiki.contains("RTP-PICKER-MENU.ENABLED"), "docs/wiki/Config-rtp.yml.md must document RTP-PICKER-MENU.ENABLED");
    }

    @Test
    void noArgFallsBackToDefaultWorldWhenRtpDialogIsDisabled() throws Exception {
        YamlConfiguration rtp = new YamlConfiguration();
        rtp.set("SETTINGS.DEFAULT-WORLD", "overworld");
        rtp.set("RTP-PICKER-MENU.ENABLED", false);

        UltimateDonutSmp2 plugin = createMockPlugin(rtp);
        YamlConfiguration dialog = new YamlConfiguration();
        dialog.set("ENABLED", true);
        dialog.set("SCREENS.RTP", false);
        Field dialogField = ConfigManager.class.getDeclaredField("dialog");
        dialogField.setAccessible(true);
        dialogField.set(plugin.getConfigManager(), dialog);

        StubRtpManager rtpManager = StubRtpManager.create();
        Field rtpManagerField = UltimateDonutSmp2.class.getDeclaredField("rtpManager");
        rtpManagerField.setAccessible(true);
        rtpManagerField.set(plugin, rtpManager);

        DialogManager dialogManager = new DialogManager(plugin);
        Field dialogManagerField = UltimateDonutSmp2.class.getDeclaredField("dialogManager");
        dialogManagerField.setAccessible(true);
        dialogManagerField.set(plugin, dialogManager);

        RTPCommand command = new RTPCommand(plugin);
        assertTrue(command.onCommand(fakePlayer(), null, "rtp", new String[0]));
        assertEquals(List.of("overworld"), rtpManager.queuedSelectors);
    }

    @Test
    void worldArgumentBypassesRtpDialogAndQueuesDirectly() throws Exception {
        YamlConfiguration rtp = new YamlConfiguration();
        rtp.set("SETTINGS.DEFAULT-WORLD", "overworld");
        rtp.set("RTP-PICKER-MENU.ENABLED", true);

        UltimateDonutSmp2 plugin = createMockPlugin(rtp);
        YamlConfiguration dialog = new YamlConfiguration();
        dialog.set("ENABLED", true);
        dialog.set("SCREENS.RTP", true);
        Field dialogField = ConfigManager.class.getDeclaredField("dialog");
        dialogField.setAccessible(true);
        dialogField.set(plugin.getConfigManager(), dialog);

        StubRtpManager rtpManager = StubRtpManager.create();
        Field rtpManagerField = UltimateDonutSmp2.class.getDeclaredField("rtpManager");
        rtpManagerField.setAccessible(true);
        rtpManagerField.set(plugin, rtpManager);

        DialogManager dialogManager = new DialogManager(plugin);
        Field dialogManagerField = UltimateDonutSmp2.class.getDeclaredField("dialogManager");
        dialogManagerField.setAccessible(true);
        dialogManagerField.set(plugin, dialogManager);

        RTPCommand command = new RTPCommand(plugin);
        assertTrue(command.onCommand(fakePlayer(), null, "rtp", new String[]{"nether"}));
        assertEquals(List.of("nether"), rtpManager.queuedSelectors);
    }

    private static Player fakePlayer() {
        UUID uuid = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (p, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "getName" -> "Tester";
                    case "isOnline" -> true;
                    default -> null;
                }
        );
    }

    private static final class StubRtpManager extends RTPManager {
        List<String> queuedSelectors;

        StubRtpManager() {
            super(null);
        }

        static StubRtpManager create() throws Exception {
            ReflectionFactory rf = ReflectionFactory.getReflectionFactory();
            StubRtpManager stub = (StubRtpManager) rf
                    .newConstructorForSerialization(StubRtpManager.class, Object.class.getConstructor())
                    .newInstance();
            stub.queuedSelectors = new ArrayList<>();
            return stub;
        }

        @Override
        public boolean isEnabled() {
            return true;
        }

        @Override
        public boolean hasMenuDestinations() {
            return false;
        }

        @Override
        public boolean queueCommandTeleport(Player player, String selector) {
            queuedSelectors.add(selector);
            return true;
        }
    }
}
