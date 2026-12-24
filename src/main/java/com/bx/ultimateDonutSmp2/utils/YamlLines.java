package com.bx.ultimateDonutSmp2.utils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds, moves and adds keys in the text of a yaml file, so comments, order and spacing stay the way
 * the server owner left them. A name in quotes counts like the same name without them.
 */
public final class YamlLines {

    private YamlLines() {
    }

    /** Where a key stands in the file. */
    public record Node(String path, int lineIndex, int indent, boolean sectionSyntax, boolean blockScalar) {
    }

    private record Level(int indent, String path) {
    }

    /** Every key in the order it is written. A key that is written twice is in the list twice. */
    public static List<Node> nodes(List<String> lines) {
        List<Node> nodes = new ArrayList<>();
        List<Level> stack = new ArrayList<>();
        List<Integer> listItemIndents = new ArrayList<>();
        int blockScalarBaseIndent = -1;

        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
            String line = lines.get(lineIndex);
            String trimmed = line.trim();
            int indent = indent(line);

            if (blockScalarBaseIndent >= 0) {
                if (trimmed.isEmpty() || indent > blockScalarBaseIndent) {
                    continue;
                }
                blockScalarBaseIndent = -1;
            }

            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("-")) {
                if (trimmed.startsWith("-")) {
                    while (!listItemIndents.isEmpty()
                            && indent <= listItemIndents.get(listItemIndents.size() - 1)) {
                        listItemIndents.remove(listItemIndents.size() - 1);
                    }
                    listItemIndents.add(indent);
                }
                continue;
            }

            while (!listItemIndents.isEmpty()
                    && indent <= listItemIndents.get(listItemIndents.size() - 1)) {
                listItemIndents.remove(listItemIndents.size() - 1);
            }
            if (!listItemIndents.isEmpty()) {
                continue;
            }

            int colonIndex = yamlKeyColonIndex(line, indent);
            if (colonIndex < 0) {
                continue;
            }

            while (!stack.isEmpty() && stack.get(stack.size() - 1).indent >= indent) {
                stack.remove(stack.size() - 1);
            }

            String key = unquoted(line.substring(indent, colonIndex).trim());
            if (key.isEmpty()) {
                continue;
            }

            String path = stack.isEmpty() ? key : stack.get(stack.size() - 1).path + "." + key;
            String rawValue = line.substring(colonIndex + 1);
            String value = yamlValueWithoutInlineComment(rawValue).trim();
            boolean blockScalar = isBlockScalarValue(value) || isUnclosedQuotedScalarValue(rawValue);
            boolean sectionSyntax = value.isEmpty();

            nodes.add(new Node(path, lineIndex, indent, sectionSyntax, blockScalar));
            if (sectionSyntax) {
                stack.add(new Level(indent, path));
            }
            if (blockScalar) {
                blockScalarBaseIndent = indent;
            }
        }

        return nodes;
    }

    /** The keys by path. A key that is written twice counts where it stands first. */
    public static Map<String, Node> index(List<String> lines) {
        Map<String, Node> index = new LinkedHashMap<>();
        for (Node node : nodes(lines)) {
            index.putIfAbsent(node.path(), node);
        }
        return index;
    }

    /**
     * The colon that ends the key. Only a colon with a space or nothing behind it does, so
     * {@code POTION:SWIFTNESS: 0.55} has the key {@code POTION:SWIFTNESS}.
     */
    private static int yamlKeyColonIndex(String line, int indent) {
        char first = line.charAt(indent);
        int index = indent;
        if (first == '\'' || first == '"') {
            index = closingQuote(line, indent);
            if (index < 0) {
                return -1;
            }
        }
        for (index++; index < line.length(); index++) {
            if (line.charAt(index) == ':'
                    && (index + 1 == line.length() || Character.isWhitespace(line.charAt(index + 1)))) {
                return index;
            }
        }
        return -1;
    }

    private static int closingQuote(String line, int start) {
        char quote = line.charAt(start);
        for (int index = start + 1; index < line.length(); index++) {
            if (quote == '"' && line.charAt(index) == '\\') {
                index++;
            } else if (line.charAt(index) == quote) {
                if (quote == '"' || index + 1 == line.length() || line.charAt(index + 1) != quote) {
                    return index;
                }
                index++;
            }
        }
        return -1;
    }

    private static String unquoted(String key) {
        if (key.length() > 1 && key.startsWith("'") && key.endsWith("'")) {
            return key.substring(1, key.length() - 1).replace("''", "'");
        }
        if (key.length() > 1 && key.startsWith("\"") && key.endsWith("\"")) {
            return key.substring(1, key.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return key;
    }

    /** What is written behind the key on this line, with the space in front of it. */
    public static String value(String line) {
        return line.substring(yamlKeyColonIndex(line, indent(line)) + 1);
    }

    /** The same key with something else behind it. */
    public static String withValue(String line, String value) {
        return line.substring(0, yamlKeyColonIndex(line, indent(line)) + 1) + value;
    }

    private static String yamlValueWithoutInlineComment(String rawValue) {
        boolean singleQuoted = false;
        boolean doubleQuoted = false;
        boolean escaped = false;
        for (int index = 0; index < rawValue.length(); index++) {
            char current = rawValue.charAt(index);
            if (current == '"' && !singleQuoted && !escaped) {
                doubleQuoted = !doubleQuoted;
            } else if (current == '\'' && !doubleQuoted) {
                singleQuoted = !singleQuoted;
            } else if (current == '#'
                    && !singleQuoted
                    && !doubleQuoted
                    && (index == 0 || Character.isWhitespace(rawValue.charAt(index - 1)))) {
                return rawValue.substring(0, index);
            }
            escaped = current == '\\' && doubleQuoted && !escaped;
            if (current != '\\') {
                escaped = false;
            }
        }
        return rawValue;
    }

    private static boolean isUnclosedQuotedScalarValue(String rawValue) {
        String trimmed = rawValue.stripLeading();
        if (!trimmed.startsWith("\"") && !trimmed.startsWith("'")) {
            return false;
        }

        boolean singleQuoted = false;
        boolean doubleQuoted = false;
        boolean escaped = false;
        for (int index = 0; index < rawValue.length(); index++) {
            char current = rawValue.charAt(index);
            if (current == '"' && !singleQuoted && !escaped) {
                doubleQuoted = !doubleQuoted;
            } else if (current == '\'' && !doubleQuoted) {
                if (singleQuoted && index + 1 < rawValue.length() && rawValue.charAt(index + 1) == '\'') {
                    index++;
                } else {
                    singleQuoted = !singleQuoted;
                }
            }
            escaped = current == '\\' && doubleQuoted && !escaped;
            if (current != '\\') {
                escaped = false;
            }
        }
        return singleQuoted || doubleQuoted;
    }

    private static boolean isBlockScalarValue(String value) {
        return value.startsWith("|") || value.startsWith(">");
    }

    /** The lines of a key with everything below it. */
    public static List<String> block(List<String> lines, Node node, boolean includeAttachedComments) {
        int start = includeAttachedComments ? commentStart(lines, node.lineIndex) : node.lineIndex;
        int end = end(lines, node);
        return new ArrayList<>(lines.subList(start, end));
    }

    /** The first of the comment lines right above a line. */
    public static int commentStart(List<String> lines, int lineIndex) {
        int start = lineIndex;
        while (start > 0 && lines.get(start - 1).trim().startsWith("#")) {
            start--;
        }
        return start;
    }

    /** The line after the last one that belongs to a key. */
    public static int end(List<String> lines, Node node) {
        int index = node.lineIndex + 1;
        if (!node.sectionSyntax && !node.blockScalar) {
            // A long text without quotes goes on in the lines below, further in than its key.
            while (index < lines.size() && !lines.get(index).isBlank()
                    && indent(lines.get(index)) > node.indent
                    && !lines.get(index).trim().startsWith("#")) {
                index++;
            }
            return Math.min(index, lines.size());
        }

        while (index < lines.size()) {
            String line = lines.get(index);
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                index++;
                continue;
            }

            int indent = indent(line);
            if (indent < node.indent || (indent == node.indent && !trimmed.startsWith("-"))) {
                break;
            }
            index++;
        }

        while (index > node.lineIndex + 1 && lines.get(index - 1).trim().isEmpty()) {
            index--;
        }
        return index;
    }

    /** The block moved to the right, or to the left with a number below 0. */
    public static List<String> shifted(List<String> block, int spaces) {
        return block.stream()
                .map(line -> line.isBlank() ? "" : spaces >= 0 ? " ".repeat(spaces) + line
                        : line.substring(Math.min(-spaces, indent(line))))
                .toList();
    }

    public static void insert(List<String> lines, int insertAt, List<String> block) {
        List<String> cleanBlock = trimmed(block);
        if (cleanBlock.isEmpty()) {
            return;
        }

        int firstIndent = indent(cleanBlock.get(0));
        boolean topLevelBlock = firstIndent == 0;
        if (topLevelBlock
                && insertAt > 0
                && !lines.get(insertAt - 1).trim().isEmpty()
                && !cleanBlock.get(0).trim().isEmpty()) {
            cleanBlock.add(0, "");
        }

        lines.addAll(insertAt, cleanBlock);

        int afterInsert = insertAt + cleanBlock.size();
        if (topLevelBlock
                && afterInsert < lines.size()
                && !lines.get(afterInsert - 1).trim().isEmpty()
                && !lines.get(afterInsert).trim().isEmpty()) {
            lines.add(afterInsert, "");
        }
    }

    private static List<String> trimmed(List<String> block) {
        int start = 0;
        int end = block.size();
        while (start < end && block.get(start).trim().isEmpty()) {
            start++;
        }
        while (end > start && block.get(end - 1).trim().isEmpty()) {
            end--;
        }
        return new ArrayList<>(block.subList(start, end));
    }

    public static String parentPath(String path) {
        int dotIndex = path.lastIndexOf('.');
        return dotIndex < 0 ? "" : path.substring(0, dotIndex);
    }

    private static int indent(String line) {
        int index = 0;
        while (index < line.length() && Character.isWhitespace(line.charAt(index))) {
            index++;
        }
        return index;
    }
}
