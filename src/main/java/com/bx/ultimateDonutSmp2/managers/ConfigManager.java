package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.migration.BuiltInTextSection;
import com.bx.ultimateDonutSmp2.migration.FormerDefaultTexts;
import com.bx.ultimateDonutSmp2.migration.GuideFirstPage;
import com.bx.ultimateDonutSmp2.migration.OldTranslations;
import com.bx.ultimateDonutSmp2.migration.RepeatedSections;
import com.bx.ultimateDonutSmp2.migration.SettingRenames;
import com.bx.ultimateDonutSmp2.migration.UpdatedServerDefaults;
import com.bx.ultimateDonutSmp2.utils.YamlLines;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class ConfigManager {

    private static final List<String> CONFIGURATION_RESOURCES = List.of(
            "config.yml",
            "death-messages.yml",
            "menus.yml",
            "dialog.yml",
            "scoreboard.yml",
            "shop.yml",
            "sounds.yml",
            "rtp.yml",
            "worth.yml",
            "amethyst-tools.yml",
            "ender-chest.yml",
            "invsee.yml",
            "freeze.yml",
            "auction-house.yml",
            "orders.yml",
            "enchantments.yml",
            "filter.yml",
            "duels.yml",
            "ffa.yml",
            "pvp.yml",
            "crates.yml",
            "spawners.yml",
            "spawn-stash.yml",
            "network.yml",
            "staff-mode.yml",
            "hide.yml",
            "database.yml",
            "server-wipe.yml",
            "discord.yml",
            "anvil-moderation.yml"
    );

    /** Yaml files synced into the data folder. Language files are not in this list. */
    public static List<String> bundledConfigurationNames() {
        return CONFIGURATION_RESOURCES;
    }

    private static final DateTimeFormatter BACKUP_TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");
    private static final Map<String, String> MISCASED_PLACEHOLDERS = createMiscasedPlaceholders();

    private final UltimateDonutSmp2 plugin;
    private final Set<String> invalidConfigurations = new HashSet<>();
    /** Per file, the entries of a list that the owner deleted. They stay out of the file and the menus. */
    private final Map<String, Set<String>> removedEntries = new HashMap<>();
    private final Map<String, YamlConfiguration> shippedConfigurations = new ConcurrentHashMap<>();
    private final Map<String, ReadFile> readFiles = new ConcurrentHashMap<>();
    private KnownConfigEntries knownEntries;
    private boolean updatedFromEarlierVersion;
    private File oldNamesBackup;

    private FileConfiguration config;
    private FileConfiguration messages;
    private FileConfiguration deathMessages;
    private FileConfiguration menus;
    private FileConfiguration dialog;
    private FileConfiguration scoreboard;
    private FileConfiguration shop;
    private FileConfiguration sounds;
    private FileConfiguration rtp;
    private FileConfiguration worth;
    private FileConfiguration amethystTools;
    private FileConfiguration enderChest;
    private FileConfiguration invsee;
    private FileConfiguration freeze;
    private FileConfiguration auctionHouse;
    private FileConfiguration orders;
    private FileConfiguration duels;
    private FileConfiguration ffa;
    private FileConfiguration pvp;
    private FileConfiguration crates;
    private FileConfiguration spawners;
    private FileConfiguration spawnStash;
    private FileConfiguration network;
    private FileConfiguration staffMode;
    private FileConfiguration hide;
    private FileConfiguration database;
    private FileConfiguration serverWipe;
    private FileConfiguration discord;
    private FileConfiguration anvilModeration;
    private FileConfiguration enchantments;
    private FileConfiguration filter;

    public ConfigManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        syncBundledConfigurations();
        reloadLoadedConfigurations();
    }

    public void reload() {
        syncBundledConfigurations();
        reloadLoadedConfigurations();
    }

    private void reloadLoadedConfigurations() {
        config       = load("config.yml", config);
        messages     = loadIfPresent("messages.yml", messages);
        deathMessages= load("death-messages.yml", deathMessages);
        menus        = load("menus.yml", menus);
        dialog       = load("dialog.yml", dialog);
        scoreboard   = load("scoreboard.yml", scoreboard);
        shop         = load("shop.yml", shop);
        sounds       = load("sounds.yml", sounds);
        rtp          = load("rtp.yml", rtp);
        worth        = load("worth.yml", worth);
        amethystTools = load("amethyst-tools.yml", amethystTools);
        enderChest   = load("ender-chest.yml", enderChest);
        invsee       = load("invsee.yml", invsee);
        freeze       = load("freeze.yml", freeze);
        auctionHouse = load("auction-house.yml", auctionHouse);
        orders       = load("orders.yml", orders);
        duels        = load("duels.yml", duels);
        ffa          = load("ffa.yml", ffa);
        pvp          = load("pvp.yml", pvp);
        crates       = load("crates.yml", crates);
        spawners     = load("spawners.yml", spawners);
        spawnStash   = load("spawn-stash.yml", spawnStash);
        network      = load("network.yml", network);
        staffMode    = load("staff-mode.yml", staffMode);
        hide         = load("hide.yml", hide);
        database     = load("database.yml", database);
        serverWipe   = load("server-wipe.yml", serverWipe);
        discord      = load("discord.yml", discord);
        anvilModeration = load("anvil-moderation.yml", anvilModeration);
        enchantments = load("enchantments.yml", enchantments);
        filter       = load("filter.yml", filter);
        updatedFromEarlierVersion = false;
    }

    private void syncBundledConfigurations() {
        File backupDirectory = new File(
                new File(plugin.getDataFolder(), "config-backups"),
                LocalDateTime.now().format(BACKUP_TIMESTAMP_FORMAT)
        );

        int created = 0;
        int updated = 0;
        int skipped = 0;

        knownEntries = loadKnownEntries();
        updatedFromEarlierVersion = knownEntries != null && knownEntries.isFirstRun();
        for (String name : CONFIGURATION_RESOURCES) {
            SyncResult result = syncBundledConfiguration(name, backupDirectory);
            if (result.created) {
                created++;
            }
            if (result.updated) {
                updated++;
            }
            if (result.skipped) {
                skipped++;
            }
        }

        saveKnownEntries();
        plugin.getLogger().info("Configuration sync complete: "
                + created + " created, "
                + updated + " updated"
                + (skipped > 0 ? ", " + skipped + " skipped" : "")
                + ".");
    }

    private SyncResult syncBundledConfiguration(String name, File backupDirectory) {
        SyncResult result = new SyncResult();
        File targetFile = new File(plugin.getDataFolder(), name);

        YamlConfiguration bundledDefault;
        try {
            bundledDefault = loadBundledYaml(name);
        } catch (IOException | InvalidConfigurationException | IllegalArgumentException e) {
            result.skipped = true;
            plugin.getLogger().log(Level.WARNING, "Skipping configuration sync for missing or invalid bundled resource: " + name, e);
            return result;
        }

        if (!targetFile.exists()) {
            if (copyBundledResource(name, targetFile, false)) {
                result.created = true;
                rememberEntries(name, bundledDefault);
            } else {
                result.skipped = true;
            }
            return result;
        }

        result.updated = updateSettingNames(name, targetFile);

        YamlConfiguration current;
        try {
            current = loadYamlFile(targetFile);
        } catch (IOException | InvalidConfigurationException e) {
            invalidConfigurations.add(name);
            result.skipped = true;
            plugin.getLogger().log(Level.SEVERE,
                    "Skipping configuration sync for invalid YAML without replacing the original file: "
                            + targetFile.getPath(),
                    e);
            backupExistingFile(targetFile, backupDirectory);
            return result;
        }

        TextFileContent currentText;
        try {
            currentText = readTextFile(targetFile);
        } catch (IOException e) {
            result.skipped = true;
            plugin.getLogger().log(Level.WARNING, "Failed to read configuration for line-preserving sync: "
                    + targetFile.getPath(), e);
            return result;
        }

        int removedCopies = removeRepeatedSections(name, currentText.lines(), bundledDefault);
        boolean guideTidied = "menus.yml".equals(name)
                && GuideFirstPage.tidy(currentText.lines(), current, bundledDefault);
        if (removedCopies > 0 || guideTidied) {
            try {
                current = loadYamlLines(currentText.lines());
            } catch (InvalidConfigurationException e) {
                result.skipped = true;
                plugin.getLogger().log(Level.WARNING, "Could not tidy up " + targetFile.getPath(), e);
                return result;
            }
        }

        int mergedPaths = mergeBundledDefaults(name, currentText.lines(), current, bundledDefault);
        rememberEntries(name, bundledDefault);
        int repairedLines = repairMiscasedPlaceholders(name, currentText.lines());
        if (mergedPaths == 0 && repairedLines == 0 && removedCopies == 0 && !guideTidied) {
            return result;
        }

        try {
            validateYamlLines(currentText.lines());
            if (!backupExistingFile(targetFile, backupDirectory)) {
                result.skipped = true;
                plugin.getLogger().warning("Skipped configuration sync because backup creation failed: "
                        + targetFile.getPath());
                return result;
            }
            writeTextFileAtomically(targetFile, currentText);
            result.updated = true;
            if (mergedPaths > 0) {
                plugin.getLogger().info("Added " + mergedPaths + " missing bundled default path(s) to " + name + ".");
            }
            if (repairedLines > 0) {
                plugin.getLogger().info("Repaired " + repairedLines
                        + " mis-cased placeholder line(s) in " + name + ".");
            }
            if (removedCopies > 0) {
                plugin.getLogger().info("Removed " + removedCopies + " repeated section(s) from " + name + ".");
            }
            if (guideTidied) {
                plugin.getLogger().info("GUIDE-MENU in menus.yml had the first help page twice. "
                        + "It is now only under PAGES, with the changes you made. The previous file is in "
                        + backupDirectory.getPath() + ".");
            }
        } catch (IOException | InvalidConfigurationException e) {
            result.skipped = true;
            plugin.getLogger().log(Level.WARNING, "Failed to save synced configuration " + targetFile.getPath(), e);
        }
        return result;
    }

    /**
     * Moves a file from an older install onto the current setting names. Runs before the defaults
     * are merged, otherwise the merge would add every renamed setting again with its default value.
     */
    private boolean updateSettingNames(String name, File file) {
        if (!file.isFile()) {
            return false;
        }
        try {
            TextFileContent text = readTextFile(file);
            int renamed = SettingRenames.bundled().apply(name, text.lines());
            if (renamed == 0) {
                return false;
            }
            validateYamlLines(text.lines());
            File backupDirectory = oldNamesBackupDirectory(file);
            if (!backupExistingFile(file, backupDirectory)) {
                plugin.getLogger().warning("Kept the old setting names in " + name
                        + " because the file could not be backed up.");
                return false;
            }
            writeTextFileAtomically(file, text);
            plugin.getLogger().info("Updated " + renamed + " setting name(s) in " + name
                    + ". The previous file is in " + backupDirectory.getPath() + ".");
            return true;
        } catch (InvalidConfigurationException e) {
            // Broken yaml is reported, and left as it is, by the code that loads the file next.
            return false;
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not update the setting names in " + file.getPath(), e);
            return false;
        }
    }

    /**
     * One folder for all files of an update. It is not the folder of the merge that follows, which
     * would replace the backup of the untouched file with the renamed one.
     */
    private File oldNamesBackupDirectory(File file) {
        if (oldNamesBackup == null || new File(oldNamesBackup, file.getName()).exists()) {
            oldNamesBackup = new File(
                    new File(plugin.getDataFolder(), "config-backups"),
                    LocalDateTime.now().format(BACKUP_TIMESTAMP_FORMAT) + "-old-names"
            );
        }
        return oldNamesBackup;
    }

    private List<String> readBundledResourceLines(String name) throws IOException {
        String content = new String(readBundledResourceBytes(name), StandardCharsets.UTF_8);
        return new ArrayList<>(Arrays.asList(content.split("\\R", -1)));
    }

    private TextFileContent readTextFile(File file) throws IOException {
        String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        String lineSeparator = detectLineSeparator(content);
        boolean trailingLineSeparator = content.endsWith("\r\n")
                || content.endsWith("\n")
                || content.endsWith("\r");
        List<String> lines = new ArrayList<>(Arrays.asList(content.split("\\r\\n|\\n|\\r", -1)));
        if (trailingLineSeparator && !lines.isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        return new TextFileContent(lines, lineSeparator, trailingLineSeparator);
    }

    private String detectLineSeparator(String content) {
        int crlf = content.indexOf("\r\n");
        int lf = content.indexOf('\n');
        int cr = content.indexOf('\r');
        if (crlf >= 0 && (lf < 0 || crlf <= lf) && (cr < 0 || crlf <= cr)) {
            return "\r\n";
        }
        if (lf >= 0 && (cr < 0 || lf < cr)) {
            return "\n";
        }
        if (cr >= 0) {
            return "\r";
        }
        return System.lineSeparator();
    }

    private void writeTextFileAtomically(File file, TextFileContent content) throws IOException {
        Path target = file.toPath();
        Path parent = target.getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "." + file.getName() + ".", ".tmp");
        try {
            Files.writeString(temporary, content.serialize(), StandardCharsets.UTF_8);
            Files.move(
                    temporary,
                    target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /**
     * A July 2026 casing pass over the bundled text upper-cased the "x" inside placeholder names as
     * well, so menus.yml and the language files briefly shipped tokens like {neXt_multiplier}. The
     * bundled copies were corrected a week later, but the merge below only ever adds missing paths,
     * so a config written during that window keeps the broken spelling and the menu prints it as raw
     * text. Nothing in the plugin has ever read these spellings, which is what makes rewriting them
     * safe rather than an edit to an admin's own wording.
     */
    private int repairMiscasedPlaceholders(String resourceName, List<String> lines) {
        if (!isPlaceholderRepairTarget(resourceName)) {
            return 0;
        }

        int repaired = 0;
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            String updated = line;
            for (Map.Entry<String, String> placeholder : MISCASED_PLACEHOLDERS.entrySet()) {
                updated = updated.replace(placeholder.getKey(), placeholder.getValue());
            }
            if (!updated.equals(line)) {
                lines.set(index, updated);
                repaired++;
            }
        }
        return repaired;
    }

    private boolean isPlaceholderRepairTarget(String resourceName) {
        return resourceName != null
                && ("menus.yml".equals(resourceName) || resourceName.startsWith("languages/"));
    }

    private static Map<String, String> createMiscasedPlaceholders() {
        Map<String, String> placeholders = new LinkedHashMap<>();
        placeholders.put("{conteXt}", "{context}");
        placeholders.put("{eXpires_at}", "{expires_at}");
        placeholders.put("{eXpires}", "{expires}");
        placeholders.put("{maX_attempts}", "{max_attempts}");
        placeholders.put("{maX_formatted}", "{max_formatted}");
        placeholders.put("{maX_members}", "{max_members}");
        placeholders.put("{maX_page}", "{max_page}");
        placeholders.put("{maX_radius}", "{max_radius}");
        placeholders.put("{maX_samples}", "{max_samples}");
        placeholders.put("{maX}", "{max}");
        placeholders.put("{neXt_goal}", "{next_goal}");
        placeholders.put("{neXt_multiplier}", "{next_multiplier}");
        placeholders.put("{neXt_page}", "{next_page}");
        placeholders.put("{neXt_rotation}", "{next_rotation}");
        placeholders.put("{prefiX}", "{prefix}");
        placeholders.put("{X}", "{x}");
        return placeholders;
    }

    private int mergeBundledDefaults(
            String resourceName,
            List<String> currentLines,
            YamlConfiguration current,
            YamlConfiguration bundledDefault
    ) {
        List<String> bundledLines;
        try {
            bundledLines = readBundledResourceLines(resourceName);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to read bundled configuration lines for " + resourceName, e);
            return 0;
        }

        return mergeBundledDefaults(resourceName, currentLines, bundledLines, current, bundledDefault);
    }

    private KnownConfigEntries loadKnownEntries() {
        try {
            return KnownConfigEntries.load(
                    plugin.getDataFolder().toPath().resolve("data").resolve(KnownConfigEntries.FILE_NAME));
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not read " + KnownConfigEntries.FILE_NAME
                    + ", deleted buttons and prices may come back this time", e);
            return null;
        }
    }

    private void saveKnownEntries() {
        if (knownEntries == null) {
            return;
        }
        try {
            knownEntries.save();
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not save " + KnownConfigEntries.FILE_NAME, e);
        }
    }

    private void rememberEntries(String resourceName, YamlConfiguration bundledDefault) {
        if (knownEntries != null) {
            knownEntries.addAll(resourceName, bundledDefault);
        }
    }

    private int removeRepeatedSections(String resourceName, List<String> lines, YamlConfiguration bundledDefault) {
        try {
            return RepeatedSections.remove(lines, readBundledResourceLines(resourceName), bundledDefault);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to read bundled configuration lines for " + resourceName, e);
            return 0;
        }
    }

    /**
     * The entries an owner deleted: the plugin added them before, and the list they belong to is
     * still in the file. When the whole list is gone, everything in it is added again.
     */
    private Set<String> findRemovedEntries(
            String resourceName,
            YamlConfiguration current,
            YamlConfiguration bundledDefault,
            Set<String> writtenPaths
    ) {
        Set<String> removed = new HashSet<>();
        if (knownEntries == null) {
            return removed;
        }
        for (String path : bundledDefault.getKeys(true)) {
            String list = YamlLines.parentPath(path);
            if (KnownConfigEntries.isEntry(resourceName, path)
                    && !current.contains(path, true)
                    && !writtenPaths.contains(path)
                    && (current.contains(list, true) || writtenPaths.contains(list))
                    && knownEntries.contains(resourceName, path)) {
                removed.add(path);
            }
        }
        return removed;
    }

    private int mergeBundledDefaults(
            String resourceName,
            List<String> currentLines,
            List<String> shippedLines,
            YamlConfiguration current,
            YamlConfiguration bundledDefault
    ) {
        int changes = 0;
        List<String> bundledLines = UpdatedServerDefaults.bundled().applyTo(resourceName, shippedLines);
        Map<String, YamlLines.Node> bundledLineIndex = YamlLines.index(bundledLines);
        Set<String> insertedSubtrees = new HashSet<>();
        // A key without a value is there as well, although the parsed file doesn't have it (#429).
        Set<String> writtenPaths = Set.copyOf(YamlLines.index(currentLines).keySet());
        Set<String> removed = findRemovedEntries(resourceName, current, bundledDefault, writtenPaths);
        removedEntries.put(resourceName, removed);
        Set<String> missingShopRoots = missingShopCategoryRoots(resourceName, current, writtenPaths, bundledDefault);

        for (String path : bundledDefault.getKeys(true)) {
            boolean allowMissingShopRoot = missingShopRoots.contains(path);
            if ((!allowMissingShopRoot && isUserManagedBundledPath(resourceName, path))
                    || isUnderAnyPath(insertedSubtrees, path)
                    || removed.contains(path)
                    || isUnderAnyPath(removed, path)
                    || !current.contains(path, true) && writtenPaths.contains(path)) {
                continue;
            }

            if (bundledDefault.isConfigurationSection(path)) {
                if (!current.contains(path, true) && !hasScalarParent(current, path)) {
                    if (insertBundledPathBlock(currentLines, bundledLines, bundledLineIndex, path)) {
                        insertedSubtrees.add(path);
                        changes += countBundledDefaultPaths(resourceName, bundledDefault, path);
                    }
                }
                continue;
            }

            if (!current.contains(path, true) && !isPricedInAnotherCategory(resourceName, current, path)) {
                if (!hasScalarParent(current, path)) {
                    if (insertBundledPathBlock(currentLines, bundledLines, bundledLineIndex, path)) {
                        changes++;
                    }
                }
            }
        }

        return changes;
    }

    /**
     * Older {@code shop.yml} files predate the legacy category shop. When {@code CATEGORIES} is
     * completely absent, install {@code CATEGORIES} and its bundled category pages once. Once
     * {@code CATEGORIES} exists in the file, every category and page stays admin-owned so deleted
     * defaults never come back.
     */
    private static Set<String> missingShopCategoryRoots(
            String resourceName,
            YamlConfiguration current,
            Set<String> writtenPaths,
            YamlConfiguration bundledDefault
    ) {
        if (!"shop.yml".equals(resourceName)
                || current.contains("CATEGORIES", true)
                || writtenPaths.contains("CATEGORIES")) {
            return Set.of();
        }
        ConfigurationSection bundledCategories = bundledDefault.getConfigurationSection("CATEGORIES");
        if (bundledCategories == null) {
            return Set.of();
        }

        Set<String> roots = new HashSet<>();
        roots.add("CATEGORIES");
        for (String key : bundledCategories.getKeys(false)) {
            ConfigurationSection category = bundledCategories.getConfigurationSection(key);
            if (category == null) {
                continue;
            }
            String opensPage = category.getString("OPENS-PAGE");
            if (opensPage == null || opensPage.isBlank()) {
                continue;
            }
            String pageSection = opensPage.replace("{", "").replace("}", "").trim();
            if (!pageSection.isEmpty()
                    && bundledDefault.isConfigurationSection(pageSection)
                    && !current.contains(pageSection, true)
                    && !writtenPaths.contains(pageSection)) {
                roots.add(pageSection);
            }
        }
        return roots;
    }

    /**
     * The first category that lists an item sets its price. When the file already prices the item in
     * another category than the bundled one, adding it again could replace the owner's price.
     */
    static boolean isPricedInAnotherCategory(String resourceName, ConfigurationSection current, String path) {
        String root = "PRICES.";
        int itemStart = path.startsWith(root) ? path.indexOf('.', root.length()) + 1 : 0;
        if (itemStart == 0 || !"worth.yml".equals(resourceName)) {
            return false;
        }
        ConfigurationSection prices = current.getConfigurationSection("PRICES");
        if (prices == null) {
            return false;
        }
        String item = path.substring(itemStart);
        for (String category : prices.getKeys(false)) {
            ConfigurationSection items = prices.getConfigurationSection(category);
            if (items != null && items.contains(item, true)) {
                return true;
            }
        }
        return false;
    }

    private boolean insertBundledPathBlock(
            List<String> currentLines,
            List<String> bundledLines,
            Map<String, YamlLines.Node> bundledLineIndex,
            String path
    ) {
        YamlLines.Node bundledNode = bundledLineIndex.get(path);
        if (bundledNode == null) {
            return false;
        }

        Map<String, YamlLines.Node> currentLineIndex = YamlLines.index(currentLines);
        String section = YamlLines.parentPath(path);
        YamlLines.Node sectionNode = currentLineIndex.get(section);
        if (!section.isEmpty() && (sectionNode == null || !sectionNode.sectionSyntax())) {
            // The section is written on one line as {a: b}, or it is one that stays out of the file.
            return false;
        }
        int insertAt = findBundledOrderInsertionIndex(currentLines, currentLineIndex, bundledLineIndex, path);
        List<String> block = YamlLines.block(bundledLines, bundledNode, true);
        // The owner may use more spaces per level than the shipped files do.
        int indent = currentLineIndex.values().stream()
                .filter(node -> YamlLines.parentPath(node.path()).equals(section))
                .mapToInt(YamlLines.Node::indent)
                .findFirst()
                .orElseGet(() -> sectionNode == null ? 0 : sectionNode.indent() + 2);
        YamlLines.insert(currentLines, insertAt, YamlLines.shifted(block, indent - bundledNode.indent()));
        return true;
    }

    private int findBundledOrderInsertionIndex(
            List<String> currentLines,
            Map<String, YamlLines.Node> currentLineIndex,
            Map<String, YamlLines.Node> bundledLineIndex,
            String path
    ) {
        List<YamlLines.Node> siblings = bundledLineIndex.values().stream()
                .filter(node -> YamlLines.parentPath(node.path()).equals(YamlLines.parentPath(path)))
                .toList();

        int siblingIndex = -1;
        for (int index = 0; index < siblings.size(); index++) {
            if (siblings.get(index).path().equals(path)) {
                siblingIndex = index;
                break;
            }
        }

        for (int index = siblingIndex - 1; index >= 0; index--) {
            YamlLines.Node currentSibling = currentLineIndex.get(siblings.get(index).path());
            if (currentSibling != null) {
                return YamlLines.end(currentLines, currentSibling);
            }
        }

        for (int index = siblingIndex + 1; index < siblings.size(); index++) {
            YamlLines.Node currentSibling = currentLineIndex.get(siblings.get(index).path());
            if (currentSibling != null) {
                return YamlLines.commentStart(currentLines, currentSibling.lineIndex());
            }
        }

        YamlLines.Node parent = currentLineIndex.get(YamlLines.parentPath(path));
        if (parent != null) {
            return YamlLines.end(currentLines, parent);
        }
        return currentLines.size();
    }

    private boolean isUnderAnyPath(Set<String> parentPaths, String path) {
        for (String parentPath : parentPaths) {
            if (path.startsWith(parentPath + ".")) {
                return true;
            }
        }
        return false;
    }

    private int countBundledDefaultPaths(String resourceName, YamlConfiguration bundledDefault, String rootPath) {
        int count = 0;
        for (String path : bundledDefault.getKeys(true)) {
            if (isUserManagedBundledPath(resourceName, path)) {
                continue;
            }
            if (path.equals(rootPath) || path.startsWith(rootPath + ".")) {
                count++;
            }
        }
        return Math.max(1, count);
    }

    private void validateYamlLines(List<String> lines) throws InvalidConfigurationException {
        loadYamlLines(lines);
    }

    private YamlConfiguration loadYamlLines(List<String> lines) throws InvalidConfigurationException {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.options().parseComments(true);
        configuration.loadFromString(String.join("\n", lines) + "\n");
        return configuration;
    }

    /**
     * The first bundled Amethyst Crate named its rewards "Amethyst Tree Chopper / Sell Axe / Drill /
     * Shovel" while the tools it hands out are the Shard Axe / Sell Axe / Pickaxe / Shovel (#317).
     * Crates are admin-owned and never re-merged, so a name still holding exactly that old default
     * is renamed once; anything an admin changed is left alone.
     */
    static boolean migrateAmethystCrateRewardNames(FileConfiguration crates) {
        if (crates == null) {
            return false;
        }
        String base = "CRATES.amethyst.REWARDS.";
        String[][] renames = {
                {"amethyst_tree_chopper", "&#9B59B6&lAmethyst Tree Chopper", "&#9B59B6&lShard Axe"},
                {"amethyst_sell_axe", "&#9B59B6&lAmethyst Sell Axe", "&#9B59B6&lShard Sell Axe"},
                {"amethyst_drill", "&#9B59B6&lAmethyst Drill", "&#9B59B6&lShard Pickaxe"},
                {"amethyst_shovel", "&#9B59B6&lAmethyst Shovel", "&#9B59B6&lShard Shovel"}
        };
        boolean changed = false;
        for (String[] rename : renames) {
            String path = base + rename[0] + ".DISPLAY.DISPLAY-NAME";
            if (rename[1].equals(crates.getString(path))) {
                crates.set(path, rename[2]);
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Replaces the older shipped countdown cues (enderman teleport, dry hi-hat, firework blast)
     * with note block pling / experience orb cues while leaving custom edits and explicit mutes intact.
     */
    static boolean migrateCountdownSounds(FileConfiguration sounds) {
        if (sounds == null) {
            return false;
        }
        String[][] replacements = {
                {"TELEPORT.COUNTDOWN", "minecraft:entity.enderman.teleport|1.0|1.0", "minecraft:block.note_block.pling|0.9|1.0"},
                {"GROUP-RTP.COUNTDOWN", "minecraft:block.note_block.hat|0.9|1.5", "minecraft:block.note_block.pling|0.9|1.1"},
                {"DUELS.START-COUNTDOWN.PER-SECOND.5", "minecraft:block.note_block.hat|1.0|1.0", "minecraft:block.note_block.pling|0.9|0.8"},
                {"DUELS.START-COUNTDOWN.PER-SECOND.4", "minecraft:block.note_block.hat|1.0|1.0", "minecraft:block.note_block.pling|0.9|0.9"},
                {"DUELS.START-COUNTDOWN.PER-SECOND.3", "minecraft:block.note_block.hat|1.0|1.0", "minecraft:block.note_block.pling|0.9|1.0"},
                {"DUELS.START-COUNTDOWN.PER-SECOND.2", "minecraft:block.note_block.hat|1.0|1.0", "minecraft:block.note_block.pling|0.9|1.15"},
                {"DUELS.START-COUNTDOWN.PER-SECOND.1", "minecraft:block.note_block.hat|1.0|1.0", "minecraft:block.note_block.pling|0.9|1.3"},
                {"DUELS.START-COUNTDOWN.START-SOUND", "minecraft:entity.firework_rocket.blast|1.0|1.0", "minecraft:entity.experience_orb.pickup|1.0|1.5"}
        };
        boolean changed = false;
        for (String[] entry : replacements) {
            if (entry[1].equals(sounds.getString(entry[0]))) {
                sounds.set(entry[0], entry[2]);
                changed = true;
            }
        }
        return changed;
    }

    static boolean isUserManagedBundledPath(String resourceName, String path) {
        // Crate definitions are live server content. The bundled CRATES tree is only
        // an initial example and must not be merged back after admins edit/delete it.
        if ("crates.yml".equals(resourceName)
                && (path.equals("CRATES") || path.startsWith("CRATES."))) {
            return true;
        }

        // Key-all random weights are keyed by live crate ids, so the bundled crate
        // examples must not be merged back after admins delete or replace them. The KEYS section
        // itself stays mergeable so configs that predate the feature still receive it once.
        if ("config.yml".equals(resourceName)
                && path.startsWith("KEY-GIVEAWAY.RANDOM.KEYS.")) {
            return true;
        }

        // Per-rank shard payouts are keyed by permission nodes managed by server admins.
        if ("config.yml".equals(resourceName)
                && (path.startsWith("SHARDS.SERVER-WIDE.RANK-AMOUNTS.")
                || path.matches("SHARDS\\.CUBOIDS\\.REGIONS\\.[^.]+\\.RANK-AMOUNTS\\..+"))) {
            return true;
        }

        // Arena sections are written by admin commands and store live map/region data.
        if (("duels.yml".equals(resourceName) || "ffa.yml".equals(resourceName))
                && (path.equals("ARENA_SETTINGS") || path.startsWith("ARENA_SETTINGS."))) {
            return true;
        }

        // The ranked arena writes its geometry and its kits from /pvp, so both trees are live
        // server content and must survive a config update that would otherwise restore the
        // bundled empty arena and kit list.
        if ("pvp.yml".equals(resourceName)
                && (path.equals("ARENA") || path.startsWith("ARENA.")
                || path.equals("KITS") || path.startsWith("KITS.")
                || path.equals("RANKS") || path.startsWith("RANKS."))) {
            return true;
        }

        // Order permission limits are customized by server admins.
        // Do not merge bundled permission defaults into the live permission map.
        if ("orders.yml".equals(resourceName)
                && (path.equals("SETTINGS.MAX_ACTIVE_ORDERS_BY_PERMISSION")
                || path.startsWith("SETTINGS.MAX_ACTIVE_ORDERS_BY_PERMISSION."))) {
            return true;
        }

        // The same for auctions. The section itself stays mergeable for files that predate it.
        if ("auction-house.yml".equals(resourceName)
                && path.startsWith("SETTINGS.MAX_ACTIVE_LISTINGS_BY_PERMISSION.")) {
            return true;
        }

        // What a spawner drops decides about the economy, so a running server doesn't get new drops.
        if ("spawners.yml".equals(resourceName) && path.matches("TYPES\\.[^.]+\\.DROPS\\..+")) {
            return true;
        }

        // Bot settings and item definitions are customized by server admins.
        if (("orders.yml".equals(resourceName) || "auction-house.yml".equals(resourceName))
                && (path.equals("BOTS") || path.startsWith("BOTS.") || path.equals("ITEMS") || path.startsWith("ITEMS."))) {
            return true;
        }

        // Staff mode custom items are live server content. The bundled example is only a starting
        // point and must not be merged back after admins edit or delete it. The CUSTOM-ITEMS section
        // itself stays mergeable so configs that predate the feature still receive it once.
        if ("staff-mode.yml".equals(resourceName)
                && path.startsWith("CUSTOM-ITEMS.")) {
            return true;
        }

        // Rank cooldown and queue permission entries are live server content keyed by the ranks a server
        // actually runs, so the bundled vip examples must not be merged back after admins delete
        // or replace them. The RANK-COOLDOWNS section itself stays mergeable so configs that
        // predate the feature still receive it once.
        if ("rtp.yml".equals(resourceName)
                && (path.startsWith("SETTINGS.RANK-COOLDOWNS.PERMISSIONS.")
                || path.startsWith("SETTINGS.PRIORITY-QUEUE.PERMISSIONS."))) {
            return true;
        }

        // Ender Chest row permission entries are keyed by a server's own ranks for the same reason,
        // so the bundled vip examples must not come back once admins delete or replace them.
        if ("ender-chest.yml".equals(resourceName)
                && path.startsWith("ENDER-CHEST.ROW-PERMISSIONS.PERMISSIONS.")) {
            return true;
        }

        // Home limit permission entries are keyed by a server's own ranks for the same reason,
        // so the bundled vip examples must not come back once admins delete or replace them.
        if ("config.yml".equals(resourceName)
                && path.startsWith("SETTINGS.HOME-PERMISSIONS.PERMISSIONS.")) {
            return true;
        }

        // Per-rank join, leave and first-join wording is keyed by a server's own ranks too, so the
        // bundled vip examples must not come back once admins delete or replace them. Each
        // BY-PERMISSION section itself stays mergeable so configs that predate the feature still
        // receive it once.
        if ("config.yml".equals(resourceName)
                && (path.startsWith("SERVER-NOTIFICATIONS.JOIN.BY-PERMISSION.")
                || path.startsWith("SERVER-NOTIFICATIONS.LEAVE.BY-PERMISSION.")
                || path.startsWith("SERVER-NOTIFICATIONS.FIRST-JOIN.BY-PERMISSION."))) {
            return true;
        }

        // Ranks menu buttons, rules pages, servers menu entries, and spawn/afk teleport areas
        // are each keyed by something the server owns rather than the plugin: a rank it sells,
        // a rules page it wrote, a network id, or an area configured in-game. A renamed, modified
        // or deleted entry must not come back on its old slot and collide with whatever replaced
        // it. The sections themselves stay mergeable so configs that predate any of these menus
        // still receive them once.
        if ("menus.yml".equals(resourceName)
                && (path.startsWith("RANK-STORE-MENU.BUTTONS.")
                || path.startsWith("RULE-PAGES-MENU.BUTTONS.")
                || path.startsWith("SERVERS-MENU.SERVERS.")
                || path.startsWith("SPAWN-PICKER-MENU.AREAS.")
                || path.startsWith("AFK-PICKER-MENU.AREAS."))) {
            return true;
        }

        // Network server entries can be expanded per deployment.
        if ("network.yml".equals(resourceName)
                && path.startsWith("NETWORK-STATUS.SERVERS.")) {
            return true;
        }

        // UNLISTED is one new pricing mode. Shop files that predate it still need the WORTH
        // default inserted once. Prices under FIXED-ITEMS stay with the rest of shop.yml, so an
        // admin's own list is never replaced and the commented examples are not written back as live prices.
        if ("shop.yml".equals(resourceName) && "QUICK-BUY.PRICING.UNLISTED".equals(path)) {
            return false;
        }

        // Shop categories and shop menus are customized by server admins.
        return "shop.yml".equals(resourceName)
                && !path.equals("SHOP-GUI") && !path.startsWith("SHOP-GUI.")
                && !path.equals("RETURN-BUTTON") && !path.startsWith("RETURN-BUTTON.");
    }

    private boolean hasScalarParent(ConfigurationSection configuration, String path) {
        int dotIndex = path.indexOf('.');
        while (dotIndex > 0) {
            String parentPath = path.substring(0, dotIndex);
            if (configuration.contains(parentPath, true)
                    && !configuration.isConfigurationSection(parentPath)) {
                return true;
            }
            dotIndex = path.indexOf('.', dotIndex + 1);
        }
        return false;
    }

    private YamlConfiguration loadBundledYaml(String name) throws IOException, InvalidConfigurationException {
        try (InputStream input = plugin.getResource(name)) {
            if (input == null) {
                throw new IllegalArgumentException("Resource not found in jar: " + name);
            }

            try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                YamlConfiguration configuration = new YamlConfiguration();
                configuration.options().parseComments(true);
                configuration.load(reader);
                return configuration;
            }
        }
    }

    private YamlConfiguration loadYamlFile(File file) throws IOException, InvalidConfigurationException {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.options().parseComments(true);
        try (Reader reader = new InputStreamReader(new java.io.FileInputStream(file), StandardCharsets.UTF_8)) {
            configuration.load(reader);
        }
        return configuration;
    }

    private boolean copyBundledResource(String name, File target, boolean replace) {
        try (InputStream input = plugin.getResource(name)) {
            if (input == null) {
                plugin.getLogger().warning("Resource not found in jar: " + name);
                return false;
            }

            Files.createDirectories(target.getParentFile().toPath());
            if (replace) {
                Files.copy(input, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.copy(input, target.toPath());
            }
            return true;
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to copy bundled resource " + name + " to " + target.getPath(), e);
            return false;
        }
    }

    private byte[] readBundledResourceBytes(String name) throws IOException {
        try (InputStream input = plugin.getResource(name)) {
            if (input == null) {
                throw new IllegalArgumentException("Resource not found in jar: " + name);
            }
            return input.readAllBytes();
        }
    }

    private boolean backupExistingFile(File file, File backupDirectory) {
        if (!file.exists()) {
            return true;
        }

        File backup = new File(backupDirectory, file.getName());
        try {
            Files.createDirectories(backupDirectory.toPath());
            Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to back up " + file.getPath(), e);
            return false;
        }
    }

    /**
     * Player-facing command text now lives in {@code languages/<locale>.yml} under {@code MESSAGES}.
     * A leftover {@code messages.yml} from an older install is still read as a fallback, but new
     * servers never receive that file.
     */
    private FileConfiguration loadIfPresent(String name, FileConfiguration previousConfiguration) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            YamlConfiguration empty = new YamlConfiguration();
            empty.options().parseComments(true);
            return empty;
        }
        return load(name, previousConfiguration);
    }

    private FileConfiguration load(String name, FileConfiguration previousConfiguration) {
        File file = new File(plugin.getDataFolder(), name);
        updateSettingNames(name, file);
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.options().parseComments(true);

        try {
            try (Reader reader = new InputStreamReader(new java.io.FileInputStream(file), StandardCharsets.UTF_8)) {
                configuration.load(reader);
            }
            invalidConfigurations.remove(name);
            // Both repair files that an earlier version damaged. Later on the owner decides (#428).
            if ("menus.yml".equals(name) && (configuration.contains("SETTINGS-MENU-LEGACY")
                    || updatedFromEarlierVersion && hasLegacyButtons(configuration))) {
                if (plugin != null) {
                    plugin.getLogger().warning("Detected legacy menus.yml format. Regenerating settings menu layout...");
                }
                backupInvalidFile(file);
                regenerateSettingsMenu(file, configuration);
            }
            if ("menus.yml".equals(name) && updatedFromEarlierVersion) {
                restoreAccidentallyResetAreasIfPresent(file, configuration);
            }
            if ("crates.yml".equals(name) && migrateAmethystCrateRewardNames(configuration)) {
                try {
                    configuration.save(file);
                } catch (IOException saveException) {
                    plugin.getLogger().log(Level.WARNING, "Could not save the renamed Amethyst Crate rewards", saveException);
                }
            }
            if ("sounds.yml".equals(name) && migrateCountdownSounds(configuration)) {
                try {
                    configuration.save(file);
                } catch (IOException saveException) {
                    plugin.getLogger().log(Level.WARNING, "Could not save the updated countdown sounds", saveException);
                }
            }
            String text = readText(file);
            readFiles.put(name, new ReadFile(text, text, false));
            return configuration;
        } catch (IOException | InvalidConfigurationException e) {
            boolean firstInvalidLoad = invalidConfigurations.add(name);
            plugin.getLogger().log(Level.SEVERE,
                    "Failed to load " + file.getPath() + "; the original file will not be replaced.",
                    e);
            if (firstInvalidLoad) {
                backupInvalidFile(file);
            }
            if (previousConfiguration != null) {
                plugin.getLogger().warning("Keeping the previously loaded in-memory configuration for " + name + ".");
                return previousConfiguration;
            }
            try {
                plugin.getLogger().warning("Using bundled defaults for " + name
                        + " in memory only until the YAML file is fixed and reloaded.");
                return loadBundledYaml(name);
            } catch (IOException | InvalidConfigurationException | IllegalArgumentException fallbackException) {
                plugin.getLogger().log(Level.SEVERE,
                        "Failed to load bundled in-memory fallback for " + name,
                        fallbackException);
                return configuration;
            }
        }
    }

    private boolean hasLegacyButtons(YamlConfiguration config) {
        ConfigurationSection buttons = config.getConfigurationSection("PREFERENCES-MENU.BUTTONS");
        if (buttons == null) {
            return false;
        }
        // Merging bundled defaults never rewrites a slot that is already in the file, so every
        // layout the plugin has shipped has to be recognised here and regenerated. Each fingerprint
        // is a set of slots that only that layout ever used together.

        // The scattered layout: join/leave, pay alerts and money nametags parked at 31 to 33.
        if (buttons.getInt("JOIN_QUIT_NOTICES.SLOT", -1) == 31
                && buttons.getInt("PAYMENT_NOTICES.SLOT", -1) == 32
                && buttons.getInt("MONEY_NAMETAGS.SLOT", -1) == 33) {
            return true;
        }

        // The first grouped layout, which put the confirmation prompts on their own row at 36.
        if (buttons.getInt("TPA_PROMPTS.SLOT", -1) == 36
                && buttons.getInt("NOTIFICATION_SOUNDS.SLOT", -1) == 16) {
            return true;
        }

        // The layout before the combat timer took slot 22 off Lunar teammates.
        return buttons.getInt("LUNAR_TEAMMATES.SLOT", -1) == 22;
    }

    private void backupInvalidFile(File file) {
        if (!file.exists() || plugin == null) {
            return;
        }
        File backupDirectory = new File(
                new File(plugin.getDataFolder(), "config-backups"),
                LocalDateTime.now().format(BACKUP_TIMESTAMP_FORMAT)
        );
        backupExistingFile(file, backupDirectory);
    }

    private boolean regenerateSettingsMenu(File file, YamlConfiguration configuration) {
        try {
            TextFileContent currentText = readTextFile(file);
            Map<String, YamlLines.Node> index = YamlLines.index(currentText.lines());
            YamlLines.Node settingsNode = index.get("PREFERENCES-MENU");
            List<String> bundledLines = readBundledResourceLines("menus.yml");
            Map<String, YamlLines.Node> bundledIndex = YamlLines.index(bundledLines);
            YamlLines.Node bundledSettingsNode = bundledIndex.get("PREFERENCES-MENU");

            if (settingsNode != null && bundledSettingsNode != null) {
                int start = YamlLines.commentStart(currentText.lines(), settingsNode.lineIndex());
                int end = YamlLines.end(currentText.lines(), settingsNode);
                List<String> newBlock = YamlLines.block(bundledLines, bundledSettingsNode, true);
                for (int i = end - 1; i >= start; i--) {
                    currentText.lines().remove(i);
                }
                YamlLines.insert(currentText.lines(), start, newBlock);

                Map<String, YamlLines.Node> updatedIndex = YamlLines.index(currentText.lines());
                YamlLines.Node legacyNode = updatedIndex.get("SETTINGS-MENU-LEGACY");
                if (legacyNode != null) {
                    int legStart = YamlLines.commentStart(currentText.lines(), legacyNode.lineIndex());
                    int legEnd = YamlLines.end(currentText.lines(), legacyNode);
                    for (int i = legEnd - 1; i >= legStart; i--) {
                        currentText.lines().remove(i);
                    }
                }

                validateYamlLines(currentText.lines());
                writeTextFileAtomically(file, currentText);
                try (Reader reader = new InputStreamReader(new java.io.FileInputStream(file), StandardCharsets.UTF_8)) {
                    configuration.load(reader);
                }
                return true;
            }
        } catch (Exception e) {
            if (plugin != null) {
                plugin.getLogger().log(Level.WARNING, "Failed to regenerate PREFERENCES-MENU with line preservation, falling back to section copy: " + e.getMessage());
            }
        }

        try {
            YamlConfiguration bundled = loadBundledYaml("menus.yml");
            configuration.set("PREFERENCES-MENU", bundled.get("PREFERENCES-MENU"));
            configuration.set("SETTINGS-MENU-LEGACY", null);
            configuration.save(file);
            return true;
        } catch (Exception e) {
            if (plugin != null) {
                plugin.getLogger().log(Level.WARNING, "Failed to save updated menus.yml: " + e.getMessage());
            }
            return false;
        }
    }

    private void restoreAccidentallyResetAreasIfPresent(File file, YamlConfiguration configuration) {
        if (plugin == null || (!hasOnlyPlaceholderAreas(configuration, "SPAWN-PICKER-MENU") && !hasOnlyPlaceholderAreas(configuration, "AFK-PICKER-MENU"))) {
            return;
        }

        File backupDir = new File(plugin.getDataFolder(), "config-backups");
        if (!backupDir.isDirectory()) {
            return;
        }

        File[] subdirs = backupDir.listFiles(File::isDirectory);
        if (subdirs == null || subdirs.length == 0) {
            return;
        }

        Arrays.sort(subdirs, Comparator.comparing(File::getName).reversed());

        for (File dir : subdirs) {
            File backupMenus = new File(dir, "menus.yml");
            if (!backupMenus.isFile()) {
                continue;
            }

            try {
                YamlConfiguration backupConfig = SettingRenames.bundled().read("menus.yml", backupMenus.toPath());
                boolean restoredAny = false;

                if (hasOnlyPlaceholderAreas(configuration, "SPAWN-PICKER-MENU") && hasCustomAreas(backupConfig, "SPAWN-PICKER-MENU")) {
                    configuration.set("SPAWN-PICKER-MENU.AREAS", backupConfig.get("SPAWN-PICKER-MENU.AREAS"));
                    restoredAny = true;
                    if (plugin != null) {
                        plugin.getLogger().info("Restored configured SPAWN-PICKER-MENU areas from backup: " + backupMenus.getPath());
                    }
                }

                if (hasOnlyPlaceholderAreas(configuration, "AFK-PICKER-MENU") && hasCustomAreas(backupConfig, "AFK-PICKER-MENU")) {
                    configuration.set("AFK-PICKER-MENU.AREAS", backupConfig.get("AFK-PICKER-MENU.AREAS"));
                    restoredAny = true;
                    if (plugin != null) {
                        plugin.getLogger().info("Restored configured AFK-PICKER-MENU areas from backup: " + backupMenus.getPath());
                    }
                }

                if (restoredAny) {
                    configuration.save(file);
                    break;
                }
            } catch (Exception ignored) {
            }
        }
    }

    static boolean hasOnlyPlaceholderAreas(YamlConfiguration config, String menuPath) {
        ConfigurationSection areas = config.getConfigurationSection(menuPath + ".AREAS");
        if (areas == null || areas.getKeys(false).isEmpty()) {
            return true;
        }
        for (String key : areas.getKeys(false)) {
            ConfigurationSection area = areas.getConfigurationSection(key);
            if (area == null) {
                continue;
            }
            String loc = area.getString("LOCATION");
            if (loc == null) {
                loc = area.getString("location");
            }
            if (loc != null && !loc.trim().matches("\\d+") && !loc.trim().isBlank()) {
                return false;
            }
        }
        return true;
    }

    static boolean hasCustomAreas(YamlConfiguration config, String menuPath) {
        return !hasOnlyPlaceholderAreas(config, menuPath);
    }

    // ── Getters ────────────────────────────────────────────────────────────────

    public FileConfiguration getConfig()        { return config; }
    public FileConfiguration getMessages()      { return localized("MESSAGES", messages); }
    public FileConfiguration getDeathMessages() { return localized("DEATH_MESSAGES", deathMessages); }
    public FileConfiguration getMenus()         { return localized("MENUS", menus); }
    public FileConfiguration getDialog()        { return localized("DIALOG", dialog); }
    public FileConfiguration getScoreboard()    { return scoreboard; }
    public FileConfiguration getShop()          { return localized("CONFIG.SHOP", shop); }
    public FileConfiguration getSounds()        { return sounds; }
    public FileConfiguration getRtp()           { return localized("CONFIG.RTP", rtp); }
    public FileConfiguration getWorth()         { return localized("CONFIG.WORTH", worth); }
    public FileConfiguration getAmethystTools() { return localized("CONFIG.AMETHYST_TOOLS", amethystTools); }
    public FileConfiguration getEnderChest()    { return localized("CONFIG.ENDER_CHEST", enderChest); }
    public FileConfiguration getInvsee()        { return localized("CONFIG.INVSEE", invsee); }
    public FileConfiguration getFreeze()        { return localized("CONFIG.FREEZE", freeze); }
    public FileConfiguration getAuctionHouse()  { return localized("CONFIG.AUCTION_HOUSE", auctionHouse); }
    public FileConfiguration getOrders()        { return localized("CONFIG.ORDERS", orders); }
    public FileConfiguration getOrdersConfig()  { return getOrders(); }
    public FileConfiguration getDuels()         { return localized("CONFIG.DUELS", duels); }
    public FileConfiguration getFfa()           { return localized("CONFIG.FFA", ffa); }
    public FileConfiguration getPvp()           { return localized("CONFIG.PVP", pvp); }
    public FileConfiguration getCrates()        { return localized("CONFIG.CRATES", crates); }
    public FileConfiguration getOriginalCrates() { return crates; }
    public FileConfiguration getOriginalDuels() { return duels; }
    public FileConfiguration getOriginalFfa() { return ffa; }
    public FileConfiguration getOriginalPvp() { return pvp; }
    public FileConfiguration getOriginalMenus() { return menus; }
    public FileConfiguration getOriginalShop() { return shop; }
    public FileConfiguration getOriginalRtp() { return rtp; }
    public FileConfiguration getOriginalNetwork() { return network; }
    public FileConfiguration getSpawners()      { return localized("CONFIG.SPAWNERS", spawners); }
    public FileConfiguration getSpawnStash()    { return localized("CONFIG.SPAWN_STASH", spawnStash); }
    public FileConfiguration getNetwork()       { return localized("CONFIG.NETWORK", network); }
    public FileConfiguration getStaffMode()     { return localized("CONFIG.STAFF_MODE", staffMode); }
    public FileConfiguration getHide()          { return localized("CONFIG.HIDE", hide); }
    public FileConfiguration getDatabase()      { return database; }
    public FileConfiguration getServerWipe()    { return localized("CONFIG.SERVER_WIPE", serverWipe); }
    public FileConfiguration getDiscord()       { return discord; }
    public FileConfiguration getAnvilModeration() { return anvilModeration; }
    public FileConfiguration getEnchantments()  { return localized("CONFIG.ENCHANTMENTS", enchantments); }
    public FileConfiguration getFilter()        { return filter; }

    public FileConfiguration getLegacyMessages() { return messages; }
    public FileConfiguration getLegacyDeathMessages() { return deathMessages; }
    public FileConfiguration getLegacyMenus() { return menus; }
    public FileConfiguration getLegacyShop() { return shop; }
    public FileConfiguration getLegacyAuctionHouse() { return auctionHouse; }

    public void reloadShop() { shop = load("shop.yml", shop); }
    public void reloadMenus() { menus = load("menus.yml", menus); }
    public void reloadSounds() { sounds = load("sounds.yml", sounds); }
    public void reloadWorth() { worth = load("worth.yml", worth); }
    public void reloadAmethystTools() { amethystTools = load("amethyst-tools.yml", amethystTools); }
    public void reloadEnderChest() { enderChest = load("ender-chest.yml", enderChest); }
    public void reloadInvsee() { invsee = load("invsee.yml", invsee); }
    public void reloadFreeze() { freeze = load("freeze.yml", freeze); }
    public void reloadAuctionHouse() { auctionHouse = load("auction-house.yml", auctionHouse); }
    public void reloadOrders() { orders = load("orders.yml", orders); }
    public void reloadDuels() { duels = load("duels.yml", duels); }
    public void reloadFfa() { ffa = load("ffa.yml", ffa); }
    public void reloadPvp() { pvp = load("pvp.yml", pvp); }
    public void reloadCrates() { crates = load("crates.yml", crates); }
    public void reloadSpawners() { spawners = load("spawners.yml", spawners); }
    public void reloadSpawnStash() { spawnStash = load("spawn-stash.yml", spawnStash); }
    public void reloadNetwork() { network = load("network.yml", network); }
    public void reloadStaffMode() { staffMode = load("staff-mode.yml", staffMode); }
    public void reloadHide() { hide = load("hide.yml", hide); }
    public void reloadDatabase() { database = load("database.yml", database); }
    public void reloadDiscord() { discord = load("discord.yml", discord); }
    public void reloadAnvilModeration() { anvilModeration = load("anvil-moderation.yml", anvilModeration); }
    public void reloadEnchantments() { enchantments = load("enchantments.yml", enchantments); }
    public void reloadFilter() { filter = load("filter.yml", filter); }
    public boolean saveConfig() { return save("config.yml", config); }
    public boolean saveDuels() { return save("duels.yml", duels); }
    public boolean saveFfa() { return save("ffa.yml", ffa); }
    public boolean savePvp() { return save("pvp.yml", pvp); }
    public boolean saveCrates() { return save("crates.yml", crates); }
    public boolean saveShop() { return save("shop.yml", shop); }
    public boolean saveRtp() { return save("rtp.yml", rtp); }
    public boolean saveMenus() { return save("menus.yml", menus); }
    public boolean saveAuctionHouse() { return save("auction-house.yml", auctionHouse); }
    public boolean saveDatabase() { return save("database.yml", database); }
    public boolean saveNetwork() { return save("network.yml", network); }
    public boolean saveDiscord() { return save("discord.yml", discord); }
    public boolean saveAnvilModeration() { return save("anvil-moderation.yml", anvilModeration); }

    // ── Convenience helpers ────────────────────────────────────────────────────

    public String getMessage(String path) {
        String legacy = messages == null ? null : messages.getString(path);
        LanguageManager languageManager = plugin == null ? null : plugin.getLanguageManager();
        if (languageManager != null) {
            return languageManager.message(path, legacy);
        }
        return legacy == null ? "&cMissing message: " + path : legacy;
    }

    public String getMessage(String path, String... placeholders) {
        String msg = getMessage(path);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            msg = msg.replace(placeholders[i], placeholders[i + 1]);
        }
        return msg;
    }

    public String getMessageOrDefault(String path, String fallback) {
        String legacy = messages == null ? null : messages.getString(path);
        LanguageManager languageManager = plugin == null ? null : plugin.getLanguageManager();
        if (languageManager != null) {
            return languageManager.text("MESSAGES." + path, legacy, fallback);
        }
        return legacy == null ? fallback : legacy;
    }

    public String getMessageOrDefault(String path, String fallback, String... placeholders) {
        String msg = getMessageOrDefault(path, fallback);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            String key = placeholders[i];
            String val = placeholders[i + 1];
            msg = msg.replace(key, val);
            if (key.equals("{quantity}")) {
                msg = msg.replace("{Quantity}", val);
            }
        }
        return msg;
    }

    public String getSound(String path) {
        if (path == null) {
            return "";
        }
        // A blank value is an explicit mute. Only a missing key falls through to the built-in cue.
        if (sounds != null) {
            String sound = sounds.getString(path);
            if (sound != null) {
                return sound.isBlank() ? "" : sound;
            }
        }
        if ("BUY.SUCCESS".equalsIgnoreCase(path) || "SHOP.PURCHASED".equalsIgnoreCase(path)) {
            return sounds != null
                    ? sounds.getString("SHOP.PURCHASED", "minecraft:entity.experience_orb.pickup|1.0|1.0")
                    : "minecraft:entity.experience_orb.pickup|1.0|1.0";
        }
        if ("SELL.SUCCESS".equalsIgnoreCase(path) || "SHOP.SELL-SUCCESS".equalsIgnoreCase(path)) {
            return sounds != null
                    ? sounds.getString("SELL.SUCCESS", "minecraft:entity.experience_orb.pickup|1.0|1.0")
                    : "minecraft:entity.experience_orb.pickup|1.0|1.0";
        }
        if ("SELL.TIER-UP".equalsIgnoreCase(path)) {
            return sounds != null
                    ? sounds.getString("SELL.TIER-UP", "minecraft:entity.player.levelup|1.0|2.0")
                    : "minecraft:entity.player.levelup|1.0|2.0";
        }
        if ("PAY.SUCCESS".equalsIgnoreCase(path)) {
            return sounds != null
                    ? sounds.getString("PAY.SUCCESS", "minecraft:entity.player.levelup|1.0|1.2")
                    : "minecraft:entity.player.levelup|1.0|1.2";
        }
        if ("GENERAL.ERROR".equalsIgnoreCase(path)) {
            return sounds != null
                    ? sounds.getString("COMMANDS.ERROR", "minecraft:entity.villager.no|1.0|1.0")
                    : "minecraft:entity.villager.no|1.0|1.0";
        }
        if ("MENUS.PAGE-FLIP".equalsIgnoreCase(path) || "PAGE-FLIP".equalsIgnoreCase(path)
                || "AUCTION_HOUSE.PAGE-FLIP".equalsIgnoreCase(path)) {
            return sounds != null
                    ? sounds.getString(path, sounds.getString("MENUS.PAGE-FLIP", "minecraft:item.book.page_turn|1.0|1.0"))
                    : "minecraft:item.book.page_turn|1.0|1.0";
        }
        if ("AUCTION_HOUSE.LIST-ITEM".equalsIgnoreCase(path)) {
            return sounds != null
                    ? sounds.getString("AUCTION_HOUSE.LIST-ITEM", "minecraft:entity.villager.work_cartographer|1.0|1.0")
                    : "minecraft:entity.villager.work_cartographer|1.0|1.0";
        }
        if ("AUCTION_HOUSE.BOUGHT-YOUR-ITEM".equalsIgnoreCase(path) || "AUCTION_HOUSE.ITEM-SOLD".equalsIgnoreCase(path)) {
            return sounds != null
                    ? sounds.getString("AUCTION_HOUSE.BOUGHT-YOUR-ITEM", sounds.getString("AUCTION_HOUSE.ITEM-SOLD", "minecraft:entity.player.levelup|1.0|1.2"))
                    : "minecraft:entity.player.levelup|1.0|1.2";
        }
        if (path.toUpperCase(Locale.ROOT).startsWith("ORDERS.")) {
            return ordersSoundFallback(path);
        }
        if (path.toUpperCase(Locale.ROOT).startsWith("QUICK_BUY.")) {
            return quickBuySoundFallback(path);
        }
        if (path.toUpperCase(Locale.ROOT).startsWith("AUCTION_HOUSE.")) {
            return auctionHouseSoundFallback(path);
        }
        if ("PRIVATE_MESSAGE.RECEIVED".equalsIgnoreCase(path)) {
            if (sounds != null && sounds.isString(path)) {
                String configured = sounds.getString(path);
                return configured == null ? "" : configured;
            }
            return "minecraft:block.note_block.bell|1.0|1.2";
        }
        String upper = path.toUpperCase(Locale.ROOT);
        if (upper.startsWith("DUELS.START-COUNTDOWN.PER-SECOND.")) {
            return "minecraft:block.note_block.pling|0.9|1.0";
        }
        return switch (upper) {
            case "TELEPORT.COUNTDOWN" -> "minecraft:block.note_block.pling|0.9|1.0";
            case "TELEPORT.SUCCESS" -> "minecraft:entity.experience_orb.pickup|1.0|1.0";
            case "GROUP-RTP.COUNTDOWN" -> "minecraft:block.note_block.pling|0.9|1.1";
            case "RTP.SEARCH-START" -> "minecraft:block.note_block.pling|0.9|1.1";
            case "RTP.SEARCH-FOUND" -> "minecraft:entity.experience_orb.pickup|1.0|1.35";
            case "RTP.SEARCH-FAIL" -> "minecraft:entity.villager.no|1.0|1.0";
            case "DUELS.START-COUNTDOWN.START-SOUND" -> "minecraft:entity.experience_orb.pickup|1.0|1.5";
            case "PVP.MATCH-COUNTDOWN" -> "minecraft:block.note_block.pling|0.9|1.0";
            case "PVP.MATCH-START" -> "minecraft:entity.experience_orb.pickup|1.0|1.5";
            case "PVP.RESPAWN-COUNTDOWN" -> "minecraft:block.note_block.pling|0.85|1.0";
            case "PVP.RESPAWN-READY" -> "minecraft:entity.experience_orb.pickup|1.0|1.2";
            default -> "";
        };
    }

    private String ordersSoundFallback(String path) {
        return switch (path.toUpperCase(Locale.ROOT)) {
            case "ORDERS.CLICK" -> sounds != null
                    ? sounds.getString("MENUS.CLICK", "minecraft:ui.button.click|1.0|1.0")
                    : "minecraft:ui.button.click|1.0|1.0";
            case "ORDERS.PAGE-FLIP" -> sounds != null
                    ? sounds.getString("MENUS.PAGE-FLIP", "minecraft:item.book.page_turn|1.0|1.0")
                    : "minecraft:item.book.page_turn|1.0|1.0";
            case "ORDERS.OPEN" -> "minecraft:block.chest.open|0.8|1.15";
            case "ORDERS.SEARCH" -> "minecraft:entity.villager.work_cartographer|1.0|1.2";
            case "ORDERS.SUCCESS" -> "minecraft:entity.experience_orb.pickup|1.0|1.2";
            case "ORDERS.FAIL" -> "minecraft:entity.villager.no|1.0|1.0";
            case "ORDERS.CREATE" -> "minecraft:entity.player.levelup|0.85|1.35";
            case "ORDERS.CANCEL" -> "minecraft:entity.item.break|1.0|0.85";
            case "ORDERS.REFUND" -> "minecraft:entity.experience_orb.pickup|1.0|1.45";
            case "ORDERS.DELIVER" -> "minecraft:entity.villager.yes|1.0|1.2";
            case "ORDERS.DELIVERED" -> "minecraft:entity.player.levelup|0.9|1.25";
            case "ORDERS.COLLECT" -> "minecraft:entity.item.pickup|1.0|1.15";
            case "ORDERS.DROP" -> "minecraft:entity.item.pickup|1.0|0.8";
            case "ORDERS.EXPIRE" -> "minecraft:entity.item.break|0.9|0.7";
            default -> "minecraft:entity.experience_orb.pickup|1.0|1.2";
        };
    }

    private String quickBuySoundFallback(String path) {
        return switch (path.toUpperCase(Locale.ROOT)) {
            case "QUICK_BUY.OPEN" -> "minecraft:block.chest.open|0.8|1.15";
            case "QUICK_BUY.CLICK" -> sounds != null
                    ? sounds.getString("MENUS.CLICK", "minecraft:ui.button.click|1.0|1.0")
                    : "minecraft:ui.button.click|1.0|1.0";
            case "QUICK_BUY.PAGE-FLIP" -> sounds != null
                    ? sounds.getString("MENUS.PAGE-FLIP", "minecraft:item.book.page_turn|1.0|1.0")
                    : "minecraft:item.book.page_turn|1.0|1.0";
            case "QUICK_BUY.SEARCH" -> "minecraft:entity.villager.work_cartographer|1.0|1.2";
            case "QUICK_BUY.FILTER" -> "minecraft:block.note_block.hat|1.0|1.2";
            case "QUICK_BUY.REFRESH" -> "minecraft:item.book.page_turn|1.0|1.15";
            case "QUICK_BUY.PURCHASED" -> sounds != null
                    ? sounds.getString("SHOP.PURCHASED", "minecraft:entity.experience_orb.pickup|1.0|1.2")
                    : "minecraft:entity.experience_orb.pickup|1.0|1.2";
            case "QUICK_BUY.FAIL" -> "minecraft:entity.villager.no|1.0|1.0";
            case "QUICK_BUY.EDIT" -> "minecraft:block.note_block.pling|0.9|1.1";
            case "QUICK_BUY.SAVE" -> "minecraft:entity.experience_orb.pickup|1.0|1.35";
            case "QUICK_BUY.PIN" -> "minecraft:entity.item.pickup|1.0|1.15";
            case "QUICK_BUY.REMOVE" -> "minecraft:entity.item.break|1.0|0.85";
            case "QUICK_BUY.CANCEL" -> "minecraft:ui.button.click|1.0|0.8";
            case "QUICK_BUY.LIST-ITEM" -> sounds != null
                    ? sounds.getString("AUCTION_HOUSE.LIST-ITEM", "minecraft:entity.villager.work_cartographer|1.0|1.0")
                    : "minecraft:entity.villager.work_cartographer|1.0|1.0";
            default -> "minecraft:ui.button.click|1.0|1.0";
        };
    }

    private String auctionHouseSoundFallback(String path) {
        return switch (path.toUpperCase(Locale.ROOT)) {
            case "AUCTION_HOUSE.OPEN" -> "minecraft:block.chest.open|0.8|1.15";
            case "AUCTION_HOUSE.CLICK" -> sounds != null
                    ? sounds.getString("MENUS.CLICK", "minecraft:ui.button.click|1.0|1.0")
                    : "minecraft:ui.button.click|1.0|1.0";
            case "AUCTION_HOUSE.PAGE-FLIP" -> sounds != null
                    ? sounds.getString("MENUS.PAGE-FLIP", "minecraft:item.book.page_turn|1.0|1.0")
                    : "minecraft:item.book.page_turn|1.0|1.0";
            case "AUCTION_HOUSE.SEARCH" -> "minecraft:entity.villager.work_cartographer|1.0|1.2";
            case "AUCTION_HOUSE.FILTER" -> "minecraft:block.note_block.hat|1.0|1.2";
            case "AUCTION_HOUSE.REFRESH" -> "minecraft:item.book.page_turn|1.0|1.15";
            case "AUCTION_HOUSE.SUCCESS" -> "minecraft:entity.experience_orb.pickup|1.0|1.2";
            case "AUCTION_HOUSE.FAIL" -> "minecraft:entity.villager.no|1.0|1.0";
            case "AUCTION_HOUSE.LIST-ITEM" -> "minecraft:entity.villager.work_cartographer|1.0|1.0";
            case "AUCTION_HOUSE.CANCEL" -> "minecraft:entity.item.break|1.0|0.85";
            case "AUCTION_HOUSE.CLAIM" -> "minecraft:entity.item.pickup|1.0|1.15";
            case "AUCTION_HOUSE.CONFIRM" -> "minecraft:ui.button.click|1.0|1.2";
            case "AUCTION_HOUSE.TOGGLE" -> "minecraft:block.note_block.pling|0.9|1.1";
            case "AUCTION_HOUSE.BOUGHT-YOUR-ITEM", "AUCTION_HOUSE.ITEM-SOLD" ->
                    "minecraft:entity.player.levelup|1.0|1.2";
            default -> "minecraft:ui.button.click|1.0|1.0";
        };
    }

    public boolean isCommandEnabled(String key) {
        return FeatureManager.isCommandEnabled(config, key);
    }

    private FileConfiguration localized(String rootPath, FileConfiguration legacy) {
        if (plugin == null || plugin.getLanguageManager() == null) {
            return legacy;
        }
        return plugin.getLanguageManager().localize(rootPath, legacy, removedEntries(fileName(rootPath)));
    }

    /**
     * What the owner wrote at a place of a config file, or null while it still has a value the
     * plugin shipped. For settings that exist in two files, so a change counts wherever it was
     * made (#430).
     */
    public Object ownValue(String resourceName, String path) {
        FileConfiguration configuration = unlocalized(resourceName);
        Object value = configuration == null || configuration.isConfigurationSection(path)
                ? null
                : configuration.get(path);
        if (value == null || value.equals(shipped(resourceName).get(path))
                || FormerDefaultTexts.bundled().contains(languageRoot(resourceName) + "." + path, value)) {
            return null;
        }
        return value;
    }

    /** @return the owner's text, or null if there is none, see {@link #ownValue(String, String)} */
    public String ownText(String resourceName, String path) {
        Object value = ownValue(resourceName, path);
        return value == null ? null : String.valueOf(value);
    }

    private FileConfiguration unlocalized(String resourceName) {
        return switch (resourceName) {
            case "menus.yml" -> menus;
            case "shop.yml" -> shop;
            case "orders.yml" -> orders;
            case "auction-house.yml" -> auctionHouse;
            case "spawners.yml" -> spawners;
            default -> throw new IllegalArgumentException("Not set up for " + resourceName);
        };
    }

    private YamlConfiguration shipped(String resourceName) {
        return shippedConfigurations.computeIfAbsent(resourceName, name -> {
            try (Reader reader = new InputStreamReader(
                    Objects.requireNonNull(ConfigManager.class.getResourceAsStream("/" + name), name),
                    StandardCharsets.UTF_8)) {
                YamlConfiguration configuration = new YamlConfiguration();
                configuration.load(reader);
                return configuration;
            } catch (IOException | InvalidConfigurationException e) {
                throw new IllegalStateException("The plugin jar has no usable " + name, e);
            }
        });
    }

    private static String languageRoot(String resourceName) {
        String name = resourceName.substring(0, resourceName.length() - ".yml".length())
                .toUpperCase(Locale.ROOT).replace('-', '_');
        return "MENUS".equals(name) ? name : "CONFIG." + name;
    }

    /** {@code CONFIG.AUCTION_HOUSE} in the language files belongs to {@code auction-house.yml}. */
    private static String fileName(String languageRoot) {
        String name = languageRoot.startsWith("CONFIG.") ? languageRoot.substring("CONFIG.".length()) : languageRoot;
        return name.toLowerCase(Locale.ROOT).replace('_', '-') + ".yml";
    }

    /** Entries of a list in this file that the owner deleted, for example {@code X-MENU.BUTTONS.KILLS}. */
    private Set<String> removedEntries(String resourceName) {
        return removedEntries.getOrDefault(resourceName, Set.of());
    }

    private boolean save(String name, FileConfiguration configuration) {
        if (configuration == null) {
            return false;
        }
        if (invalidConfigurations.contains(name)) {
            plugin.getLogger().warning("Refusing to save " + name
                    + " because its on-disk YAML is invalid. Fix the file and reload it first.");
            return false;
        }

        File file = new File(plugin.getDataFolder(), name);
        try {
            String settings = configuration.saveToString();
            String text = settings;
            ReadFile read = readFiles.get(name);
            String onDisk = file.isFile() ? readText(file) : null;
            boolean edited = read != null && onDisk != null && (read.edited() || !onDisk.equals(read.onDisk()));
            if (edited) {
                text = UnloadedEdits.merge(read.settings(), settings, onDisk);
            }
            Files.createDirectories(file.getParentFile().toPath());
            Files.writeString(file.toPath(), text, StandardCharsets.UTF_8);
            readFiles.put(name, new ReadFile(settings, text, edited));
            if (plugin.getLanguageManager() != null) {
                plugin.getLanguageManager().clearLocalizedConfigurations();
            }
            return true;
        } catch (InvalidConfigurationException e) {
            plugin.getLogger().warning("Refusing to save " + name
                    + " because somebody edited it and it is no valid YAML now. Fix the file and reload it first.");
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save " + file.getPath(), e);
        }
        return false;
    }

    private static String readText(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    /**
     * A file as the plugin knows it.
     *
     * @param settings what is in memory, as text
     * @param onDisk   what the plugin read or wrote last
     * @param edited   whether the file has edits of its owner that are not in memory
     */
    private record ReadFile(String settings, String onDisk, boolean edited) {
    }

    public boolean syncResource(String name, File targetFile) {
        File backupDirectory = new File(
                new File(plugin.getDataFolder(), "config-backups"),
                LocalDateTime.now().format(BACKUP_TIMESTAMP_FORMAT)
        );

        YamlConfiguration bundledDefault;
        try {
            bundledDefault = loadBundledYaml(name);
        } catch (IOException | InvalidConfigurationException | IllegalArgumentException e) {
            plugin.getLogger().log(Level.WARNING, "Skipping configuration sync for missing or invalid bundled resource: " + name, e);
            return false;
        }

        if (!targetFile.exists()) {
            return copyBundledResource(name, targetFile, false);
        }

        YamlConfiguration current;
        try {
            current = loadYamlFile(targetFile);
        } catch (IOException | InvalidConfigurationException e) {
            invalidConfigurations.add(name);
            plugin.getLogger().log(Level.SEVERE,
                    "Skipping configuration sync for invalid YAML without replacing the original file: "
                            + targetFile.getPath(),
                    e);
            backupExistingFile(targetFile, backupDirectory);
            return false;
        }

        TextFileContent currentText;
        try {
            currentText = readTextFile(targetFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to read configuration for line-preserving sync: "
                    + targetFile.getPath(), e);
            return false;
        }

        int mergedPaths = mergeBundledDefaults(name, currentText.lines(), current, bundledDefault);
        if (mergedPaths == 0) {
            return true;
        }

        try {
            validateYamlLines(currentText.lines());
            if (!backupExistingFile(targetFile, backupDirectory)) {
                plugin.getLogger().warning("Skipped configuration sync because backup creation failed: "
                        + targetFile.getPath());
                return false;
            }
            writeTextFileAtomically(targetFile, currentText);
            plugin.getLogger().info("Added " + mergedPaths + " missing bundled default path(s) to " + name + ".");
            return true;
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save synced configuration " + targetFile.getPath(), e);
            return false;
        }
    }

    /** @param english the texts that {@code defaults} is a translation of, null when it isn't one */
    public boolean syncGeneratedDefaults(
            String name,
            File targetFile,
            YamlConfiguration defaults,
            YamlConfiguration english,
            String backupFolderName
    ) {
        if (defaults == null) {
            return false;
        }

        File backupDirectory = new File(
                new File(plugin.getDataFolder(), backupFolderName),
                LocalDateTime.now().format(BACKUP_TIMESTAMP_FORMAT)
        );
        TextFileContent defaultText = textContent(defaults.saveToString(), "\n");

        if (!targetFile.exists()) {
            try {
                writeTextFileAtomically(targetFile, defaultText);
                return true;
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING,
                        "Failed to create generated configuration " + targetFile.getPath(), e);
                return false;
            }
        }

        updateSettingNames(name, targetFile);

        YamlConfiguration current;
        try {
            current = loadYamlFile(targetFile);
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().log(Level.SEVERE,
                    "Skipping generated configuration sync for invalid YAML without replacing the original file: "
                            + targetFile.getPath(),
                    e);
            backupExistingFile(targetFile, backupDirectory);
            return false;
        }

        TextFileContent currentText;
        try {
            currentText = readTextFile(targetFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING,
                    "Failed to read generated configuration for line-preserving sync: "
                            + targetFile.getPath(),
                    e);
            return false;
        }

        int syncedTexts = name.startsWith("languages/")
                ? BuiltInTextSection.sync(currentText.lines(), defaultText.lines())
                : 0;
        if (syncedTexts > 0) {
            try {
                current = loadYamlLines(currentText.lines());
            } catch (InvalidConfigurationException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to update the BUILTIN texts in " + name, e);
                return false;
            }
        }
        int translatedTexts = english == null ? 0 : OldTranslations.replace(
                currentText.lines(), current, defaultText.lines(), defaults, english, FormerDefaultTexts.bundled());
        int mergedPaths = mergeBundledDefaults(
                name,
                currentText.lines(),
                defaultText.lines(),
                current,
                defaults
        );
        int repairedLines = repairMiscasedPlaceholders(name, currentText.lines());
        if (mergedPaths == 0 && repairedLines == 0 && syncedTexts == 0 && translatedTexts == 0) {
            return true;
        }

        try {
            validateYamlLines(currentText.lines());
            if (!backupExistingFile(targetFile, backupDirectory)) {
                plugin.getLogger().warning("Skipped generated configuration sync because backup creation failed: "
                        + targetFile.getPath());
                return false;
            }
            writeTextFileAtomically(targetFile, currentText);
            if (mergedPaths > 0) {
                plugin.getLogger().info("Added " + mergedPaths + " missing generated default path(s) to " + name + ".");
            }
            if (repairedLines > 0) {
                plugin.getLogger().info("Repaired " + repairedLines
                        + " mis-cased placeholder line(s) in " + name + ".");
            }
            if (syncedTexts > 0) {
                plugin.getLogger().info("Updated " + syncedTexts + " text(s) below BUILTIN in " + name + ".");
            }
            if (translatedTexts > 0) {
                plugin.getLogger().info("Put " + translatedTexts + " better translation(s) into " + name
                        + ". The file from before is in " + backupFolderName + ".");
            }
            return true;
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().log(Level.WARNING,
                    "Failed to save synced generated configuration " + targetFile.getPath(),
                    e);
            return false;
        }
    }

    private TextFileContent textContent(String content, String defaultLineSeparator) {
        String lineSeparator = detectLineSeparator(content);
        if (lineSeparator.equals(System.lineSeparator()) && !content.contains("\n") && !content.contains("\r")) {
            lineSeparator = defaultLineSeparator;
        }
        boolean trailingLineSeparator = content.endsWith("\r\n")
                || content.endsWith("\n")
                || content.endsWith("\r");
        List<String> lines = new ArrayList<>(Arrays.asList(content.split("\\r\\n|\\n|\\r", -1)));
        if (trailingLineSeparator && !lines.isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        return new TextFileContent(lines, lineSeparator, trailingLineSeparator);
    }

    private static final class SyncResult {
        private boolean created;
        private boolean updated;
        private boolean skipped;
    }

    private record TextFileContent(
            List<String> lines,
            String lineSeparator,
            boolean trailingLineSeparator
    ) {
        private String serialize() {
            String joined = String.join(lineSeparator, lines);
            return trailingLineSeparator ? joined + lineSeparator : joined;
        }
    }
}
