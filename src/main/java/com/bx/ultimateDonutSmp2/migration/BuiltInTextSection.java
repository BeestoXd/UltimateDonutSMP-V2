package com.bx.ultimateDonutSmp2.migration;

import com.bx.ultimateDonutSmp2.utils.YamlLines;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Brings the {@code BUILTIN} section of a language file up to date (#475).
 *
 * <p>Its keys are made from the texts in the code, so many of them come and go with an update. Texts
 * that are gone would stand next to the ones that work, and adding a thousand new ones one by one
 * takes the server many seconds. The section is put together in one go instead, with everything an
 * owner wrote for a text that still exists.</p>
 */
public final class BuiltInTextSection {

    private static final String SECTION = "BUILTIN";

    private BuiltInTextSection() {
    }

    /** @return how many texts were added or removed, 0 when the lines are untouched */
    public static int sync(List<String> lines, List<String> shippedLines) {
        YamlLines.Node section = YamlLines.index(lines).get(SECTION);
        Map<String, List<String>> own = entries(lines);
        Map<String, List<String>> shipped = entries(shippedLines);
        if (section == null || own.isEmpty() || shipped.isEmpty() || own.keySet().equals(shipped.keySet())) {
            return 0;
        }

        int indent = indentOf(own);
        int changes = (int) own.keySet().stream().filter(key -> !shipped.containsKey(key)).count();
        List<String> merged = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : shipped.entrySet()) {
            List<String> written = own.get(entry.getKey());
            if (written == null) {
                written = indented(entry.getValue(), indent - indentOf(shipped));
                changes++;
            }
            merged.addAll(written);
        }

        List<String> old = lines.subList(section.lineIndex() + 1, YamlLines.end(lines, section));
        old.clear();
        old.addAll(merged);
        return changes;
    }

    private static Map<String, List<String>> entries(List<String> lines) {
        Map<String, List<String>> entries = new LinkedHashMap<>();
        for (YamlLines.Node node : YamlLines.nodes(lines)) {
            if (SECTION.equals(YamlLines.parentPath(node.path()))) {
                entries.putIfAbsent(node.path().substring(SECTION.length() + 1),
                        new ArrayList<>(lines.subList(node.lineIndex(), YamlLines.end(lines, node))));
            }
        }
        return entries;
    }

    private static int indentOf(Map<String, List<String>> entries) {
        String first = entries.values().iterator().next().get(0);
        return first.length() - first.stripLeading().length();
    }

    private static List<String> indented(List<String> block, int spaces) {
        return block.stream()
                .map(line -> spaces >= 0 ? " ".repeat(spaces) + line : line.substring(-spaces))
                .toList();
    }
}
