package com.bx.ultimateDonutSmp2.migration;

import com.bx.ultimateDonutSmp2.utils.YamlLines;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An update must not switch something on for a server that is already running. */
class UpdatedServerDefaultsTest {

    private static final Path RESOURCES = Path.of("src/main/resources");

    @Test
    void everyEntryIsASettingWhoseShippedValueIsAnotherOne() throws Exception {
        Map<String, String> values = UpdatedServerDefaults.bundled().values();
        assertFalse(values.isEmpty());
        for (Map.Entry<String, String> entry : values.entrySet()) {
            int split = entry.getKey().indexOf(".yml.") + ".yml".length();
            String file = entry.getKey().substring(0, split);
            String path = entry.getKey().substring(split + 1);
            List<String> lines = Files.readAllLines(RESOURCES.resolve(file));
            YamlLines.Node node = YamlLines.index(lines).get(path);
            assertNotNull(node, entry.getKey());
            assertFalse(node.sectionSyntax() || node.blockScalar(), entry.getKey());
            assertNotEquals(YamlLines.value(lines.get(node.lineIndex())).trim(), entry.getValue().trim(),
                    entry.getKey());
        }
    }

    @Test
    void onlyTheListedValuesChange() {
        UpdatedServerDefaults defaults = new UpdatedServerDefaults(List.of(
                "config.yml:",
                "  TAX:",
                "    PERCENT: 0",
                "    TEXT: ''",
                "other.yml:",
                "  TAX:",
                "    WORLD: here"));
        List<String> shipped = List.of(
                "TAX:",
                "  # In percent",
                "  PERCENT: 2 # of the price",
                "  TEXT: 'a: b'",
                "  WORLD: there",
                "PERCENT: 7");

        assertEquals(List.of(
                "TAX:",
                "  # In percent",
                "  PERCENT: 0",
                "  TEXT: ''",
                "  WORLD: there",
                "PERCENT: 7"), defaults.applyTo("config.yml", shipped));
        assertSame(shipped, defaults.applyTo("menus.yml", shipped));
    }

    @Test
    void newServersTeleportRightAwayAndPayShardsToEverybodyOnline() throws Exception {
        YamlConfiguration rtp = load("rtp.yml");
        assertFalse(rtp.getBoolean("RTP-PICKER-MENU.ENABLED", true));
        assertEquals("overworld", rtp.getString("SETTINGS.DEFAULT-WORLD"));

        YamlConfiguration config = load("config.yml");
        for (String type : List.of("HOME", "RTP", "TPA", "TPAHERE")) {
            assertEquals(0, config.getInt("TELEPORT-WARMUP." + type, -1), type);
        }
        assertTrue(config.getBoolean("SHARDS.SERVER-WIDE.ENABLED"));
        assertEquals(10, config.getInt("SHARDS.SERVER-WIDE.INTERVAL-MINUTES"));
        assertEquals(1, config.getInt("SHARDS.SERVER-WIDE.AMOUNT"));
        assertEquals("", config.getString("SHARDS.SERVER-WIDE.REQUIRED-PERMISSION"));
        assertFalse(config.getBoolean("SHARDS.SERVER-WIDE.SKIP-AFK-PLAYERS", true));
        assertEquals(0, config.getInt("SETTINGS.KILL-SHARD-REWARD", -1));
        assertFalse(config.getBoolean("SHARDS.CUBOIDS.SETUP-CREATES-SPAWN-REGION", true));
    }

    private static YamlConfiguration load(String file) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.load(RESOURCES.resolve(file).toFile());
        return configuration;
    }
}
