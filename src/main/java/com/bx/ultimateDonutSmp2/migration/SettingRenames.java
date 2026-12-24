package com.bx.ultimateDonutSmp2.migration;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Brings config and language files from an older install onto the current setting names.
 *
 * <p>The names are listed in {@code renamed-settings.yml}. Only the name at the start of a line is
 * replaced, so values, comments and order stay exactly as the server owner left them. Names a server
 * picks itself (a rank, an arena, a crate) are left alone.</p>
 */
public final class SettingRenames {

    private static final String RESOURCE = "/renamed-settings.yml";
    private static final String ANY = "*";

    /** Language files repeat the settings of these files under a root of their own. */
    private static final Map<String, String> LANGUAGE_ROOTS = Map.of(
            "MENUS", "menus.yml",
            "DEATH_MESSAGES", "death-messages.yml",
            "DIALOG", "dialog.yml",
            "MESSAGES", "messages.yml"
    );

    private final Map<String, String> names = new HashMap<>();
    private final Map<String, List<Rule>> paths = new HashMap<>();
    private final Map<String, List<List<String>>> serverOwned = new HashMap<>();

    SettingRenames(YamlConfiguration table) {
        ConfigurationSection everywhere = table.getConfigurationSection("NAMES");
        if (everywhere != null) {
            for (String oldName : everywhere.getKeys(false)) {
                names.put(oldName, everywhere.getString(oldName));
            }
        }
        ConfigurationSection inOnePlace = table.getConfigurationSection("PATHS");
        if (inOnePlace != null) {
            for (String file : inOnePlace.getKeys(false)) {
                ConfigurationSection rules = inOnePlace.getConfigurationSection(file);
                List<Rule> parsed = new ArrayList<>();
                for (String oldPath : rules.getKeys(false)) {
                    parsed.add(new Rule(split(oldPath), rules.getString(oldPath)));
                }
                paths.put(file, parsed);
            }
        }
        ConfigurationSection owned = table.getConfigurationSection("SERVER-OWNED");
        if (owned != null) {
            for (String file : owned.getKeys(false)) {
                serverOwned.put(file, owned.getStringList(file).stream().map(SettingRenames::split).toList());
            }
        }
    }

    /** The table shipped in the jar. */
    public static SettingRenames bundled() {
        return Bundled.TABLE;
    }

    /** Reads a yaml file from an older install without touching it on disk. */
    public YamlConfiguration read(String name, Path file) throws IOException, InvalidConfigurationException {
        List<String> lines = new ArrayList<>(Arrays.asList(
                Files.readString(file, StandardCharsets.UTF_8).split("\\R", -1)));
        apply(name, lines);
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.options().parseComments(true);
        configuration.loadFromString(String.join("\n", lines));
        return configuration;
    }

    /**
     * Replaces every old name in the lines of one file.
     *
     * @param name file name inside the plugin folder, for example {@code languages/en_US.yml}
     * @return how many names were replaced
     */
    public int apply(String name, List<String> lines) {
        List<Key> keys = keys(lines);
        Map<List<String>, Set<String>> siblings = new HashMap<>();
        for (Key key : keys) {
            siblings.computeIfAbsent(key.parent(), ignored -> new HashSet<>()).add(key.name());
        }

        int replaced = 0;
        for (Key key : keys) {
            String current = currentName(name, key.path());
            if (current.equals(key.name())) {
                continue;
            }
            // The file already has the current name next to the old one, and that value wins.
            if (!siblings.get(key.parent()).add(current)) {
                continue;
            }
            String line = lines.get(key.line());
            lines.set(key.line(), line.substring(0, key.start()) + current + line.substring(key.end()));
            replaced++;
        }
        return replaced;
    }

    /** What the last name of {@code oldPath} is called today. */
    String currentName(String file, List<String> oldPath) {
        String oldName = oldPath.get(oldPath.size() - 1);
        String source = file.replace('\\', '/');
        List<String> path = oldPath;
        if (source.startsWith("languages/")) {
            int rootLength = 1;
            String root = path.get(0);
            if (root.equals("CONFIG")) {
                rootLength = 2;
                source = path.size() < 2 ? "" : path.get(1).toLowerCase(Locale.ROOT).replace('_', '-') + ".yml";
            } else if (LANGUAGE_ROOTS.containsKey(root)) {
                source = LANGUAGE_ROOTS.get(root);
            } else {
                rootLength = 0;
            }
            if (path.size() <= rootLength) {
                return oldName;
            }
            path = path.subList(rootLength, path.size());
        }

        for (Rule rule : paths.getOrDefault(source, List.of())) {
            if (matches(rule.path(), path)) {
                return rule.currentName();
            }
        }
        List<String> parent = path.subList(0, path.size() - 1);
        for (List<String> owned : serverOwned.getOrDefault(source, List.of())) {
            if (matches(owned, parent)) {
                return oldName;
            }
        }
        return names.getOrDefault(oldName, oldName);
    }

    Map<String, String> names() {
        return Map.copyOf(names);
    }

    private static boolean matches(List<String> pattern, List<String> path) {
        if (pattern.size() != path.size()) {
            return false;
        }
        for (int index = 0; index < pattern.size(); index++) {
            if (!pattern.get(index).equals(ANY) && !pattern.get(index).equals(path.get(index))) {
                return false;
            }
        }
        return true;
    }

    private static List<String> split(String path) {
        return List.of(path.split("\\."));
    }

    // ---- finding the names in the text ----------------------------------------------------------

    /**
     * Lists the settings of a block style yaml file. Entries inside lists are skipped, and so are
     * the following lines of a value that runs over more than one line.
     */
    private static List<Key> keys(List<String> lines) {
        List<Key> keys = new ArrayList<>();
        List<Key> open = new ArrayList<>();
        List<Integer> listIndents = new ArrayList<>();
        int blockIndent = -1;
        char quote = 0;

        for (int number = 0; number < lines.size(); number++) {
            String line = lines.get(number);
            String text = line.strip();
            int indent = line.length() - line.stripLeading().length();

            if (quote != 0) {
                quote = quoteLeftOpen(quote + text);
                continue;
            }
            if (blockIndent >= 0) {
                if (text.isEmpty() || indent > blockIndent) {
                    continue;
                }
                blockIndent = -1;
            }
            if (text.isEmpty() || text.startsWith("#")) {
                continue;
            }

            boolean listEntry = text.equals("-") || text.startsWith("- ");
            while (!listIndents.isEmpty() && (indent < last(listIndents)
                    || (indent == last(listIndents) && !listEntry))) {
                listIndents.remove(listIndents.size() - 1);
            }
            if (listEntry) {
                if (listIndents.isEmpty() || last(listIndents) != indent) {
                    listIndents.add(indent);
                }
                quote = quoteLeftOpen(text.substring(1).strip());
                continue;
            }

            int colon = keyEnd(line, indent);
            if (colon < 0) {
                continue;
            }
            String value = line.substring(colon + 1);
            if (!listIndents.isEmpty()) {
                quote = quoteLeftOpen(value.strip());
                continue;
            }

            while (!open.isEmpty() && last(open).indent() >= indent) {
                open.remove(open.size() - 1);
            }
            int start = indent;
            int end = line.substring(0, colon).stripTrailing().length();
            char first = line.charAt(start);
            if ((first == '"' || first == '\'') && end - start >= 2) {
                start++;
                end--;
            }
            List<String> path = new ArrayList<>();
            if (!open.isEmpty()) {
                path.addAll(last(open).path());
            }
            path.add(line.substring(start, end));
            Key key = new Key(number, indent, start, end, List.copyOf(path));
            keys.add(key);

            String bare = withoutComment(value).strip();
            if (bare.isEmpty()) {
                open.add(key);
            } else if (bare.matches("[|>][-+0-9]*")) {
                blockIndent = indent;
            } else {
                quote = quoteLeftOpen(value.strip());
            }
        }
        return keys;
    }

    /** Position of the colon that ends the name on this line, or -1 when the line has no name. */
    private static int keyEnd(String line, int indent) {
        char first = line.charAt(indent);
        int from = indent;
        if (first == '"' || first == '\'') {
            from = line.indexOf(first, indent + 1);
            if (from < 0) {
                return -1;
            }
        }
        for (int index = from; index < line.length(); index++) {
            if (line.charAt(index) == ':'
                    && (index + 1 == line.length() || Character.isWhitespace(line.charAt(index + 1)))) {
                return index > indent ? index : -1;
            }
        }
        return -1;
    }

    /** The quote character a value still waits for at the end of the line, or 0. */
    private static char quoteLeftOpen(String value) {
        if (value.isEmpty() || (value.charAt(0) != '"' && value.charAt(0) != '\'')) {
            return 0;
        }
        char quote = value.charAt(0);
        for (int index = 1; index < value.length(); index++) {
            char current = value.charAt(index);
            if (quote == '"' && current == '\\') {
                index++;
            } else if (current == quote) {
                if (quote == '\'' && index + 1 < value.length() && value.charAt(index + 1) == quote) {
                    index++;
                } else {
                    return 0;
                }
            }
        }
        return quote;
    }

    private static String withoutComment(String value) {
        String text = value.strip();
        if (text.startsWith("\"") || text.startsWith("'")) {
            return value;
        }
        for (int index = 0; index < value.length(); index++) {
            if (value.charAt(index) == '#' && (index == 0 || Character.isWhitespace(value.charAt(index - 1)))) {
                return value.substring(0, index);
            }
        }
        return value;
    }

    private static <T> T last(List<T> list) {
        return list.get(list.size() - 1);
    }

    private record Rule(List<String> path, String currentName) {
    }

    private record Key(int line, int indent, int start, int end, List<String> path) {
        String name() {
            return path.get(path.size() - 1);
        }

        List<String> parent() {
            return path.subList(0, path.size() - 1);
        }
    }

    private static final class Bundled {
        private static final SettingRenames TABLE = load();

        private static SettingRenames load() {
            try (InputStream input = SettingRenames.class.getResourceAsStream(RESOURCE)) {
                if (input == null) {
                    throw new IllegalStateException("Missing " + RESOURCE + " in the plugin jar");
                }
                YamlConfiguration table = new YamlConfiguration();
                // File names and old paths contain dots, so a dot must not split them here.
                table.options().pathSeparator('\n');
                table.loadFromString(new String(input.readAllBytes(), StandardCharsets.UTF_8));
                return new SettingRenames(table);
            } catch (IOException | InvalidConfigurationException e) {
                throw new IllegalStateException("Could not read " + RESOURCE, e);
            }
        }
    }
}
