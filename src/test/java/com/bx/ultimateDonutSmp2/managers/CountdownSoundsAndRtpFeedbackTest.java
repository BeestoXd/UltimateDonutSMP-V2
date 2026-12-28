package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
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

class CountdownSoundsAndRtpFeedbackTest {

    @Test
    void shippedSoundsYmlUsesPlingAndExperienceOrbForAllCountdowns() throws Exception {
        YamlConfiguration sounds = YamlConfiguration.loadConfiguration(new File("src/main/resources/sounds.yml"));

        String[] tickKeys = {
                "TELEPORT.COUNTDOWN",
                "GROUP-RTP.COUNTDOWN",
                "DUELS.START-COUNTDOWN.PER-SECOND.5",
                "DUELS.START-COUNTDOWN.PER-SECOND.4",
                "DUELS.START-COUNTDOWN.PER-SECOND.3",
                "DUELS.START-COUNTDOWN.PER-SECOND.2",
                "DUELS.START-COUNTDOWN.PER-SECOND.1",
                "PVP.MATCH-COUNTDOWN",
                "PVP.RESPAWN-COUNTDOWN"
        };
        for (String key : tickKeys) {
            String value = sounds.getString(key, "");
            assertTrue(value.matches("minecraft:block\\.note_block\\.pling\\|[0-9.]+\\|[0-9.]+"),
                    key + " -> " + value);
        }

        String[] finishKeys = {
                "TELEPORT.SUCCESS",
                "DUELS.START-COUNTDOWN.START-SOUND",
                "PVP.MATCH-START",
                "PVP.RESPAWN-READY",
                "RTP.SEARCH-FOUND"
        };
        for (String key : finishKeys) {
            String value = sounds.getString(key, "");
            assertTrue(value.matches("minecraft:entity\\.experience_orb\\.pickup\\|[0-9.]+\\|[0-9.]+"),
                    key + " -> " + value);
        }

        assertFalse(sounds.contains("ENTITY-SWEEP.COUNTDOWN"), "clearlag countdown stays silent");

        String wiki = Files.readString(Path.of("docs/wiki/Config-sounds.yml.md"));
        assertTrue(wiki.contains("`TELEPORT.COUNTDOWN`"));
        assertTrue(wiki.contains("`PVP.MATCH-COUNTDOWN`"));
        assertFalse(wiki.contains("minecraft:entity.enderman.teleport"));
    }

    @Test
    void migrateCountdownSoundsUpgradesOldDefaultsWithoutTouchingCustomOrMutedEntries() {
        YamlConfiguration sounds = new YamlConfiguration();
        sounds.set("TELEPORT.COUNTDOWN", "minecraft:entity.enderman.teleport|1.0|1.0");
        sounds.set("GROUP-RTP.COUNTDOWN", "minecraft:block.note_block.hat|0.9|1.5");
        sounds.set("DUELS.START-COUNTDOWN.PER-SECOND.5", "minecraft:block.note_block.hat|1.0|1.0");
        sounds.set("DUELS.START-COUNTDOWN.PER-SECOND.1", "minecraft:block.note_block.bell|1.0|1.0");
        sounds.set("DUELS.START-COUNTDOWN.START-SOUND", "");

        assertTrue(ConfigManager.migrateCountdownSounds(sounds));
        assertEquals("minecraft:block.note_block.pling|0.9|1.0", sounds.getString("TELEPORT.COUNTDOWN"));
        assertEquals("minecraft:block.note_block.pling|0.9|1.1", sounds.getString("GROUP-RTP.COUNTDOWN"));
        assertEquals("minecraft:block.note_block.pling|0.9|0.8", sounds.getString("DUELS.START-COUNTDOWN.PER-SECOND.5"));
        assertEquals("minecraft:block.note_block.bell|1.0|1.0", sounds.getString("DUELS.START-COUNTDOWN.PER-SECOND.1"),
                "custom admin sound must not be overwritten");
        assertEquals("", sounds.getString("DUELS.START-COUNTDOWN.START-SOUND"),
                "explicit mute must stay silent");
        assertFalse(ConfigManager.migrateCountdownSounds(sounds), "second pass should be a no-op");
    }

    @Test
    void missingCountdownSoundKeysFallBackWhileExplicitMuteStaysSilent() throws Exception {
        YamlConfiguration sounds = new YamlConfiguration();
        sounds.set("PVP.MATCH-COUNTDOWN", "");

        ConfigManager manager = new ConfigManager(null);
        Field soundsField = ConfigManager.class.getDeclaredField("sounds");
        soundsField.setAccessible(true);
        soundsField.set(manager, sounds);

        assertEquals("", manager.getSound("PVP.MATCH-COUNTDOWN"), "explicit mute must stay silent");
        assertEquals("minecraft:block.note_block.pling|0.9|1.0", manager.getSound("TELEPORT.COUNTDOWN"));
        assertEquals("minecraft:block.note_block.pling|0.9|1.1", manager.getSound("GROUP-RTP.COUNTDOWN"));
        assertEquals("minecraft:block.note_block.pling|0.9|1.0", manager.getSound("DUELS.START-COUNTDOWN.PER-SECOND.6"));
        assertEquals("minecraft:entity.experience_orb.pickup|1.0|1.5", manager.getSound("PVP.MATCH-START"));
        assertEquals("", manager.getSound("ENTITY-SWEEP.COUNTDOWN"));
    }

    @Test
    void rtpSearchingFeedbackSendsChatAndActionBarAndRefreshesActionBarOnlyOnTicks() throws Exception {
        YamlConfiguration rtpYml = YamlConfiguration.loadConfiguration(new File("src/main/resources/rtp.yml"));
        RTPManager rtpManager = createRtpManager(rtpYml);

        List<String> chatMessages = new ArrayList<>();
        List<String> actionBars = new ArrayList<>();
        Player player = fakePlayerWithActionBar(chatMessages, actionBars);

        rtpManager.sendSearchingFeedback(player, "world_nether", true);
        assertEquals(1, chatMessages.size(), "initial searching feedback must notify in chat");
        assertTrue(chatMessages.getFirst().contains("Nether"), chatMessages.getFirst());
        assertEquals(1, actionBars.size(), "initial searching feedback must show on the action bar");
        assertTrue(actionBars.getFirst().contains("Nether"), actionBars.getFirst());

        rtpManager.sendSearchingFeedback(player, "world_nether", false);
        assertEquals(1, chatMessages.size(), "periodic refresh must not spam chat");
        assertEquals(2, actionBars.size(), "periodic refresh updates the action bar");
    }

    @Test
    void blankSearchingMessageStaysSilent() throws Exception {
        YamlConfiguration rtpYml = new YamlConfiguration();
        rtpYml.set("MESSAGES.SEARCHING", "");
        RTPManager rtpManager = createRtpManager(rtpYml);

        List<String> chatMessages = new ArrayList<>();
        List<String> actionBars = new ArrayList<>();
        Player player = fakePlayerWithActionBar(chatMessages, actionBars);

        rtpManager.sendSearchingFeedback(player, "world", true);
        assertTrue(chatMessages.isEmpty());
        assertTrue(actionBars.isEmpty());
    }

    private static RTPManager createRtpManager(YamlConfiguration rtpYml) throws Exception {
        Constructor<Object> objectConstructor = Object.class.getConstructor();
        ReflectionFactory rf = ReflectionFactory.getReflectionFactory();
        UltimateDonutSmp2 plugin = (UltimateDonutSmp2) rf
                .newConstructorForSerialization(UltimateDonutSmp2.class, objectConstructor)
                .newInstance();

        ConfigManager configManager = new ConfigManager(plugin);
        setField(configManager, "rtp", rtpYml);
        setField(configManager, "config", new YamlConfiguration());
        setField(plugin, "configManager", configManager);

        PlayerDataManager playerDataManager = (PlayerDataManager) rf
                .newConstructorForSerialization(PlayerDataManager.class, objectConstructor)
                .newInstance();
        setField(playerDataManager, "cache", new java.util.concurrent.ConcurrentHashMap<>());
        setField(plugin, "playerDataManager", playerDataManager);

        RTPManager rtpManager = (RTPManager) rf
                .newConstructorForSerialization(RTPManager.class, objectConstructor)
                .newInstance();
        setField(rtpManager, "plugin", plugin);
        setField(rtpManager, "configuredDestinations", List.of(
                new RTPManager.RTPDestination("OVERWORLD", 11, Material.GRASS_BLOCK, "&#4B72FFOverworld", List.of(), "world", true),
                new RTPManager.RTPDestination("NETHER", 13, Material.NETHERRACK, "&#FF4B4BNether", List.of(), "world_nether", true)
        ));
        setField(rtpManager, "menuDestinations", List.of());
        return rtpManager;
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

    private static Player fakePlayerWithActionBar(List<String> chatMessages, List<String> actionBars) {
        UUID uuid = UUID.randomUUID();
        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class, Audience.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "getName" -> "Tester";
                    case "isOnline" -> true;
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
                    default -> null;
                }
        );
    }
}
