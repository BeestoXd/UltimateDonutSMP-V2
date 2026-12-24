package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.migration.FormerDefaultTexts;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
import java.util.stream.Stream;

public class LanguageManager {

    public static final String DEFAULT_LOCALE = "en_US";
    private static volatile LanguageManager current;

    private static final List<String> BUNDLED_LOCALES = List.of(
            "en_US", "es_ES", "id_ID", "pt_BR", "de_DE", "fr_FR", "ru_RU", "zh_CN"
    );
    private static final DateTimeFormatter BACKUP_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");
    private static final Map<String, String> LOCALE_ALIASES = createLocaleAliases();
    private static final Set<String> TEXT_KEY_MARKERS = Set.of(
            "TITLE", "NAME", "LORE", "MESSAGE", "TEXT", "LABEL", "DESCRIPTION",
            "STATUS", "STATE", "FORMAT", "LINES", "HEADER", "FOOTER", "HOVER",
            "ANNOUNCE", "PROMPT", "ENABLED", "DISABLED", "USED", "EMPTY",
            "SUBTITLE", "ACTIONBAR"
    );
    private static final Set<String> TECHNICAL_KEY_MARKERS = Set.of(
            "MATERIAL", "PERMISSION", "COMMAND", "SOUND", "URL", "WORLD",
            "SERVER-ID", "CHANNEL", "TOKEN", "HOST", "PATH", "SOURCE",
            "ENTITY_TYPE", "ICON_MATERIAL", "OPEN-TYPE", "TYPE", "MODE",
            "ACTION", "CURRENCY", "START_DATE", "TIME_ZONE", "REDIS", "FOLDER",
            "CUBOID"
    );
    private static final List<String> MENU_EXCLUDED_PATHS = List.of(
            "MEDIA-RANK-MENU", "RULE-PAGES-MENU", "GUIDE-MENU", "SERVERS-MENU",
            "SPAWN-PICKER-MENU.AREAS", "AFK-PICKER-MENU.AREAS"
    );

    private final UltimateDonutSmp2 plugin;
    // Replaced as a whole on a reload, never emptied: on Folia every region keeps reading meanwhile.
    private volatile Map<String, YamlConfiguration> languages = new LinkedHashMap<>();
    private volatile Map<String, YamlConfiguration> bundledLanguages = new HashMap<>();
    private volatile Map<FileConfiguration, Map<String, FileConfiguration>> localizedConfigurations =
            new ConcurrentHashMap<>();
    private final Set<String> warnedMissingKeys = ConcurrentHashMap.newKeySet();
    private final Set<String> warnedInvalidLocales = new HashSet<>();
    private volatile Map<String, String> builtInTranslations = new HashMap<>();

    private volatile String activeLocale = DEFAULT_LOCALE;
    private volatile String fallbackLocale = DEFAULT_LOCALE;

    public LanguageManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public void load() {
        LanguageManager loaded = new LanguageManager(plugin);
        loaded.readFiles();
        bundledLanguages = loaded.bundledLanguages;
        languages = loaded.languages;
        activeLocale = loaded.activeLocale;
        fallbackLocale = loaded.fallbackLocale;
        builtInTranslations = loaded.builtInTranslations;
        localizedConfigurations = new ConcurrentHashMap<>();
        warnedMissingKeys.clear();
        current = this;

        NumberUtils.setDurationFormatter(new NumberUtils.DurationFormatter() {
            @Override
            public String formatTimeLong(long totalSeconds) {
                return formatDuration(totalSeconds);
            }

            @Override
            public String formatCountdown(long totalSeconds) {
                return formatCountdownDuration(totalSeconds);
            }

            @Override
            public String formatTimeScoreboard(long totalSeconds) {
                return formatScoreboardDuration(totalSeconds);
            }
        });

        plugin.getLogger().info("Language loaded: " + activeLocale
                + (activeLocale.equals(fallbackLocale) ? "" : " (fallback: " + fallbackLocale + ")"));
    }

    private void readFiles() {
        for (String locale : BUNDLED_LOCALES) {
            bundledLanguages.put(locale.toLowerCase(Locale.ROOT), loadBundledLanguage(locale));
        }

        YamlConfiguration englishDefaults = loadBundledLanguage(DEFAULT_LOCALE);
        mergeCurrentPlayerText(englishDefaults);

        Set<String> loadedLocales = new HashSet<>();

        File folder = new File(plugin.getDataFolder(), "languages");
        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (!file.isFile()) {
                        continue;
                    }
                    String name = file.getName();
                    if (name.endsWith(".yml") || name.endsWith(".yaml")) {
                        String locale = name.substring(0, name.lastIndexOf('.'));
                        String resolvedLocale = resolveLocale(locale);
                        if (resolvedLocale != null) {
                            if (loadedLocales.add(resolvedLocale.toLowerCase(Locale.ROOT))) {
                                YamlConfiguration defaults;
                                if (BUNDLED_LOCALES.contains(resolvedLocale)) {
                                    defaults = loadBundledLanguage(resolvedLocale);
                                    mergeMissing(defaults, englishDefaults);
                                } else {
                                    defaults = englishDefaults;
                                }
                                languages.put(resolvedLocale, loadAndSyncLocale(resolvedLocale, file, defaults));
                            }
                        } else {
                            String key = locale;
                            if (loadedLocales.add(key.toLowerCase(Locale.ROOT))) {
                                languages.put(key, loadAndSyncLocale(key, file, englishDefaults));
                            }
                        }
                    }
                }
            }
        }

        for (String locale : BUNDLED_LOCALES) {
            if (loadedLocales.add(locale.toLowerCase(Locale.ROOT))) {
                YamlConfiguration defaults = loadBundledLanguage(locale);
                mergeMissing(defaults, englishDefaults);
                File target = new File(folder, locale + ".yml");
                languages.put(locale, loadAndSyncLocale(locale, target, defaults));
            }
        }

        FileConfiguration config = plugin.getConfigManager().getConfig();
        activeLocale = resolveAvailableLocale(
                config.getString("LANGUAGE.ACTIVE", DEFAULT_LOCALE),
                DEFAULT_LOCALE,
                "active"
        );
        fallbackLocale = resolveAvailableLocale(
                config.getString("LANGUAGE.FALLBACK", DEFAULT_LOCALE),
                DEFAULT_LOCALE,
                "fallback"
        );
        for (java.util.Map.Entry<String, YamlConfiguration> entry : languages.entrySet()) {
            String locale = entry.getKey();
            YamlConfiguration langConfig = entry.getValue();
            if (locale.equalsIgnoreCase(DEFAULT_LOCALE)) {
                mergePlayerLegacyCustomizations(langConfig, locale, false);
            }
        }
        rebuildBuiltInTranslations();
    }

    public void reload() {
        load();
    }

    public String getActiveLocale() {
        return activeLocale;
    }

    public String getFallbackLocale() {
        return fallbackLocale;
    }

    public List<String> getAvailableLocales() {
        return List.copyOf(languages.keySet());
    }

    public static String translateBuiltInText(String text) {
        return text;
    }

    public String text(String path) {
        return text(path, null, null);
    }

    public String text(String path, String legacyFallback) {
        return text(path, legacyFallback, null);
    }

    public String text(String path, String legacyFallback, String javaFallback, String... placeholders) {
        String value = selectTextValue(findString(path), legacyFallback, javaFallback);
        if (value == null) {
            value = "&cmissing language key: " + path;
            if (warnedMissingKeys.add(path)) {
                plugin.getLogger().warning("Missing language key: " + path);
            }
        }
        return replace(value, placeholders);
    }

    /**
     * @param ownText what the owner wrote for this text in a config file, null if nothing. It wins
     *                over the language files, like in every other config file.
     */
    public String ownOrText(String ownText, String path, String javaFallback, String... placeholders) {
        return ownText != null
                ? replace(ownText, placeholders)
                : text(path, null, javaFallback, placeholders);
    }

    public List<String> list(String path, List<String> legacyFallback, String... placeholders) {
        List<String> value = findStringList(path);
        if (value == null) {
            value = legacyFallback == null ? List.of() : legacyFallback;
        }
        List<String> resolved = new ArrayList<>(value.size());
        for (String line : value) {
            resolved.add(replace(line, placeholders));
        }
        return resolved;
    }

    public String component(String path, Player player, String legacyFallback, String... placeholders) {
        return ColorUtils.toComponent(text(path, legacyFallback, null, placeholders), player);
    }

    public List<String> components(String path, Player player, List<String> legacyFallback, String... placeholders) {
        return ColorUtils.toComponentList(list(path, legacyFallback, placeholders), player);
    }

    public String message(String path, String legacyFallback, String... placeholders) {
        return text("MESSAGES." + path, legacyFallback, null, placeholders);
    }

    public String menu(String path, String legacyFallback, String... placeholders) {
        return text("MENUS." + path, legacyFallback, null, placeholders);
    }

    public List<String> menuList(String path, List<String> legacyFallback, String... placeholders) {
        return list("MENUS." + path, legacyFallback, placeholders);
    }

    public String display(String category, String key, String fallback) {
        return text("DISPLAY." + category + "." + normalizeDisplayKey(key), fallback);
    }

    public void clearLocalizedConfigurations() {
        localizedConfigurations.clear();
    }

    public FileConfiguration localize(String rootPath, FileConfiguration legacyConfiguration) {
        return localize(rootPath, legacyConfiguration, Set.of());
    }

    /**
     * @param removedEntries sections the owner deleted from the file. Without this their texts from
     *                       the language file would bring half of a deleted button back.
     */
    FileConfiguration localize(
            String rootPath,
            FileConfiguration legacyConfiguration,
            Set<String> removedEntries
    ) {
        if (legacyConfiguration == null || !hasLanguageSection(rootPath)) {
            return legacyConfiguration;
        }
        Map<String, FileConfiguration> byRoot = localizedConfigurations.computeIfAbsent(
                legacyConfiguration,
                ignored -> new ConcurrentHashMap<>()
        );
        return byRoot.computeIfAbsent(
                rootPath,
                ignored -> withoutRemoved(
                        buildLocalizedConfiguration(rootPath, legacyConfiguration), removedEntries)
        );
    }

    private static FileConfiguration withoutRemoved(FileConfiguration localized, Set<String> removedEntries) {
        for (String entry : removedEntries) {
            localized.set(entry, null);
        }
        return localized;
    }

    public String formatDuration(long totalSeconds) {
        long seconds = Math.max(0L, totalSeconds);
        long days = seconds / 86400L;
        long hours = (seconds % 86400L) / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long remainingSeconds = seconds % 60L;
        String separator = text("TIME.SEPARATOR", null, " ");
        List<String> parts = new ArrayList<>(4);

        if (days > 0L) {
            parts.add(days + text("TIME.UNITS.DAY_SHORT", null, "d"));
        }
        if (hours > 0L) {
            parts.add(hours + text("TIME.UNITS.HOUR_SHORT", null, "h"));
        }
        if (minutes > 0L) {
            parts.add(minutes + text("TIME.UNITS.MINUTE_SHORT", null, "m"));
        }
        if (remainingSeconds > 0L || parts.isEmpty()) {
            parts.add(remainingSeconds + text("TIME.UNITS.SECOND_SHORT", null, "s"));
        }
        return String.join(separator, parts);
    }

    private String formatCountdownDuration(long totalSeconds) {
        long seconds = Math.max(0L, totalSeconds);
        long minutes = seconds / 60L;
        long remainingSeconds = seconds % 60L;
        if (minutes > 0L && remainingSeconds > 0L) {
            return minutes + text("TIME.UNITS.MINUTE_SHORT", null, "m")
                    + text("TIME.SEPARATOR", null, " ")
                    + remainingSeconds + text("TIME.UNITS.SECOND_SHORT", null, "s");
        }
        if (minutes > 0L) {
            return minutes + text("TIME.UNITS.MINUTE_SHORT", null, "m");
        }
        return remainingSeconds + text("TIME.UNITS.SECOND_SHORT", null, "s");
    }

    public String formatScoreboardDuration(long totalSeconds) {
        long seconds = Math.max(0L, totalSeconds);
        long days = seconds / 86400L;
        long hours = (seconds % 86400L) / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long remainingSeconds = seconds % 60L;
        String separator = text("TIME.SEPARATOR", null, " ");
        String dayUnit = text("TIME.UNITS.DAY_SHORT", null, "d");
        String hourUnit = text("TIME.UNITS.HOUR_SHORT", null, "h");
        String minuteUnit = text("TIME.UNITS.MINUTE_SHORT", null, "m");
        String secondUnit = text("TIME.UNITS.SECOND_SHORT", null, "s");

        List<String> parts = new ArrayList<>(2);
        if (days > 0L) {
            parts.add(days + dayUnit);
            if (hours > 0L) {
                parts.add(hours + hourUnit);
            } else if (minutes > 0L) {
                parts.add(minutes + minuteUnit);
            }
        } else if (hours > 0L) {
            parts.add(hours + hourUnit);
            if (minutes > 0L) {
                parts.add(minutes + minuteUnit);
            }
        } else if (minutes > 0L) {
            parts.add(minutes + minuteUnit);
            if (remainingSeconds > 0L) {
                parts.add(remainingSeconds + secondUnit);
            }
        } else {
            parts.add(remainingSeconds + secondUnit);
        }
        return String.join(separator, parts);
    }

    private FileConfiguration buildLocalizedConfiguration(
            String rootPath,
            FileConfiguration legacyConfiguration
    ) {
        YamlConfiguration localized = new YamlConfiguration();
        for (String key : legacyConfiguration.getKeys(true)) {
            if (!legacyConfiguration.isConfigurationSection(key)) {
                localized.set(key, copyValue(legacyConfiguration.get(key)));
            }
        }
        Set<String> customized = customizedLegacyKeys(rootPath, legacyConfiguration);
        applyLanguageSection(localized, fallbackLocale, rootPath, customized,
                DEFAULT_LOCALE.equalsIgnoreCase(fallbackLocale));
        if (!activeLocale.equals(fallbackLocale)) {
            applyLanguageSection(localized, activeLocale, rootPath, customized, false);
        }
        return localized;
    }

    private Set<String> customizedLegacyKeys(String rootPath, FileConfiguration legacyConfiguration) {
        // The config files come in English, whatever language the server uses. A text also isn't the
        // owner's when it was copied from the language files or comes from an earlier version.
        List<ConfigurationSection> shipped = Stream.of(DEFAULT_LOCALE, fallbackLocale, activeLocale)
                .map(locale -> bundledLanguages.get(locale.toLowerCase(Locale.ROOT)))
                .filter(Objects::nonNull)
                .map(language -> language.getConfigurationSection(rootPath))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Set<String> customized = new HashSet<>();
        for (ConfigurationSection section : shipped) {
            for (String key : section.getKeys(true)) {
                Object legacyValue = section.isConfigurationSection(key) ? null : legacyConfiguration.get(key);
                if (legacyValue != null
                        && shipped.stream().noneMatch(texts -> legacyValue.equals(texts.get(key)))
                        && !FormerDefaultTexts.bundled().contains(rootPath + "." + key, legacyValue)) {
                    customized.add(key);
                }
            }
        }
        return customized;
    }

    /**
     * @param keepSameText leave a text of the config file alone when the language file only repeats
     *                     the shipped one. Right for English, which is what the config files are in.
     */
    private void applyLanguageSection(
            YamlConfiguration target,
            String locale,
            String rootPath,
            Set<String> customizedLegacyKeys,
            boolean keepSameText
    ) {
        YamlConfiguration language = languages.get(locale);
        if (language == null) {
            return;
        }
        ConfigurationSection section = language.getConfigurationSection(rootPath);
        if (section == null) {
            return;
        }
        YamlConfiguration bundled = bundledLanguages.get(locale.toLowerCase(Locale.ROOT));
        ConfigurationSection bundledSection = bundled != null ? bundled.getConfigurationSection(rootPath) : null;

        for (String key : section.getKeys(true)) {
            if (section.isConfigurationSection(key)) {
                continue;
            }
            Object value = section.get(key);
            if (!(value instanceof String) && !isStringList(value)) {
                continue;
            }
            if (customizedLegacyKeys.contains(key)) {
                continue;
            }
            if (keepSameText
                    && bundledSection != null
                    && value.equals(bundledSection.get(key))
                    && target.contains(key)) {
                continue;
            }
            target.set(key, copyValue(value));
        }
    }

    private boolean hasLanguageSection(String rootPath) {
        YamlConfiguration active = languages.get(activeLocale);
        YamlConfiguration fallback = languages.get(fallbackLocale);
        return (active != null && active.isConfigurationSection(rootPath))
                || (fallback != null && fallback.isConfigurationSection(rootPath));
    }

    private String findString(String path) {
        YamlConfiguration active = languages.get(activeLocale);
        if (active != null && active.isString(path)) {
            return active.getString(path);
        }
        if (active != null && path.startsWith("MESSAGES.") && active.isString(path.substring(9))) {
            return active.getString(path.substring(9));
        }
        YamlConfiguration fallback = languages.get(fallbackLocale);
        if (fallback != null && fallback.isString(path)) {
            return fallback.getString(path);
        }
        if (fallback != null && path.startsWith("MESSAGES.") && fallback.isString(path.substring(9))) {
            return fallback.getString(path.substring(9));
        }
        return null;
    }

    private List<String> findStringList(String path) {
        YamlConfiguration active = languages.get(activeLocale);
        if (active != null && active.isList(path)) {
            return active.getStringList(path);
        }
        if (active != null && path.startsWith("MESSAGES.") && active.isList(path.substring(9))) {
            return active.getStringList(path.substring(9));
        }
        YamlConfiguration fallback = languages.get(fallbackLocale);
        if (fallback != null && fallback.isList(path)) {
            return fallback.getStringList(path);
        }
        if (fallback != null && path.startsWith("MESSAGES.") && fallback.isList(path.substring(9))) {
            return fallback.getStringList(path.substring(9));
        }
        return null;
    }

    private YamlConfiguration loadAndSyncLocale(String locale, File target, YamlConfiguration defaults) {
        try {
            Files.createDirectories(target.getParentFile().toPath());
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to create language directory.", e);
            return defaults;
        }

        if (!target.exists()) {
            try {
                defaults.save(target);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to create language file " + target.getPath(), e);
            }
            return defaults;
        }

        plugin.getConfigManager().syncGeneratedDefaults(
                "languages/" + target.getName(),
                target,
                defaults,
                "language-backups"
        );

        YamlConfiguration current = new YamlConfiguration();
        current.options().parseComments(true);
        try (java.io.Reader reader = new java.io.InputStreamReader(new java.io.FileInputStream(target), StandardCharsets.UTF_8)) {
            current.load(reader);
        } catch (IOException | InvalidConfigurationException e) {
            backupInvalidLanguage(target);
            if (warnedInvalidLocales.add(locale)) {
                plugin.getLogger().log(Level.WARNING,
                        "language file " + target.getPath()
                                + " is invalid. using bundled defaults in memory until it is fixed.",
                        e);
            }
            return defaults;
        }

        if ((current.contains("MENUS.SETTINGS-MENU-LEGACY") && !current.contains("MENUS.PREFERENCES-MENU")) || current.contains("MENUS.PREFERENCES-MENU.BUTTONS.TP_AUTO")) {
            plugin.getLogger().warning("Detected legacy language file format for " + locale + ". Resetting it to default...");
            backupInvalidLanguage(target);
            target.delete();
            try {
                defaults.save(target);
                try (java.io.Reader reader = new java.io.InputStreamReader(new java.io.FileInputStream(target), StandardCharsets.UTF_8)) {
                    current.load(reader);
                }
            } catch (IOException | InvalidConfigurationException e) {
                // fallback
            }
        }

        mergeMissing(current, defaults);
        return current;
    }

    private void mergeCurrentPlayerText(YamlConfiguration englishDefaults) {
        mergePlayerLegacyCustomizations(englishDefaults, DEFAULT_LOCALE, false);
    }

    private void mergePlayerLegacyCustomizations(YamlConfiguration target, String locale, boolean force) {
        ConfigManager config = plugin.getConfigManager();
        mergeSection(target, "MESSAGES", config.getLegacyMessages(), force);
        mergeSection(target, "DEATH_MESSAGES", config.getLegacyDeathMessages(), force);
        mergeTranslatableSection(target, "MENUS", config.getLegacyMenus(), true, MENU_EXCLUDED_PATHS, force);
        mergeFeature(target, "RTP", config.getRtp(), List.of("BLOCKED-WORLDS", "WORLD-RANGES", "LOBBY-WORLDS"), force);
        mergeFeature(target, "AMETHYST_TOOLS", config.getAmethystTools(),
                List.of("AMETHYST-GEAR.DRILL.DISABLED-BLOCKS"), force);
        mergeFeature(target, "ENDER_CHEST", config.getEnderChest(), List.of(), force);
        mergeFeature(target, "INVSEE", config.getInvsee(), List.of(), force);
        mergeFeature(target, "FREEZE", config.getFreeze(), List.of("FREEZE.SERVER-NAME", "FREEZE.ALLOWED-COMMANDS"), force);
        mergeFeature(target, "AUCTION_HOUSE", config.getAuctionHouse(), List.of(), force);
        mergeFeature(target, "ORDERS", config.getOrders(), List.of("CATEGORY_FILTERS"), force);
        mergeFeature(target, "DUELS", config.getDuels(),
                List.of("ARENA_SETTINGS", "MAP_SOURCES", "CROSS_SERVER.PROXY_SERVER_NAME"), force);
        mergeFeature(target, "FFA", config.getFfa(), List.of("ARENA_SETTINGS"), force);
        mergeFeature(target, "CRATES", config.getCrates(), List.of("CRATES"), force);
        mergeFeature(target, "SPAWNERS", config.getSpawners(), List.of("TYPES"), force);
        mergeFeature(target, "SPAWN_STASH", config.getSpawnStash(), List.of("TYPES"), force);
        mergeFeature(target, "NETWORK", config.getNetwork(), List.of(
                "NETWORK-STATUS.SERVERS", "NETWORK.LOCAL_DISPLAY_NAME", "NETWORK-STATUS.LOCAL-DISPLAY-NAME"), force);
        mergeFeature(target, "STAFF_MODE", config.getStaffMode(), List.of(), force);
        mergeFeature(target, "SERVER_WIPE", config.getServerWipe(), List.of(), force);
        mergeFeature(target, "WORTH", config.getWorth(), List.of("UNSELLABLE-ITEMS"), force);
        mergeShopText(target, config.getLegacyShop(), force);
        mergeFeature(target, "HIDE", config.getHide(), List.of("ALIASES", "SKINS", "STAFF-MARKER"), force);
        mergeFeature(target, "ENCHANTMENTS", config.getEnchantments(), List.of(
                "helmet", "chestplate", "leggings", "boots", "elytra", "bow", "crossbow",
                "sword", "axe", "pickaxe", "shovel", "hoe", "fishing_rod", "trident", "mace"), force);
    }

    private void mergeFeature(YamlConfiguration target, String feature, ConfigurationSection source, List<String> excludedPaths) {
        mergeTranslatableSection(target, "CONFIG." + feature, source, false, excludedPaths, false);
    }

    private void mergeFeature(YamlConfiguration target, String feature, ConfigurationSection source, List<String> excludedPaths, boolean force) {
        mergeTranslatableSection(target, "CONFIG." + feature, source, false, excludedPaths, force);
    }

    static int mergeShopText(YamlConfiguration target, ConfigurationSection shop) {
        return mergeShopText(target, shop, false);
    }

    static int mergeShopText(YamlConfiguration target, ConfigurationSection shop, boolean force) {
        ConfigurationSection shopGui = shop == null ? null : shop.getConfigurationSection("SHOP-GUI");
        if (shopGui == null) {
            return 0;
        }
        int added = 0;
        for (String path : shopGui.getKeys(true)) {
            if (shopGui.isConfigurationSection(path)
                    || path.toUpperCase(Locale.ROOT).endsWith(".MATERIAL")
                    || !isTranslatableValue(shopGui.get(path))) {
                continue;
            }
            String targetPath = "CONFIG.SHOP.SHOP-GUI." + path;
            if (force || !target.contains(targetPath, true)) {
                target.set(targetPath, copyValue(shopGui.get(path)));
                added++;
            }
        }
        return added;
    }

    static int mergeTranslatableSection(YamlConfiguration target, String targetRoot, ConfigurationSection source,
                                        boolean menu, List<String> excludedPaths) {
        return mergeTranslatableSection(target, targetRoot, source, menu, excludedPaths, false);
    }

    static int mergeTranslatableSection(YamlConfiguration target, String targetRoot, ConfigurationSection source,
                                        boolean menu, List<String> excludedPaths, boolean force) {
        if (source == null) return 0;
        int added = 0;
        for (String path : source.getKeys(true)) {
            if (source.isConfigurationSection(path) || isExcludedPath(path, excludedPaths)
                    || !isTranslatableValue(source.get(path)) || !isTranslatablePath(path, menu)) continue;
            String targetPath = targetRoot + "." + path;
            if (force || !target.contains(targetPath, true)) {
                target.set(targetPath, copyValue(source.get(path)));
                added++;
            }
        }
        return added;
    }

    private static boolean isTranslatablePath(String path, boolean menu) {
        String[] parts = path.toUpperCase(Locale.ROOT).split("\\.");
        String leaf = parts[parts.length - 1];
        for (String part : parts) {
            String normalizedPart = part.replace('_', '-');
            for (String marker : TECHNICAL_KEY_MARKERS) {
                String normalizedMarker = marker.replace('_', '-');
                if (normalizedPart.equals(normalizedMarker)
                        || normalizedPart.equals(normalizedMarker + "S")
                        || normalizedPart.startsWith(normalizedMarker + "-")
                        || normalizedPart.endsWith("-" + normalizedMarker)) return false;
            }
        }
        if (!menu) {
            for (String part : parts) if (part.equals("MESSAGES") || part.endsWith("-MESSAGES")) return true;
        }
        for (String marker : TEXT_KEY_MARKERS) if (leaf.contains(marker)) return true;
        return menu && Set.of("FORWARD-BUTTON", "RETURN-BUTTON", "START-BUTTON", "END-BUTTON").contains(leaf);
    }

    private static boolean isExcludedPath(String path, List<String> excludedPaths) {
        for (String excluded : excludedPaths) {
            if (path.equalsIgnoreCase(excluded)
                    || path.regionMatches(true, 0, excluded + ".", 0, excluded.length() + 1)) return true;
        }
        return false;
    }

    private static boolean isTranslatableValue(Object value) {
        return value instanceof String || isStringList(value);
    }

    private void backupInvalidLanguage(File file) {
        File backupFolder = new File(
                new File(plugin.getDataFolder(), "language-backups"),
                LocalDateTime.now().format(BACKUP_TIMESTAMP)
        );
        try {
            Files.createDirectories(backupFolder.toPath());
            Files.copy(
                    file.toPath(),
                    new File(backupFolder, file.getName()).toPath(),
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to back up invalid language file " + file.getPath(), e);
        }
    }

    private YamlConfiguration loadBundledLanguage(String locale) {
        String resourcePath = "languages/" + locale + ".yml";
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.options().parseComments(true);
        try (InputStream input = plugin.getResource(resourcePath)) {
            if (input == null) {
                plugin.getLogger().warning("Missing bundled language resource: " + resourcePath);
                return configuration;
            }
            configuration.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load bundled language " + resourcePath, e);
        }
        return configuration;
    }

    private void rebuildBuiltInTranslations() {
        builtInTranslations.clear();
        YamlConfiguration english = languages.get(DEFAULT_LOCALE);
        if (english == null) {
            return;
        }

        for (String path : english.getKeys(true)) {
            if (english.isConfigurationSection(path)) {
                continue;
            }
            Object source = english.get(path);
            Object translated = localizedValue(path);
            if (source instanceof String sourceText && translated instanceof String translatedText) {
                builtInTranslations.putIfAbsent(sourceText, translatedText);
            } else if (source instanceof List<?> sourceList && translated instanceof List<?> translatedList) {
                int size = Math.min(sourceList.size(), translatedList.size());
                for (int index = 0; index < size; index++) {
                    Object sourceLine = sourceList.get(index);
                    Object translatedLine = translatedList.get(index);
                    if (sourceLine instanceof String sourceText && translatedLine instanceof String translatedText) {
                        builtInTranslations.putIfAbsent(sourceText, translatedText);
                    }
                }
            }
        }
    }

    private Object localizedValue(String path) {
        YamlConfiguration active = languages.get(activeLocale);
        if (active != null && active.contains(path, true)) {
            return active.get(path);
        }
        YamlConfiguration fallback = languages.get(fallbackLocale);
        return fallback != null && fallback.contains(path, true) ? fallback.get(path) : null;
    }

    private String resolveAvailableLocale(String raw, String fallback, String role) {
        String resolved = resolveLocale(raw);
        if (resolved != null && languages.containsKey(resolved)) {
            return resolved;
        }
        if (raw != null) {
            String normalized = raw.trim()
                    .replace('-', '_')
                    .replace(' ', '_')
                    .toLowerCase(Locale.ROOT);
            for (String locale : languages.keySet()) {
                if (locale.equalsIgnoreCase(normalized) || locale.replace("_", "").equalsIgnoreCase(normalized.replace("_", ""))) {
                    return locale;
                }
            }
        }
        String warningKey = role + ":" + raw;
        if (warnedInvalidLocales.add(warningKey)) {
            plugin.getLogger().warning("Unknown " + role + " language '" + raw
                    + "'. falling back to " + fallback + ".");
        }
        return languages.containsKey(fallback) ? fallback : DEFAULT_LOCALE;
    }

    public static String resolveLocale(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim()
                .replace('-', '_')
                .replace(' ', '_')
                .toLowerCase(Locale.ROOT);
        String alias = LOCALE_ALIASES.get(normalized);
        if (alias != null) {
            return alias;
        }
        for (String locale : BUNDLED_LOCALES) {
            if (locale.equalsIgnoreCase(normalized)) {
                return locale;
            }
        }
        LanguageManager manager = current;
        if (manager != null) {
            for (String locale : manager.languages.keySet()) {
                if (locale.equalsIgnoreCase(normalized) || locale.replace("_", "").equalsIgnoreCase(normalized.replace("_", ""))) {
                    return locale;
                }
            }
        }
        return null;
    }

    private static Map<String, String> createLocaleAliases() {
        Map<String, String> aliases = new HashMap<>();
        alias(aliases, "en_US", "en", "english", "english_us", "american_english");
        alias(aliases, "es_ES", "es", "spanish", "espanol", "español", "spanyol");
        alias(aliases, "id_ID", "id", "indonesian", "indonesia", "bahasa", "bahasa_indonesia");
        alias(aliases, "pt_BR", "pt", "portuguese", "portuguese_brazil", "brazilian_portuguese");
        alias(aliases, "de_DE", "de", "german", "deutsch");
        alias(aliases, "fr_FR", "fr", "french", "francais", "français");
        alias(aliases, "ru_RU", "ru", "russian", "русский");
        alias(aliases, "zh_CN", "zh", "chinese", "simplified_chinese", "chinese_simplified", "mandarin");
        alias(aliases, "tr_TR", "tr", "turkish", "turkce", "türkçe");
        alias(aliases, "it_IT", "it", "italian", "italiano");
        alias(aliases, "pl_PL", "pl", "polish", "polski");
        alias(aliases, "nl_NL", "nl", "dutch", "nederlands");
        alias(aliases, "vi_VN", "vi", "vietnamese", "tieng_viet", "tiếng_việt");
        return Map.copyOf(aliases);
    }

    private static void alias(Map<String, String> aliases, String locale, String... values) {
        aliases.put(locale.toLowerCase(Locale.ROOT), locale);
        for (String value : values) {
            aliases.put(value.toLowerCase(Locale.ROOT), locale);
        }
    }

    static int mergeMissing(YamlConfiguration target, YamlConfiguration defaults) {
        int added = 0;
        for (String path : defaults.getKeys(true)) {
            if (!defaults.isConfigurationSection(path) && !target.contains(path, true)) {
                target.set(path, copyValue(defaults.get(path)));
                added++;
            }
        }
        return added;
    }

    private static void mergeSection(
            YamlConfiguration target,
            String targetRoot,
            ConfigurationSection source,
            boolean force
    ) {
        if (source == null) {
            return;
        }
        for (String path : source.getKeys(true)) {
            if (source.isConfigurationSection(path) || !isTranslatableValue(source.get(path))) {
                continue;
            }
            String targetPath = targetRoot + "." + path;
            if (force || !target.contains(targetPath, true)) {
                target.set(targetPath, copyValue(source.get(path)));
            }
        }
    }

    private static Object copyValue(Object value) {
        if (value instanceof List<?> list) {
            return new ArrayList<>(list);
        }
        if (value instanceof Map<?, ?> map) {
            return new LinkedHashMap<>(map);
        }
        return value;
    }

    private static boolean isStringList(Object value) {
        if (!(value instanceof List<?> list)) {
            return false;
        }
        return list.stream().allMatch(String.class::isInstance);
    }

    private static String replace(String value, String... placeholders) {
        String resolved = value == null ? "" : value;
        if (placeholders != null) {
            for (int index = 0; index + 1 < placeholders.length; index += 2) {
                String key = placeholders[index];
                String val = placeholders[index + 1];
                resolved = resolved.replace(key, val);
                if (key.equals("{quantity}")) {
                    resolved = resolved.replace("{Quantity}", val);
                }
            }
        }
        return resolved;
    }

    static String selectTextValue(String localized, String legacyFallback, String javaFallback) {
        if (localized != null) {
            return localized;
        }
        return legacyFallback != null ? legacyFallback : javaFallback;
    }

    private static String normalizeDisplayKey(String value) {
        return value == null || value.isBlank()
                ? "UNKNOWN"
                : value.trim().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
    }
}
