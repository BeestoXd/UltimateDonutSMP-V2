package com.bx.ultimateDonutSmp2.admin;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.MarkedYAMLException;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.SequenceNode;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A yaml config as text, so an in-game edit can change one value and leave comments, key order, and
 * the rest of the file where they were.
 *
 * <p>SnakeYAML, which Bukkit reads the files with too, tells where every value starts and ends. An
 * edit replaces exactly that part. The result is read again before anybody gets it, and an edit that
 * would change something else is refused.</p>
 *
 * <p>Language files are never opened here. The dialog walks {@link MapNode} and {@link ListNode}
 * children as buttons and {@link ScalarNode} leaves as inputs.</p>
 */
public final class AdminConfigDocument {

    private final String fileName;
    private final String text;
    private final MapNode root;

    private AdminConfigDocument(String fileName, String text, MapNode root) {
        this.fileName = fileName;
        this.text = text;
        this.root = root;
    }

    public static AdminConfigDocument parse(String fileName, String text) {
        String source = text == null ? "" : text;
        if (source.startsWith("\uFEFF")) {
            source = source.substring(1);
        }
        try {
            org.yaml.snakeyaml.nodes.Node tree = new Yaml().compose(new StringReader(source));
            if (tree == null) {
                return new AdminConfigDocument(fileName, source, new MapNode(null, List.of(), List.of()));
            }
            if (!(new TreeReader(source).read(tree, null, 0, 0) instanceof MapNode root)) {
                throw new IllegalArgumentException(fileName + ": expected settings with names");
            }
            return new AdminConfigDocument(fileName, source, root);
        } catch (MarkedYAMLException exception) {
            Mark mark = exception.getProblemMark();
            // Counted here, because the mark counts some lines of a file from Windows twice.
            String place = mark == null ? "" : " line "
                    + (source.codePoints().limit(mark.getIndex()).filter(character -> character == '\n').count() + 1);
            throw new IllegalArgumentException(fileName + place + ": " + exception.getProblem(), exception);
        } catch (YAMLException exception) {
            throw new IllegalArgumentException(fileName + ": " + exception.getMessage(), exception);
        }
    }

    public String fileName() {
        return fileName;
    }

    public MapNode root() {
        return root;
    }

    public Node resolve(List<String> path) {
        Node current = root;
        for (String segment : path == null ? List.<String>of() : path) {
            if (current instanceof MapNode map) {
                current = map.child(segment);
            } else if (current instanceof ListNode list && segment != null && segment.matches("\\d{1,6}")) {
                int index = Integer.parseInt(segment);
                current = index < list.elements().size() ? list.elements().get(index) : null;
            } else {
                return null;
            }
        }
        return current;
    }

    /** Applies every edit or none of them. */
    public String apply(List<Edit> edits) throws AdminConfigEditException {
        if (edits == null || edits.isEmpty()) {
            return text;
        }
        List<Replacement> replacements = new ArrayList<>();
        for (Edit edit : edits) {
            Node node = resolve(edit.path());
            if (node == null) {
                throw new AdminConfigEditException("That option is no longer in " + fileName + ".");
            }
            if (edit instanceof ScalarEdit scalar) {
                if (!(node instanceof ScalarNode value)) {
                    throw new AdminConfigEditException(label(node) + " is a section. Open it instead of typing a value.");
                }
                replacements.add(replaceScalar(value, scalar.text()));
            } else if (edit instanceof ListEdit listEdit) {
                if (!(node instanceof ListNode list) || !list.scalarElements()) {
                    throw new AdminConfigEditException(label(node) + " is not a list of values.");
                }
                editList(list, listEdit.items(), replacements);
            }
        }
        replacements.sort(Comparator.comparingInt(Replacement::start).reversed());
        StringBuilder updated = new StringBuilder(text);
        for (Replacement replacement : replacements) {
            updated.replace(replacement.start(), replacement.end(), replacement.text());
        }
        String result = updated.toString();
        check(edits, result);
        return result;
    }

    private Replacement replaceScalar(ScalarNode node, String typed) throws AdminConfigEditException {
        if (node.block()) {
            return replaceBlock(node, typed);
        }
        String formatted;
        try {
            formatted = AdminConfigValues.format(node.key(), node.kind(), typed, node.quoted());
        } catch (AdminConfigEditException exception) {
            String example = AdminConfigGuide.example(node.key(), node.comments(), node.kind(), null);
            throw new AdminConfigEditException(AdminConfigGuide.humanize(node.key()) + ": " + exception.getMessage()
                    + " Example: " + example);
        }
        // "KEY:" without a value has nothing to replace, and needs a space after the colon.
        return new Replacement(node.start(), node.end(), node.start() == node.end() ? " " + formatted : formatted);
    }

    /** Text below a {@code |}. It stays that way, so an owner still finds one line per line. */
    private Replacement replaceBlock(ScalarNode node, String typed) {
        String body = withoutLastBreak(typed);
        if (body.isBlank()) {
            return new Replacement(node.start(), node.end(), AdminConfigValues.quote(body));
        }
        int indent = blockIndent(node);
        String firstLine = body.lines().filter(line -> !line.isBlank()).findFirst().orElse("");
        StringBuilder block = new StringBuilder("|");
        if (firstLine.startsWith(" ")) {
            block.append(indent - node.column());
        }
        block.append(node.endsWithBreak() ? "" : "-");
        for (String line : body.split("\n", -1)) {
            block.append(lineBreak()).append(line.isEmpty() ? "" : " ".repeat(indent)).append(line);
        }
        return new Replacement(node.start(), node.end(), block.toString());
    }

    private int blockIndent(ScalarNode node) {
        for (String line : text.substring(node.start(), node.end()).split("\r?\n", -1)) {
            if (line.startsWith(" ") && !line.isBlank()) {
                int indent = indentOf(line);
                return indent - node.column() > 9 ? node.column() + 2 : indent;
            }
        }
        return node.column() + 2;
    }

    /** Lines that stay the same are not touched, so comments between them survive. */
    private void editList(ListNode list, List<String> items, List<Replacement> replacements)
            throws AdminConfigEditException {
        List<String> old = list.values();
        if (old.equals(items)) {
            return;
        }
        if (items.isEmpty()) {
            replacements.add(new Replacement(list.after(), list.end(), " []"));
            return;
        }
        if (list.flow()) {
            replacements.add(rewriteFlowList(list, old, items));
            return;
        }
        List<ScalarNode> elements = list.scalars();
        int shorter = Math.min(old.size(), items.size());
        int head = 0;
        while (head < shorter && old.get(head).equals(items.get(head))) {
            head++;
        }
        int tail = 0;
        while (tail < shorter - head
                && old.get(old.size() - 1 - tail).equals(items.get(items.size() - 1 - tail))) {
            tail++;
        }
        int edited = shorter - tail;
        for (int index = head; index < edited; index++) {
            ScalarNode element = elements.get(index);
            try {
                replacements.add(element.kind() == AdminConfigValues.Kind.NULL || element.block()
                        ? replaceScalar(element, items.get(index))
                        : new Replacement(element.start(), element.end(), formatItem(list, items.get(index), index)));
            } catch (AdminConfigEditException exception) {
                throw atLine(index, exception);
            }
        }
        for (int index = edited; index < old.size() - tail; index++) {
            int from = lineStart(dash(elements.get(index)));
            replacements.add(new Replacement(from, nextLine(elements.get(index).end()), ""));
        }
        if (edited < items.size() - tail) {
            ScalarNode neighbour = elements.get(Math.max(0, edited - 1));
            int dash = dash(neighbour);
            String indent = text.substring(lineStart(dash), dash);
            StringBuilder added = new StringBuilder();
            for (int index = edited; index < items.size() - tail; index++) {
                String line = indent + "- " + formatItem(list, items.get(index), index);
                added.append(edited == 0 ? line + lineBreak() : lineBreak() + line);
            }
            int at = edited == 0 ? lineStart(dash) : lineEnd(neighbour.end());
            replacements.add(new Replacement(at, at, added.toString()));
        }
    }

    /** {@code [a, b]} stays on one line. An empty one gets a line per value, like the shipped lists. */
    private Replacement rewriteFlowList(ListNode list, List<String> old, List<String> items)
            throws AdminConfigEditException {
        List<String> formatted = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            int before = old.indexOf(items.get(index));
            formatted.add(before < 0
                    ? formatItem(list, items.get(index), index)
                    : text.substring(list.scalars().get(before).start(), list.scalars().get(before).end()));
        }
        if (!old.isEmpty() || list.key() == null || !text.substring(list.end(), lineEnd(list.end())).isBlank()) {
            return new Replacement(list.start(), list.end(), "[" + String.join(", ", formatted) + "]");
        }
        String start = lineBreak() + " ".repeat(list.column() + 2) + "- ";
        return new Replacement(list.after(), list.end(), start + String.join(start, formatted));
    }

    private String formatItem(ListNode list, String item, int index) throws AdminConfigEditException {
        AdminConfigValues.Kind kind = list.elementKind();
        try {
            return AdminConfigValues.formatListItem(kind, item, list.elementQuoted());
        } catch (AdminConfigEditException exception) {
            throw atLine(index, new AdminConfigEditException(exception.getMessage() + " Example: "
                    + AdminConfigGuide.example("line", List.of(), kind, null)));
        }
    }

    private static AdminConfigEditException atLine(int index, AdminConfigEditException exception) {
        return exception.getMessage().startsWith("Line ") ? exception
                : new AdminConfigEditException("Line " + (index + 1) + ": " + exception.getMessage());
    }

    /** Where the {@code -} of an entry is. A list that starts on the line of another one has no line of its own. */
    private int dash(ScalarNode entry) throws AdminConfigEditException {
        int position = entry.start() - 1;
        while (position >= 0 && Character.isWhitespace(text.charAt(position))) {
            position--;
        }
        if (position < 0 || text.charAt(position) != '-'
                || !text.substring(lineStart(position), position).isBlank()) {
            throw new AdminConfigEditException("This list can only be changed in " + fileName + ".");
        }
        return position;
    }

    /** Reads the new text and compares it with the old one. Only the edited values may differ. */
    private void check(List<Edit> edits, String updated) throws AdminConfigEditException {
        Map<List<String>, String> before = new LinkedHashMap<>();
        Map<List<String>, String> after = new LinkedHashMap<>();
        collect(root, List.of(), before);
        AdminConfigDocument result;
        try {
            result = parse(fileName, updated);
        } catch (IllegalArgumentException exception) {
            throw refused();
        }
        collect(result.root, List.of(), after);
        for (Edit edit : edits) {
            if (!isWanted(edit, resolve(edit.path()), result.resolve(edit.path()))) {
                throw refused();
            }
            before.keySet().removeIf(path -> startsWith(path, edit.path()));
            after.keySet().removeIf(path -> startsWith(path, edit.path()));
        }
        if (!before.equals(after)) {
            throw refused();
        }
    }

    private static boolean isWanted(Edit edit, Node before, Node after) {
        if (edit instanceof ListEdit list) {
            return after instanceof ListNode now && now.scalarElements() && now.values().size() == list.items().size()
                    && (now.elementKind() != AdminConfigValues.Kind.STRING || now.values().equals(list.items()));
        }
        String typed = ((ScalarEdit) edit).text() == null ? "" : ((ScalarEdit) edit).text();
        if (!(before instanceof ScalarNode was) || !(after instanceof ScalarNode now)) {
            return false;
        }
        return switch (was.kind()) {
            case STRING -> now.raw().equals(typed.replace("\r\n", "\n").replace('\r', '\n'));
            case BLOCK -> now.raw().equals(withoutLastBreak(typed));
            case BOOLEAN, INTEGER, DECIMAL, NULL -> true;
        };
    }

    private AdminConfigEditException refused() {
        return new AdminConfigEditException("This can only be changed in " + fileName + ". Nothing was saved.");
    }

    private static boolean startsWith(List<String> path, List<String> start) {
        return path.size() >= start.size() && path.subList(0, start.size()).equals(start);
    }

    private static void collect(Node node, List<String> path, Map<List<String>, String> values) {
        if (node instanceof ScalarNode scalar) {
            values.put(path, scalar.kind() + " " + scalar.raw());
        } else if (node instanceof MapNode map) {
            values.put(path, "section");
            for (Node child : map.children()) {
                collect(child, append(path, child.key()), values);
            }
        } else if (node instanceof ListNode list) {
            values.put(path, "list");
            for (int index = 0; index < list.elements().size(); index++) {
                collect(list.elements().get(index), append(path, Integer.toString(index)), values);
            }
        }
    }

    private static List<String> append(List<String> path, String segment) {
        List<String> longer = new ArrayList<>(path);
        longer.add(segment);
        return longer;
    }

    private String label(Node node) {
        return AdminConfigGuide.humanize(node.key() == null ? "Value" : node.key());
    }

    private String lineBreak() {
        int first = text.indexOf('\n');
        return first > 0 && text.charAt(first - 1) == '\r' ? "\r\n" : "\n";
    }

    private int lineStart(int position) {
        return text.lastIndexOf('\n', position - 1) + 1;
    }

    private int lineEnd(int position) {
        int end = text.indexOf('\n', position);
        end = end < 0 ? text.length() : end;
        return end > position && text.charAt(end - 1) == '\r' ? end - 1 : end;
    }

    private int nextLine(int position) {
        int end = text.indexOf('\n', position);
        return end < 0 ? text.length() : end + 1;
    }

    private static int indentOf(String line) {
        int index = 0;
        while (index < line.length() && line.charAt(index) == ' ') {
            index++;
        }
        return index;
    }

    private static String withoutLastBreak(String typed) {
        String body = typed == null ? "" : typed.replace("\r\n", "\n").replace('\r', '\n');
        return body.endsWith("\n") ? body.substring(0, body.length() - 1) : body;
    }

    public sealed interface Node permits MapNode, ListNode, ScalarNode {
        /** Null for the file itself and for the entries of a list. */
        String key();

        List<String> comments();
    }

    public record MapNode(String key, List<String> comments, List<Node> children) implements Node {

        public Node child(String key) {
            for (Node child : children) {
                if (child.key().equals(key)) {
                    return child;
                }
            }
            return null;
        }
    }

    /**
     * @param flow   written as {@code [a, b]}, which includes the empty {@code []}
     * @param column where the key starts
     * @param after  the position behind the colon of the key
     */
    public record ListNode(String key, List<String> comments, List<Node> elements,
                           boolean flow, int column, int after, int start, int end) implements Node {

        public boolean scalarElements() {
            return elements.stream().allMatch(ScalarNode.class::isInstance);
        }

        /** The entries as text. Only for a list of {@link #scalarElements() values}. */
        public List<String> values() {
            return scalars().stream().map(ScalarNode::raw).toList();
        }

        private List<ScalarNode> scalars() {
            return elements.stream().map(ScalarNode.class::cast).toList();
        }

        public AdminConfigValues.Kind elementKind() {
            for (Node element : elements) {
                if (element instanceof ScalarNode scalar && scalar.kind() != AdminConfigValues.Kind.NULL) {
                    return scalar.block() ? AdminConfigValues.Kind.STRING : scalar.kind();
                }
            }
            return AdminConfigValues.Kind.STRING;
        }

        public boolean elementQuoted() {
            return !(!elements.isEmpty() && elements.get(0) instanceof ScalarNode scalar && !scalar.quoted());
        }
    }

    /**
     * @param raw    the value as players see it, without quotes and escapes
     * @param column where the key starts, or the dash of an entry in a list
     */
    public record ScalarNode(String key, List<String> comments, String raw, AdminConfigValues.Kind kind,
                             boolean quoted, boolean endsWithBreak, int column, int start, int end) implements Node {

        public boolean block() {
            return kind == AdminConfigValues.Kind.BLOCK;
        }
    }

    public sealed interface Edit permits ScalarEdit, ListEdit {
        List<String> path();

        static Edit scalar(List<String> path, String text) {
            return new ScalarEdit(List.copyOf(path), text);
        }

        /** The complete new list. An empty text stays in it as an empty line. */
        static Edit list(List<String> path, List<String> items) {
            return new ListEdit(List.copyOf(path), List.copyOf(items));
        }
    }

    public record ScalarEdit(List<String> path, String text) implements Edit {
    }

    public record ListEdit(List<String> path, List<String> items) implements Edit {
    }

    private record Replacement(int start, int end, String text) {
    }

    /** Turns the tree of SnakeYAML into ours, with the position of every value in the text. */
    private static final class TreeReader {

        private final String text;
        /** SnakeYAML counts characters like an emoji once, a string counts them twice. */
        private final int[] offsets;

        private TreeReader(String text) {
            this.text = text;
            int count = text.codePointCount(0, text.length());
            this.offsets = new int[count + 1];
            for (int index = 0, offset = 0; index <= count; index++) {
                offsets[index] = offset;
                offset += offset < text.length() ? Character.charCount(text.codePointAt(offset)) : 0;
            }
        }

        /**
         * @param at    where the key is, or the dash of an entry in a list
         * @param after the position behind the colon or the dash
         */
        private Node read(org.yaml.snakeyaml.nodes.Node node, String key, int at, int after) {
            List<String> comments = commentsAbove(at);
            int column = at - lineStart(at);
            if (node instanceof MappingNode map) {
                // Bukkit takes the last one when a name is there twice.
                Map<String, Node> children = new LinkedHashMap<>();
                for (NodeTuple entry : map.getValue()) {
                    if (entry.getKeyNode() instanceof org.yaml.snakeyaml.nodes.ScalarNode name) {
                        int colon = text.indexOf(':', offset(name.getEndMark()));
                        children.put(name.getValue(), read(entry.getValueNode(), name.getValue(),
                                offset(name.getStartMark()), colon + 1));
                    }
                }
                return new MapNode(key, comments, List.copyOf(children.values()));
            }
            if (node instanceof SequenceNode list) {
                int start = offset(list.getStartMark());
                boolean flow = list.getFlowStyle() == DumperOptions.FlowStyle.FLOW;
                List<Node> elements = new ArrayList<>();
                int end = start;
                for (org.yaml.snakeyaml.nodes.Node entry : list.getValue()) {
                    int behindDash = behindDash(offset(entry.getStartMark()));
                    Node element = read(entry, null, flow ? start : behindDash - 1, behindDash);
                    elements.add(element);
                    end = element instanceof ScalarNode scalar ? scalar.end() : offset(entry.getEndMark());
                }
                return new ListNode(key, comments, List.copyOf(elements), flow, column, after, start,
                        flow ? offset(list.getEndMark()) : end);
            }
            return scalar((org.yaml.snakeyaml.nodes.ScalarNode) node, key, comments, column);
        }

        private ScalarNode scalar(org.yaml.snakeyaml.nodes.ScalarNode node, String key, List<String> comments, int column) {
            int start = offset(node.getStartMark());
            int end = offset(node.getEndMark());
            String value = node.getValue();
            return switch (node.getScalarStyle()) {
                case LITERAL, FOLDED -> {
                    // The mark is behind the empty lines that follow.
                    while (end > start && Character.isWhitespace(text.charAt(end - 1))) {
                        end--;
                    }
                    yield new ScalarNode(key, comments, withoutLastBreak(value), AdminConfigValues.Kind.BLOCK,
                            false, value.endsWith("\n"), column, start, end);
                }
                case PLAIN -> {
                    AdminConfigValues.Decoded decoded = AdminConfigValues.decode(value);
                    yield new ScalarNode(key, comments, decoded.raw(), decoded.kind(), false, false, column, start, end);
                }
                default -> new ScalarNode(key, comments, value, AdminConfigValues.Kind.STRING, true, false, column, start, end);
            };
        }

        private int behindDash(int start) {
            int position = start;
            while (position > 0 && Character.isWhitespace(text.charAt(position - 1))) {
                position--;
            }
            return position > 0 && text.charAt(position - 1) == '-' ? position : start;
        }

        private int offset(Mark mark) {
            return offsets[Math.min(mark.getIndex(), offsets.length - 1)];
        }

        private int lineStart(int position) {
            return text.lastIndexOf('\n', position - 1) + 1;
        }

        private List<String> commentsAbove(int position) {
            List<String> comments = new ArrayList<>();
            int line = lineStart(position);
            while (line > 0) {
                int above = lineStart(line - 1);
                String comment = text.substring(above, line).trim();
                if (!comment.startsWith("#")) {
                    break;
                }
                comments.add(0, comment.substring(1).trim());
                line = above;
            }
            return List.copyOf(comments);
        }
    }
}
