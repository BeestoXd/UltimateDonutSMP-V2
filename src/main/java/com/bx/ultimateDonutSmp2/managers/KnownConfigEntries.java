package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.ConfigurationSection;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Remembers which entries of a list the plugin has already put into the config files.
 *
 * <p>A button, page, shop item or price that is on this list and missing in a file was deleted by the
 * owner, so it must not be added again (#428). An entry that isn't on the list is new and is added
 * once. Single settings aren't tracked: those are always completed with their default.</p>
 */
final class KnownConfigEntries {

    static final String FILE_NAME = "known-config-entries.txt";

    /** Sections that hold a list of similar things, of which an owner may remove some. */
    private static final Set<String> LISTS = Set.of(
            "BUTTONS", "PAGES", "AREAS", "ITEMS", "TYPES", "DROPS", "ALIASES", "SKINS", "WORLD-RANGES",
            "AMOUNT-LIMITS");
    private static final String SEPARATOR = ": ";
    private static final List<String> HEADER = List.of(
            "# Buttons, pages, shop items and prices the plugin has already added to your config files.",
            "# What is listed here and missing in a file was deleted by you and is not added again.",
            "# To get an entry back, delete its line here and restart the server.");

    private final Path file;
    private final boolean firstRun;
    private final Set<String> entries = new TreeSet<>();
    private boolean changed;

    private KnownConfigEntries(Path file) {
        this.file = file;
        this.firstRun = !Files.isRegularFile(file);
    }

    static KnownConfigEntries load(Path file) throws IOException {
        KnownConfigEntries known = new KnownConfigEntries(file);
        if (!known.firstRun) {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String entry = line.strip();
                if (!entry.isEmpty() && !entry.startsWith("#")) {
                    known.entries.add(entry);
                }
            }
        }
        return known;
    }

    /** Whether the files were last touched by a version that didn't keep this list. */
    boolean isFirstRun() {
        return firstRun;
    }

    boolean contains(String resourceName, String path) {
        // Versions without this list never added names with a colon, like POTION:SWIFTNESS, and nothing
        // below a number, like the pages of the help menu. What is missing there in their files was
        // deleted, or never there, and stays out as it did before.
        return entries.contains(resourceName + SEPARATOR + path)
                || firstRun && (path.indexOf(':') >= 0 || path.matches(".*\\.\\d+(\\..*)?"));
    }

    /** Notes all entries the shipped file has, whether they were just added or left out on purpose. */
    void addAll(String resourceName, ConfigurationSection bundled) {
        for (String path : bundled.getKeys(true)) {
            if (isEntry(resourceName, path)) {
                changed |= entries.add(resourceName + SEPARATOR + path);
            }
        }
    }

    void save() throws IOException {
        if (!changed) {
            return;
        }
        List<String> lines = new ArrayList<>(HEADER);
        lines.addAll(entries);
        Files.createDirectories(file.getParent());
        Files.write(file, lines, StandardCharsets.UTF_8);
        changed = false;
    }

    static boolean isEntry(String resourceName, String path) {
        String[] parts = path.split("\\.");
        if (parts.length < 2) {
            return false;
        }
        return switch (resourceName) {
            case "worth.yml" -> parts.length == 3 && "PRICES".equals(parts[0]);
            case "offenses.yml" -> parts.length == 2 && "offenses".equals(parts[0]);
            case "enchantments.yml" -> parts.length == 2;
            case "duels.yml" -> path.startsWith("START-COUNTDOWN.MESSAGES.")
                    || LISTS.contains(parts[parts.length - 2]);
            default -> !resourceName.startsWith("languages/") && LISTS.contains(parts[parts.length - 2]);
        };
    }
}
