package com.bx.ultimateDonutSmp2.migration;

import com.bx.ultimateDonutSmp2.utils.YamlLines;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeSet;

/**
 * Makes the first help page exist once in {@code menus.yml}.
 *
 * <p>Earlier versions shipped it twice, at the top of {@code GUIDE-MENU} and as page 1 under
 * {@code PAGES}. The menu only read the second one, so everything owners changed at the top was
 * ignored (#427). Their changes move to page 1, and the block at the top goes away.</p>
 */
public final class GuideFirstPage {

    private static final String ROOT = "GUIDE-MENU";
    private static final String PAGES = ROOT + ".PAGES";
    private static final List<String> PARTS = List.of("TITLE", "SIZE", "BUTTONS");
    private static final int INDENT = 2;

    private GuideFirstPage() {
    }

    /**
     * @param lines   the text of the owner's {@code menus.yml}, changed in place
     * @param menus   the same file, parsed
     * @param bundled the shipped {@code menus.yml}
     * @return whether the file still had the page twice
     */
    public static boolean tidy(List<String> lines, ConfigurationSection menus, ConfigurationSection bundled) {
        ConfigurationSection top = menus.getConfigurationSection(ROOT);
        if (top == null || top.getConfigurationSection("BUTTONS") == null) {
            return false;
        }

        ConfigurationSection pages = menus.getConfigurationSection(PAGES);
        ConfigurationSection first = pages == null ? null : pages.getConfigurationSection("1");
        if (pages == null || pages.getKeys(false).isEmpty()) {
            addFirstPage(lines);
        } else if (first != null
                && isShipped(PAGES + ".1", first, bundled)
                && !isShipped(ROOT, top, bundled)) {
            replaceFirstPage(lines, first);
        }
        removeTop(lines);
        return true;
    }

    /** Whether nobody changed the page since the plugin wrote it. */
    private static boolean isShipped(String path, ConfigurationSection page, ConfigurationSection bundled) {
        String text = text(page);
        ConfigurationSection current = bundled.getConfigurationSection(path);
        return current != null && text.equals(text(current))
                || FormerDefaultTexts.bundled().contains("MENUS." + path, text);
    }

    static String text(ConfigurationSection page) {
        StringJoiner text = new StringJoiner("\n");
        text.add(String.valueOf(page.get("TITLE"))).add(String.valueOf(page.get("SIZE")));
        ConfigurationSection buttons = page.getConfigurationSection("BUTTONS");
        if (buttons == null) {
            return text.toString();
        }
        for (String key : buttons.getKeys(false)) {
            text.add(key);
            ConfigurationSection button = buttons.getConfigurationSection(key);
            if (button == null) {
                continue;
            }
            for (String setting : new TreeSet<>(button.getKeys(true))) {
                if (!button.isConfigurationSection(setting)) {
                    Object value = button.get(setting);
                    text.add(setting + "=" + (value instanceof List<?>
                            ? String.join("\n", button.getStringList(setting))
                            : value));
                }
            }
        }
        return text.toString();
    }

    private static void addFirstPage(List<String> lines) {
        Map<String, YamlLines.Node> nodes = YamlLines.index(lines);
        YamlLines.Node root = nodes.get(ROOT);
        YamlLines.Node pages = nodes.get(PAGES);
        if (pages != null) {
            lines.remove(pages.lineIndex());
            nodes = YamlLines.index(lines);
        }
        int rootIndent = root.indent();
        List<String> page = new ArrayList<>();
        page.add(" ".repeat(rootIndent + INDENT) + "PAGES:");
        page.add(" ".repeat(rootIndent + 2 * INDENT) + "'1':");
        page.addAll(topParts(lines, nodes, rootIndent + 3 * INDENT));
        lines.addAll(YamlLines.end(lines, nodes.get(ROOT)), page);
    }

    private static void replaceFirstPage(List<String> lines, ConfigurationSection oldPage) {
        Map<String, YamlLines.Node> nodes = YamlLines.index(lines);
        YamlLines.Node page = firstPage(nodes);
        if (page == null) {
            return;
        }
        List<String> parts = topParts(lines, nodes, page.indent() + INDENT);
        List<String> old = lines.subList(page.lineIndex() + 1, YamlLines.end(lines, page));
        old.clear();
        lines.addAll(page.lineIndex() + 1, parts);
        keepCommands(lines, page.path(), oldPage.getConfigurationSection("BUTTONS"));
    }

    /** The block at the top never had the commands of the buttons, page 1 did. */
    private static void keepCommands(List<String> lines, String pagePath, ConfigurationSection oldButtons) {
        if (oldButtons == null) {
            return;
        }
        Map<String, String> commands = new LinkedHashMap<>();
        for (String key : oldButtons.getKeys(false)) {
            String command = oldButtons.getString(key + ".COMMAND");
            if (command != null) {
                commands.put(key, command);
            }
        }
        for (Map.Entry<String, String> command : commands.entrySet()) {
            Map<String, YamlLines.Node> nodes = YamlLines.index(lines);
            String path = pagePath + ".BUTTONS." + command.getKey();
            YamlLines.Node button = nodes.get(path);
            if (button != null
                    && !nodes.containsKey(path + ".COMMAND")
                    && !nodes.containsKey(path + ".ACTION")
                    && !nodes.containsKey(path + ".CLICK-MESSAGE")) {
                lines.add(YamlLines.end(lines, button),
                        " ".repeat(button.indent() + INDENT) + "COMMAND: " + command.getValue());
            }
        }
    }

    private static YamlLines.Node firstPage(Map<String, YamlLines.Node> nodes) {
        for (String key : List.of("'1'", "\"1\"", "1")) {
            YamlLines.Node node = nodes.get(PAGES + "." + key);
            if (node != null) {
                return node;
            }
        }
        return null;
    }

    private static List<String> topParts(List<String> lines, Map<String, YamlLines.Node> nodes, int indent) {
        List<String> parts = new ArrayList<>();
        for (String part : PARTS) {
            YamlLines.Node node = nodes.get(ROOT + "." + part);
            if (node == null) {
                continue;
            }
            int shift = indent - node.indent();
            for (String line : YamlLines.block(lines, node, true)) {
                parts.add(line.isBlank() ? "" : shift >= 0 ? " ".repeat(shift) + line : line.substring(-shift));
            }
        }
        return parts;
    }

    private static void removeTop(List<String> lines) {
        for (String part : PARTS) {
            YamlLines.Node node = YamlLines.index(lines).get(ROOT + "." + part);
            if (node != null) {
                int end = YamlLines.end(lines, node);
                lines.subList(YamlLines.commentStart(lines, node.lineIndex()), end).clear();
            }
        }
    }
}
