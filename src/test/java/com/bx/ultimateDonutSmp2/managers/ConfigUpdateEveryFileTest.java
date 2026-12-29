package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.YamlLines;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An update of a file that misses some settings: everything the owner has stays as it is, and what
 * is missing is added at the right place, however the file is written.
 */
class ConfigUpdateEveryFileTest {

    static List<File> files() {
        return Stream.concat(Stream.of(new File("src/main/resources").listFiles()),
                        Stream.of(new File("src/main/resources/languages/de_DE.yml")))
                .filter(file -> file.getName().endsWith(".yml") && !List.of("plugin.yml", "renamed-settings.yml",
                        "updated-server-defaults.yml").contains(file.getName()))
                .sorted().toList();
    }

    @ParameterizedTest
    @MethodSource("files")
    void completesTheFileAndKeepsWhatIsThere(File file) throws Exception {
        List<String> shipped = Files.readAllLines(file.toPath());
        for (String style : List.of("shipped", "bukkit", "four spaces", "names in quotes", "one line")) {
            List<String> lines = incomplete(shipped, style, new Random(file.getName().hashCode()));
            Map<List<String>, Object> before = values(lines);

            merge(file.getName(), lines, shipped);

            Map<List<String>, Object> after = values(lines);
            before.forEach((path, value) -> {
                if (value != null) {
                    assertEquals(value, after.get(path), style + ": " + path);
                }
            });
            if (!style.equals("one line")) {
                values(shipped).forEach((path, value) -> {
                    if (value != null) {
                        assertTrue(after.containsKey(path) || isLeftOut(file.getName(), path),
                                style + ": " + path + " is missing");
                    }
                });
            }
            List<String> again = new ArrayList<>(lines);
            assertEquals(0, merge(file.getName(), again, shipped), style + ": the next start changes it again");
            assertEquals(lines, again);
        }
    }

    /** The file as an owner might have it, without some of its settings. */
    private static List<String> incomplete(List<String> shipped, String style, Random random) {
        if (style.equals("shipped")) {
            List<String> lines = new ArrayList<>(shipped);
            for (int count = 0; count < 20 && YamlLines.nodes(lines).size() > 3; count++) {
                List<YamlLines.Node> nodes = YamlLines.nodes(lines);
                YamlLines.Node node = nodes.get(random.nextInt(nodes.size()));
                lines.subList(YamlLines.commentStart(lines, node.lineIndex()), YamlLines.end(lines, node)).clear();
            }
            return lines;
        }
        Map<String, Object> tree = new Yaml().load(String.join("\n", shipped));
        removeSome(tree, random);
        if (tree.isEmpty()) {
            return new ArrayList<>();
        }
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(style.equals("one line")
                ? DumperOptions.FlowStyle.AUTO : DumperOptions.FlowStyle.BLOCK);
        options.setIndent(style.equals("four spaces") ? 4 : 2);
        if (style.equals("names in quotes")) {
            options.setDefaultScalarStyle(DumperOptions.ScalarStyle.DOUBLE_QUOTED);
        }
        return new ArrayList<>(new Yaml(options).dump(tree).lines().toList());
    }

    @SuppressWarnings("unchecked")
    private static void removeSome(Map<String, Object> section, Random random) {
        for (Object key : new ArrayList<>(section.keySet())) {
            if (random.nextInt(8) == 0) {
                section.remove(key);
            } else if (section.get(key) instanceof Map<?, ?> child && !child.isEmpty()) {
                removeSome((Map<String, Object>) child, random);
                if (child.isEmpty()) {
                    section.remove(key);
                }
            }
        }
    }

    private static boolean isLeftOut(String file, List<String> path) {
        for (int length = 1; length <= path.size(); length++) {
            if (ConfigManager.isUserManagedBundledPath(file, String.join(".", path.subList(0, length)))) {
                return true;
            }
        }
        return false;
    }

    private static Map<List<String>, Object> values(List<String> lines) {
        Map<List<String>, Object> values = new LinkedHashMap<>();
        collect(new Yaml().load(String.join("\n", lines)), List.of(), values);
        return values;
    }

    private static void collect(Object value, List<String> path, Map<List<String>, Object> values) {
        if (value instanceof Map<?, ?> map && !map.isEmpty()) {
            map.forEach((key, child) -> {
                List<String> longer = new ArrayList<>(path);
                longer.add(String.valueOf(key));
                collect(child, longer, values);
            });
        } else {
            values.put(path, value);
        }
    }

    private static int merge(String name, List<String> lines, List<String> shipped) throws Exception {
        Method method = ConfigManager.class.getDeclaredMethod("mergeBundledDefaults", String.class, List.class,
                List.class, YamlConfiguration.class, YamlConfiguration.class);
        method.setAccessible(true);
        return (int) method.invoke(new ConfigManager(null), name, lines, shipped, yaml(lines), yaml(shipped));
    }

    private static YamlConfiguration yaml(List<String> lines) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().parseComments(true);
        yaml.loadFromString(String.join("\n", lines));
        return yaml;
    }
}
