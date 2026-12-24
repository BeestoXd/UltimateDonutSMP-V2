package com.bx.ultimateDonutSmp2.admin;

import com.bx.ultimateDonutSmp2.admin.AdminConfigDocument.Edit;
import com.bx.ultimateDonutSmp2.admin.AdminConfigDocument.ListNode;
import com.bx.ultimateDonutSmp2.admin.AdminConfigDocument.MapNode;
import com.bx.ultimateDonutSmp2.admin.AdminConfigDocument.Node;
import com.bx.ultimateDonutSmp2.admin.AdminConfigDocument.ScalarNode;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code /uds2a} has to change every value of every shipped file without touching the rest: as
 * shipped, with the line breaks of Windows, and the way Bukkit writes a file that the plugin saved.
 */
class AdminConfigEveryValueTest {

    static List<File> files() {
        return Stream.of(new File("src/main/resources").listFiles())
                .filter(file -> file.getName().endsWith(".yml") && !file.getName().equals("plugin.yml"))
                .sorted().toList();
    }

    @ParameterizedTest
    @MethodSource("files")
    void editsEveryValueAndNothingElse(File file) throws Exception {
        String shipped = Files.readString(file.toPath());
        YamlConfiguration saved = new YamlConfiguration();
        saved.loadFromString(shipped);
        for (String text : List.of(shipped, shipped.replace("\n", "\r\n"), saved.saveToString())) {
            AdminConfigDocument document = AdminConfigDocument.parse(file.getName(), text);
            Map<List<String>, String> values = new LinkedHashMap<>();
            values(new Yaml().load(text), List.of(), values);
            Map<List<String>, String> shown = new LinkedHashMap<>();
            shown(document.root(), List.of(), shown);
            assertEquals(values, shown, "what the editor shows");

            List<Edit> edits = new ArrayList<>();
            editAll(document.root(), List.of(), edits, values);
            String edited = document.apply(edits);
            Map<List<String>, String> after = new LinkedHashMap<>();
            values(new Yaml().load(edited), List.of(), after);
            assertEquals(new java.util.HashMap<>(values), new java.util.HashMap<>(after), "after the edits");
            assertEquals(comments(text), comments(edited));
            assertEquals(edited.contains("\r"), edited.contains("\n") && !edited.replace("\r\n", "").contains("\n"));
        }
    }

    /** Changes every value, and every list in one of three ways. The wanted result goes into {@code values}. */
    private static void editAll(Node node, List<String> path, List<Edit> edits, Map<List<String>, String> values) {
        if (node instanceof MapNode map) {
            map.children().forEach(child -> editAll(child, append(path, child.key()), edits, values));
        } else if (node instanceof ScalarNode scalar) {
            String typed = switch (scalar.kind()) {
                case BOOLEAN -> String.valueOf(!Boolean.parseBoolean(scalar.raw()));
                case INTEGER, DECIMAL -> scalar.raw() + "1";
                case NULL -> "abc";
                case STRING, BLOCK -> scalar.raw() + "\n' x\\ \"q\" #1: \uD83D\uDE00";
            };
            edits.add(Edit.scalar(path, typed));
            values.put(path, plain(typed));
        } else if (node instanceof ListNode list && !list.scalarElements()) {
            for (int index = 0; index < list.elements().size(); index++) {
                editAll(list.elements().get(index), append(path, "" + index), edits, values);
            }
        } else if (node instanceof ListNode list) {
            List<String> items = new ArrayList<>(list.values());
            String line = list.elementKind() == AdminConfigValues.Kind.STRING ? "new: 'line' # \"x\"" : "7";
            switch (edits.size() % 3) {
                case 0 -> items.add(line);
                case 1 -> items.add(0, line);
                default -> items.subList(items.size() / 2, items.size()).clear();
            }
            edits.add(Edit.list(path, items));
            values.keySet().removeIf(key -> key.size() > path.size() && key.subList(0, path.size()).equals(path));
            values.remove(path);
            for (int index = 0; index < items.size(); index++) {
                values.put(append(path, "" + index), plain(items.get(index)));
            }
            if (items.isEmpty()) {
                values.put(path, "[]");
            }
        }
    }

    private static void values(Object value, List<String> path, Map<List<String>, String> values) {
        if (value instanceof Map<?, ?> map && !map.isEmpty()) {
            map.forEach((key, child) -> values(child, append(path, String.valueOf(key)), values));
        } else if (value instanceof List<?> list && !list.isEmpty()) {
            for (int index = 0; index < list.size(); index++) {
                values(list.get(index), append(path, "" + index), values);
            }
        } else {
            values.put(path, plain(value));
        }
    }

    private static void shown(Node node, List<String> path, Map<List<String>, String> values) {
        if (node instanceof MapNode map && !map.children().isEmpty()) {
            map.children().forEach(child -> shown(child, append(path, child.key()), values));
        } else if (node instanceof ListNode list && !list.elements().isEmpty()) {
            for (int index = 0; index < list.elements().size(); index++) {
                shown(list.elements().get(index), append(path, "" + index), values);
            }
        } else {
            values.put(path, node instanceof ScalarNode scalar ? plain(scalar.raw()) : node instanceof MapNode ? "{}" : "[]");
        }
    }

    /** Numbers compare by value, and the last line break of a text block is not shown in the editor. */
    private static String plain(Object value) {
        String text = value == null ? "" : value.toString();
        try {
            return new BigDecimal(text).stripTrailingZeros().toPlainString();
        } catch (NumberFormatException exception) {
            return text.endsWith("\n") ? text.substring(0, text.length() - 1) : text;
        }
    }

    private static List<String> comments(String text) {
        return Arrays.stream(text.split("\r?\n")).map(String::trim).filter(line -> line.startsWith("#")).toList();
    }

    private static List<String> append(List<String> path, String segment) {
        List<String> longer = new ArrayList<>(path);
        longer.add(segment);
        return longer;
    }
}
