package com.bx.ultimateDonutSmp2.migration;

import com.bx.ultimateDonutSmp2.utils.YamlLines;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Takes out the copies that earlier versions added over and over next to a key without a value (#429).
 *
 * <p>Only copies the plugin wrote itself are removed: they equal the shipped text, or the same text
 * is there more than once. A key an owner wrote twice by hand is left alone.</p>
 */
public final class RepeatedSections {

    private RepeatedSections() {
    }

    /** @return how many copies were removed from {@code lines} */
    public static int remove(List<String> lines, List<String> bundledLines, ConfigurationSection bundled) {
        Map<String, List<YamlLines.Node>> byPath = new LinkedHashMap<>();
        for (YamlLines.Node node : YamlLines.nodes(lines)) {
            byPath.computeIfAbsent(node.path(), path -> new ArrayList<>()).add(node);
        }

        Map<String, YamlLines.Node> bundledNodes = YamlLines.index(bundledLines);
        List<YamlLines.Node> surplus = new ArrayList<>();
        for (Map.Entry<String, List<YamlLines.Node>> entry : byPath.entrySet()) {
            String path = entry.getKey();
            YamlLines.Node bundledNode = bundledNodes.get(path);
            if (entry.getValue().size() < 2 || bundledNode == null || isRepeated(byPath, YamlLines.parentPath(path))) {
                continue;
            }
            surplus.addAll(surplusCopies(
                    lines, entry.getValue(), content(bundledLines, bundledNode), bundled.isConfigurationSection(path)));
        }

        surplus.sort(Comparator.comparingInt(YamlLines.Node::lineIndex).reversed());
        for (YamlLines.Node node : surplus) {
            int end = YamlLines.end(lines, node);
            int start = YamlLines.commentStart(lines, node.lineIndex());
            lines.subList(start, end).clear();
            if (start > 0 && start < lines.size()
                    && lines.get(start).isBlank() && lines.get(start - 1).isBlank()) {
                lines.remove(start);
            }
        }
        return surplus.size();
    }

    private static boolean isRepeated(Map<String, List<YamlLines.Node>> byPath, String path) {
        for (String parent = path; !parent.isEmpty(); parent = YamlLines.parentPath(parent)) {
            if (byPath.getOrDefault(parent, List.of()).size() > 1) {
                return true;
            }
        }
        return false;
    }

    private static List<YamlLines.Node> surplusCopies(
            List<String> lines,
            List<YamlLines.Node> copies,
            List<String> bundledContent,
            boolean section
    ) {
        List<List<String>> contents = copies.stream().map(node -> content(lines, node)).toList();
        YamlLines.Node last = copies.get(copies.size() - 1);
        YamlLines.Node kept = last;
        if (section) {
            // Yaml reads the last one, which is the empty one. The settings are in the others.
            Set<List<String>> written = new HashSet<>();
            for (int index = 0; index < copies.size(); index++) {
                List<String> content = contents.get(index);
                if (content.isEmpty()) {
                    continue;
                }
                boolean byPlugin = isFromPlugin(content, contents, bundledContent);
                if (!byPlugin) {
                    written.add(content);
                }
                if (!byPlugin || written.isEmpty()) {
                    kept = copies.get(index);
                }
            }
            if (written.size() > 1) {
                return List.of();
            }
        }

        List<YamlLines.Node> surplus = new ArrayList<>();
        for (int index = 0; index < copies.size(); index++) {
            List<String> content = contents.get(index);
            boolean removable = section && content.isEmpty() || isFromPlugin(content, contents, bundledContent);
            if (copies.get(index) != kept && removable) {
                surplus.add(copies.get(index));
            }
        }
        return surplus;
    }

    private static boolean isFromPlugin(
            List<String> content,
            List<List<String>> contents,
            List<String> bundledContent
    ) {
        return !content.isEmpty()
                && (content.equals(bundledContent) || Collections.frequency(contents, content) > 1);
    }

    /** What a key holds, without comments. A value on the line of the key itself comes first. */
    private static List<String> content(List<String> lines, YamlLines.Node node) {
        List<String> block = YamlLines.block(lines, node, false);
        List<String> content = new ArrayList<>();
        String value = block.get(0).substring(block.get(0).indexOf(':', node.indent()) + 1).strip();
        if (!value.isEmpty() && !value.startsWith("#")) {
            content.add(value);
        }
        for (String line : block.subList(1, block.size())) {
            if (!line.isBlank() && !line.strip().startsWith("#")) {
                content.add(line.stripTrailing());
            }
        }
        return content;
    }
}
