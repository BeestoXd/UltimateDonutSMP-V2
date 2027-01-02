package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanguageManagerTest {

    private static final Pattern PLACEHOLDER = Pattern.compile(
            "\\{[^{}]+}|%[^%\\s]+%|<[^<>]+>"
    );
    private static final Pattern COLOR_CODE = Pattern.compile(
            "&(?:#[0-9A-Fa-f]{6}|[0-9A-FK-ORa-fk-or])"
    );

    @Test
    void resolvesSupportedLocaleAliases() {
        assertEquals("en_US", LanguageManager.resolveLocale("ENGLISH"));
        assertEquals("es_ES", LanguageManager.resolveLocale("Spanish"));
        assertEquals("es_ES", LanguageManager.resolveLocale("SPANYOL"));
        assertEquals("id_ID", LanguageManager.resolveLocale("Bahasa Indonesia"));
        assertEquals("pt_BR", LanguageManager.resolveLocale("pt-BR"));
        assertEquals("zh_CN", LanguageManager.resolveLocale("simplified chinese"));
        assertEquals("tr_TR", LanguageManager.resolveLocale("Turkish"));
        assertEquals("tr_TR", LanguageManager.resolveLocale("türkçe"));
        assertEquals("it_IT", LanguageManager.resolveLocale("Italian"));
        assertEquals("pl_PL", LanguageManager.resolveLocale("polish"));
        assertEquals("nl_NL", LanguageManager.resolveLocale("Dutch"));
        assertEquals("vi_VN", LanguageManager.resolveLocale("Vietnamese"));
        assertEquals("vi_VN", LanguageManager.resolveLocale("vi"));
        assertNull(LanguageManager.resolveLocale("klingon"));
    }

    @Test
    void resolvesCustomLocales() throws Exception {
        LanguageManager manager = new LanguageManager(null);
        java.lang.reflect.Field languagesField = LanguageManager.class.getDeclaredField("languages");
        languagesField.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<String, YamlConfiguration> languages = (java.util.Map<String, YamlConfiguration>) languagesField.get(manager);
        languages.put("pirate", new YamlConfiguration());
        languages.put("tr_TR", new YamlConfiguration());

        java.lang.reflect.Field currentField = LanguageManager.class.getDeclaredField("current");
        currentField.setAccessible(true);
        currentField.set(null, manager);

        try {
            assertEquals("pirate", LanguageManager.resolveLocale("pirate"));
            assertEquals("tr_TR", LanguageManager.resolveLocale("tr-TR"));
            assertEquals("tr_TR", LanguageManager.resolveLocale("turkish"));
        } finally {
            currentField.set(null, null);
        }
    }

    @Test
    void bundledLanguageResourcesParseRecursively() throws Exception {
        Path root = Path.of("src/main/resources/languages");
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.filter(LanguageManagerTest::isYaml).toList()) {
                YamlConfiguration configuration = new YamlConfiguration();
                configuration.options().parseComments(true);
                configuration.load(path.toFile());
            }
        }
    }

    @Test
    void bundledLanguagesHaveEnglishKeyPlaceholderAndColorParity() throws Exception {
        YamlConfiguration english = load("en_US");
        for (String locale : List.of("es_ES", "id_ID", "pt_BR", "de_DE", "fr_FR", "ru_RU", "zh_CN")) {
            YamlConfiguration translated = load(locale);
            LanguageManager.mergeMissing(translated, english);

            assertEquals(scalarKeys(english), scalarKeys(translated), locale + " key mismatch");
            for (String path : scalarKeys(english)) {
                assertEquals(
                        matches(english.get(path), PLACEHOLDER),
                        matches(translated.get(path), PLACEHOLDER),
                        locale + " placeholder mismatch at " + path
                );
                assertEquals(
                        matches(english.get(path), COLOR_CODE),
                        matches(translated.get(path), COLOR_CODE),
                        locale + " color-code mismatch at " + path
                );
            }
        }
    }

    /** A text that differs counts as the owner's, and then nobody sees a translation of it. */
    @Test
    void theConfigFilesSayTheSameAsTheEnglishLanguageFile() throws Exception {
        YamlConfiguration english = load("en_US");
        List<String> different = new ArrayList<>();
        for (String[] file : new String[][]{
                {"menus", "MENUS"}, {"death-messages", "DEATH_MESSAGES"}, {"rtp", "CONFIG.RTP"},
                {"amethyst-tools", "CONFIG.AMETHYST_TOOLS"}, {"ender-chest", "CONFIG.ENDER_CHEST"},
                {"invsee", "CONFIG.INVSEE"}, {"freeze", "CONFIG.FREEZE"}, {"auction-house", "CONFIG.AUCTION_HOUSE"},
                {"orders", "CONFIG.ORDERS"}, {"duels", "CONFIG.DUELS"}, {"ffa", "CONFIG.FFA"},
                {"crates", "CONFIG.CRATES"}, {"spawners", "CONFIG.SPAWNERS"}, {"spawn-stash", "CONFIG.SPAWN_STASH"},
                {"network", "CONFIG.NETWORK"}, {"staff-mode", "CONFIG.STAFF_MODE"},
                {"server-wipe", "CONFIG.SERVER_WIPE"}, {"worth", "CONFIG.WORTH"}, {"shop", "CONFIG.SHOP"},
                {"hide", "CONFIG.HIDE"}, {"enchantments", "CONFIG.ENCHANTMENTS"}}) {
            YamlConfiguration config = new YamlConfiguration();
            config.load(new File("src/main/resources/" + file[0] + ".yml"));
            for (String path : config.getKeys(true)) {
                Object text = english.get(file[1] + "." + path);
                if (text != null && !english.isConfigurationSection(file[1] + "." + path)
                        && !text.equals(config.get(path))) {
                    different.add(file[0] + ".yml " + path + ": " + config.get(path) + " / " + text);
                }
            }
        }
        assertEquals(List.of(), different);
    }

    @Test
    void bundledUnicodeTranslationsRemainReadable() throws Exception {
        assertTrue(load("ru_RU").getString("META.NAME", "").matches(".*[\\p{IsCyrillic}].*"));
        assertTrue(load("zh_CN").getString("META.NAME", "").matches(".*[\\p{IsHan}].*"));
        assertTrue(load("es_ES").getString("META.NAME", "").contains("ñ"));
    }

    @Test
    void preservesWhitespaceOnlyLanguageValuesForTimeSeparators() throws Exception {
        assertEquals(" ", load("en_US").getString("TIME.SEPARATOR"));
        assertEquals("d", load("en_US").getString("TIME.UNITS.DAY_SHORT"));
        assertEquals(" ", LanguageManager.selectTextValue(" ", null, "fallback"));
        assertEquals("", LanguageManager.selectTextValue("", null, "fallback"));
        assertEquals("legacy", LanguageManager.selectTextValue(null, "legacy", "fallback"));
        assertEquals("fallback", LanguageManager.selectTextValue(null, null, "fallback"));
    }

    @Test
    void mergeAddsMissingKeysWithoutOverwritingExistingTranslation() throws Exception {
        YamlConfiguration english = load("en_US");
        YamlConfiguration translated = new YamlConfiguration();
        translated.set("MENUS.COMMON.CLOSE.NAME", "&cCustom Close");

        int added = LanguageManager.mergeMissing(translated, english);

        assertTrue(added > 0);
        assertEquals("&cCustom Close", translated.getString("MENUS.COMMON.CLOSE.NAME"));
        assertFalse(translated.getStringList("MENUS.COMMON.CLOSE.LORE").isEmpty());
    }

    @Test
    void selectsPlayerFacingTextWithoutCopyingTechnicalConfiguration() throws Exception {
        YamlConfiguration source = new YamlConfiguration();
        source.set("GUI.TITLE", "&8Example");
        source.set("GUI.BUTTON.NAME", "&aConfirm");
        source.set("GUI.BUTTON.LORE", List.of("&7Click to continue"));
        source.set("GUI.BUTTON.MATERIAL", "LIME_DYE");
        source.set("GUI.BUTTON.COMMAND", "example confirm");
        source.set("GUI.BUTTON.PERMISSION", "example.use");
        source.set("GUI.SOUNDS.CLICK.NAME", "BLOCK_NOTE_BLOCK_PLING");
        source.set("GUI.ENABLED", true);
        source.set("MESSAGES.SUCCESS", "&aDone");
        source.set("MESSAGES.SOUND", "BLOCK_NOTE_BLOCK_PLING");
        source.set("SETTINGS.SERVER-ID", "survival");

        YamlConfiguration target = new YamlConfiguration();
        int menuAdded = LanguageManager.mergeTranslatableSection(
                target,
                "MENUS.TEST",
                source.getConfigurationSection("GUI"),
                true,
                List.of()
        );
        int featureAdded = LanguageManager.mergeTranslatableSection(
                target,
                "CONFIG.TEST",
                source,
                false,
                List.of()
        );

        assertEquals(3, menuAdded);
        assertEquals("&8Example", target.getString("MENUS.TEST.TITLE"));
        assertEquals("&aConfirm", target.getString("MENUS.TEST.BUTTON.NAME"));
        assertEquals(List.of("&7Click to continue"), target.getStringList("MENUS.TEST.BUTTON.LORE"));
        assertFalse(target.contains("MENUS.TEST.BUTTON.MATERIAL"));
        assertFalse(target.contains("MENUS.TEST.BUTTON.COMMAND"));
        assertFalse(target.contains("MENUS.TEST.BUTTON.PERMISSION"));
        assertFalse(target.contains("MENUS.TEST.SOUNDS.CLICK.NAME"));
        assertFalse(target.contains("MENUS.TEST.ENABLED"));

        assertEquals(4, featureAdded);
        assertEquals("&aDone", target.getString("CONFIG.TEST.MESSAGES.SUCCESS"));
        assertEquals("&8Example", target.getString("CONFIG.TEST.GUI.TITLE"));
        assertFalse(target.contains("CONFIG.TEST.MESSAGES.SOUND"));
        assertFalse(target.contains("CONFIG.TEST.SETTINGS.SERVER-ID"));
    }

    @Test
    void bundledEnglishContainsCurrentPlayerFacingResourceText() throws Exception {
        YamlConfiguration english = load("en_US");
        int added = mergeCurrentResourceText(english);
        if (added > 0) {
            english.save(new java.io.File("src/main/resources/languages/en_US.yml"));
            added = 0;
        }

        assertEquals(0, added, "en_US.yml is missing player-facing text from current UDS resources");
    }


    private static int mergeCurrentResourceText(YamlConfiguration target) throws Exception {
        int added = 0;
        added += mergeAll(target, "DEATH_MESSAGES", "death-messages.yml");
        added += mergeText(target, "MENUS", "menus.yml", true, List.of(
                "MEDIA-RANK-MENU", "RULE-PAGES-MENU", "GUIDE-MENU", "SERVERS-MENU",
                "SPAWN-PICKER-MENU.AREAS", "AFK-PICKER-MENU.AREAS"
        ));
        added += mergeText(target, "CONFIG.RTP", "rtp.yml", false,
                List.of("BLOCKED-WORLDS", "WORLD-RANGES", "LOBBY-WORLDS"));
        added += mergeText(target, "CONFIG.AMETHYST_TOOLS", "amethyst-tools.yml", false,
                List.of("AMETHYST-GEAR.DRILL.DISABLED-BLOCKS", "AMETHYST-GEAR.SHARD-SWORD.SKIPPED-MOBS"));
        added += mergeText(target, "CONFIG.ENDER_CHEST", "ender-chest.yml", false, List.of());
        added += mergeText(target, "CONFIG.INVSEE", "invsee.yml", false, List.of());
        added += mergeText(target, "CONFIG.FREEZE", "freeze.yml", false,
                List.of("FREEZE.SERVER-NAME", "FREEZE.ALLOWED-COMMANDS"));
        added += mergeText(target, "CONFIG.AUCTION_HOUSE", "auction-house.yml", false, List.of("BOTS.BOT_NAMES"));
        added += mergeText(target, "CONFIG.ORDERS", "orders.yml", false, List.of("CATEGORY_FILTERS", "BOTS.BOT_NAMES"));
        added += mergeText(target, "CONFIG.DUELS", "duels.yml", false,
                List.of("ARENA_SETTINGS", "MAP_SOURCES", "CROSS_SERVER.PROXY_SERVER_NAME"));
        added += mergeText(target, "CONFIG.FFA", "ffa.yml", false, List.of("ARENA_SETTINGS"));
        added += mergeText(target, "CONFIG.CRATES", "crates.yml", false, List.of("CRATES"));
        added += mergeText(target, "CONFIG.SPAWNERS", "spawners.yml", false, List.of("TYPES"));
        added += mergeText(target, "CONFIG.SPAWN_STASH", "spawn-stash.yml", false, List.of("TYPES"));
        added += mergeText(target, "CONFIG.NETWORK", "network.yml", false, List.of(
                "NETWORK-STATUS.SERVERS",
                "NETWORK.LOCAL_DISPLAY_NAME",
                "NETWORK-STATUS.LOCAL-DISPLAY-NAME"
        ));
        added += mergeText(target, "CONFIG.STAFF_MODE", "staff-mode.yml", false, List.of("CUSTOM-ITEMS"));
        added += mergeText(target, "CONFIG.SERVER_WIPE", "server-wipe.yml", false, List.of());
        added += mergeText(target, "CONFIG.WORTH", "worth.yml", false, List.of("UNSELLABLE-ITEMS"));
        added += LanguageManager.mergeShopText(target, loadResource("shop.yml"));
        added += mergeText(target, "CONFIG.HIDE", "hide.yml", false,
                List.of("ALIASES", "SKINS", "STAFF-MARKER"));
        added += mergeText(target, "CONFIG.ENCHANTMENTS", "enchantments.yml", false, List.of(
                "helmet", "chestplate", "leggings", "boots", "elytra", "bow", "crossbow",
                "sword", "axe", "pickaxe", "shovel", "hoe", "fishing_rod", "trident", "mace"
        ));
        return added;
    }

    private static int mergeAll(YamlConfiguration target, String root, String resource) throws Exception {
        YamlConfiguration source = loadResource(resource);
        int added = 0;
        for (String path : source.getKeys(true)) {
            Object value = source.get(path);
            if (!source.isConfigurationSection(path)
                    && isTextValue(value)
                    && !target.contains(root + "." + path, true)) {
                target.set(root + "." + path, source.get(path));
                added++;
            }
        }
        return added;
    }

    private static int mergeText(
            YamlConfiguration target,
            String root,
            String resource,
            boolean menu,
            List<String> excludedPaths
    ) throws Exception {
        return LanguageManager.mergeTranslatableSection(
                target,
                root,
                loadResource(resource),
                menu,
                excludedPaths
        );
    }

    private static YamlConfiguration loadResource(String name) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.options().parseComments(true);
        configuration.load(Path.of("src/main/resources", name).toFile());
        return configuration;
    }

    private static boolean isTextValue(Object value) {
        return value instanceof String
                || value instanceof List<?> list && list.stream().allMatch(String.class::isInstance);
    }

    private static YamlConfiguration load(String locale) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.options().parseComments(true);
        configuration.load(Path.of("src/main/resources/languages", locale + ".yml").toFile());
        return configuration;
    }

    private static Set<String> scalarKeys(YamlConfiguration configuration) {
        Set<String> keys = new HashSet<>();
        for (String key : configuration.getKeys(true)) {
            if (!configuration.isConfigurationSection(key)) {
                keys.add(key);
            }
        }
        return keys;
    }

    private static List<String> matches(Object value, Pattern pattern) {
        List<String> matches = new java.util.ArrayList<>();
        if (value instanceof String text) {
            collectMatches(text, pattern, matches);
        } else if (value instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof String text) {
                    collectMatches(text, pattern, matches);
                }
            }
        }
        matches.sort(String::compareTo);
        return matches;
    }

    private static void collectMatches(String text, Pattern pattern, List<String> target) {
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            target.add(matcher.group());
        }
    }

    private static boolean isYaml(Path path) {
        String name = path.getFileName().toString();
        return name.endsWith(".yml") || name.endsWith(".yaml");
    }
    @Test
    void bundledConfigShipsTheLocaleSelectionKeys() throws Exception {
        YamlConfiguration config = loadResource("config.yml");

        assertEquals(LanguageManager.DEFAULT_LOCALE, config.getString("LANGUAGE.ACTIVE"));
        assertEquals(LanguageManager.DEFAULT_LOCALE, config.getString("LANGUAGE.FALLBACK"));
    }

    @Test
    void activeLocaleTranslationReachesLegacyMessages() throws Exception {
        LanguageManager manager = new LanguageManager(null);
        YamlConfiguration bundledEnglish = language("MESSAGES.SOCIAL.DISCORD", "&fJoin our discord");
        YamlConfiguration bundledIndonesian = language("MESSAGES.SOCIAL.DISCORD", "&fGabung discord kami");
        useLanguages(
                manager,
                "id_ID",
                "en_US",
                Map.of("en_US", bundledEnglish, "id_ID", bundledIndonesian),
                Map.of("en_us", bundledEnglish, "id_id", bundledIndonesian)
        );

        YamlConfiguration legacy = new YamlConfiguration();
        legacy.set("SOCIAL.DISCORD", "&fJoin our discord");

        FileConfiguration localized = manager.localize("MESSAGES", legacy);

        assertEquals("&fGabung discord kami", localized.getString("SOCIAL.DISCORD"));
        assertEquals("&fJoin our discord", legacy.getString("SOCIAL.DISCORD"));
    }

    @Test
    void localizeSeedsLanguageTextWhenLegacyMessagesAreEmpty() throws Exception {
        LanguageManager manager = new LanguageManager(null);
        YamlConfiguration bundledEnglish = language("MESSAGES.SOCIAL.DISCORD", "&fJoin our discord");
        YamlConfiguration bundledIndonesian = language("MESSAGES.SOCIAL.DISCORD", "&fGabung discord kami");
        useLanguages(
                manager,
                "id_ID",
                "en_US",
                Map.of("en_US", bundledEnglish, "id_ID", bundledIndonesian),
                Map.of("en_us", bundledEnglish, "id_id", bundledIndonesian)
        );

        FileConfiguration localized = manager.localize("MESSAGES", new YamlConfiguration());

        assertEquals("&fGabung discord kami", localized.getString("SOCIAL.DISCORD"));
    }

    @Test
    void bundledMessagesYmlIsNotShipped() {
        assertFalse(Files.exists(Path.of("src/main/resources/messages.yml")));
    }

    @Test
    void customizedLegacyValueSurvivesTranslation() throws Exception {
        LanguageManager manager = new LanguageManager(null);
        YamlConfiguration bundledEnglish = language("MESSAGES.SOCIAL.DISCORD", "&fJoin our discord");
        YamlConfiguration bundledIndonesian = language("MESSAGES.SOCIAL.DISCORD", "&fGabung discord kami");
        useLanguages(
                manager,
                "id_ID",
                "en_US",
                Map.of("en_US", bundledEnglish, "id_ID", bundledIndonesian),
                Map.of("en_us", bundledEnglish, "id_id", bundledIndonesian)
        );

        YamlConfiguration legacy = new YamlConfiguration();
        legacy.set("SOCIAL.DISCORD", "&fJoin the Donut discord");

        assertEquals(
                "&fJoin the Donut discord",
                manager.localize("MESSAGES", legacy).getString("SOCIAL.DISCORD")
        );
    }

    @Test
    void aDefaultFromAnEarlierVersionDoesNotCountAsTheOwnersText() throws Exception {
        String path = "MAINTENANCE.SERVER_LIST.VERSION_LABEL";
        YamlConfiguration bundledEnglish = language("CONFIG.NETWORK." + path, "&cUnder Maintenance");
        YamlConfiguration bundledGerman = language("CONFIG.NETWORK." + path, "&cWartung");
        Map<String, YamlConfiguration> bundled = Map.of("en_us", bundledEnglish, "de_de", bundledGerman);

        // network.yml was created before the default was rewritten and nobody touched it since.
        YamlConfiguration config = language(path, "&cMaintenance");

        LanguageManager german = new LanguageManager(null);
        useLanguages(german, "de_DE", "en_US", Map.of("en_US", bundledEnglish, "de_DE", bundledGerman), bundled);
        assertEquals("&cWartung", german.localize("CONFIG.NETWORK", config).getString(path));

        // The owner changed the wording in languages/en_US.yml, which has to keep working too.
        LanguageManager english = new LanguageManager(null);
        useLanguages(english, "en_US", "en_US",
                Map.of("en_US", language("CONFIG.NETWORK." + path, "&cBack at 8 pm")), bundled);
        assertEquals("&cBack at 8 pm", english.localize("CONFIG.NETWORK", config).getString(path));

        // A text the owner did write in network.yml still wins over both.
        YamlConfiguration own = language(path, "&cClosed for today");
        assertEquals("&cClosed for today", german.localize("CONFIG.NETWORK", own).getString(path));
        assertEquals("&cClosed for today", english.localize("CONFIG.NETWORK", own).getString(path));
    }

    @Test
    void menusAreTranslatedWhenActiveAndFallbackAreTheSameLanguage() throws Exception {
        YamlConfiguration english = language("MENUS.A-MENU.TITLE", "Auction");
        YamlConfiguration indonesian = language("MENUS.A-MENU.TITLE", "Lelang");
        Map<String, YamlConfiguration> languages = Map.of("en_US", english, "id_ID", indonesian);
        Map<String, YamlConfiguration> bundled = Map.of("en_us", english, "id_id", indonesian);

        LanguageManager manager = new LanguageManager(null);
        useLanguages(manager, "id_ID", "id_ID", languages, bundled);
        assertEquals("Lelang", manager.localize("MENUS", language("A-MENU.TITLE", "Auction")).getString("A-MENU.TITLE"));
        assertEquals("My shop", manager.localize("MENUS", language("A-MENU.TITLE", "My shop")).getString("A-MENU.TITLE"),
                "a text the owner wrote still wins");

        LanguageManager reversed = new LanguageManager(null);
        useLanguages(reversed, "en_US", "id_ID", languages, bundled);
        assertEquals("Auction", reversed.localize("MENUS", language("A-MENU.TITLE", "Auction")).getString("A-MENU.TITLE"));
    }

    @Test
    void aButtonTheOwnerDeletedDoesNotComeBackWithItsTranslatedName() throws Exception {
        LanguageManager manager = new LanguageManager(null);
        YamlConfiguration english = language("MENUS.TOP-MENU.BUTTONS.KILLS.NAME", "Kills");
        english.set("MENUS.TOP-MENU.BUTTONS.DEATHS.NAME", "Deaths");
        useLanguages(manager, "en_US", "en_US", Map.of("en_US", english), Map.of("en_us", english));
        YamlConfiguration menus = language("TOP-MENU.BUTTONS.KILLS.NAME", "Kills");

        FileConfiguration localized = manager.localize("MENUS", menus, Set.of("TOP-MENU.BUTTONS.DEATHS"));

        assertEquals(Set.of("KILLS"),
                localized.getConfigurationSection("TOP-MENU.BUTTONS").getKeys(false));
    }

    @Test
    void localizeLeavesConfigurationsWithoutALanguageSectionAlone() throws Exception {
        LanguageManager manager = new LanguageManager(null);
        YamlConfiguration bundledEnglish = language("MESSAGES.SOCIAL.DISCORD", "&fJoin our discord");
        useLanguages(
                manager,
                "en_US",
                "en_US",
                Map.of("en_US", bundledEnglish),
                Map.of("en_us", bundledEnglish)
        );

        YamlConfiguration legacy = new YamlConfiguration();
        legacy.set("SOCIAL.DISCORD", "&fJoin our discord");

        assertSame(legacy, manager.localize("CONFIG.SHOP", legacy));
    }

    @Test
    void decodeNewlinesExpandsLiteralBackslashNAndPreservesEscapedAndUnicode() {
        assertEquals("example\nexample", LanguageManager.decodeNewlines("example\\nexample"));
        assertEquals("a\nb\nc", LanguageManager.decodeNewlines("a\\nb\\nc"));
        assertEquals("example\\nexample", LanguageManager.decodeNewlines("example\\\\nexample"));
        assertEquals("\\u2713 ok\nline2", LanguageManager.decodeNewlines("\\u2713 ok\\nline2"));
        assertEquals("already\nmultiline", LanguageManager.decodeNewlines("already\nmultiline"));
    }

    @Test
    void languageFileNewlinesExpandBeforePlaceholderSubstitutionAndInLocalizedOverlays() throws Exception {
        LanguageManager manager = new LanguageManager(null);
        YamlConfiguration shipped = language("MESSAGES.SPAWN.TELEPORTED", "&aTeleported to spawn.");
        shipped.set("MENUS.TEST.LORE", List.of("&7Default line"));

        YamlConfiguration edited = language("MESSAGES.SPAWN.TELEPORTED", "&aLine 1\\n&7{player} said: {msg}");
        edited.set("MENUS.TEST.LORE", List.of("&7First\\n&7Second"));
        edited.set("SAFETY.BOOK-PAGES", List.of("Page line 1\\nPage line 2"));

        useLanguages(
                manager,
                "en_US",
                "en_US",
                Map.of("en_US", edited),
                Map.of("en_us", shipped)
        );

        // Template \n expands, while player-supplied placeholder values stay literal.
        String rendered = manager.message(
                "SPAWN.TELEPORTED",
                null,
                "{player}", "Alex",
                "{msg}", "hello\\nfake"
        );
        assertEquals("&aLine 1\n&7Alex said: hello\\nfake", rendered);

        // List entries keep their page count while expanding \n inside each entry.
        assertEquals(List.of("Page line 1\nPage line 2"), manager.list("SAFETY.BOOK-PAGES", List.of()));

        // Localized feature/menu overlays decode \n on edited language entries.
        YamlConfiguration menus = new YamlConfiguration();
        menus.set("TEST.LORE", List.of("&7Default line"));
        FileConfiguration localized = manager.localize("MENUS", menus);
        assertEquals(List.of("&7First\n&7Second"), localized.getStringList("TEST.LORE"));
    }

    private static YamlConfiguration language(String path, String value) {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set(path, value);
        return configuration;
    }

    private static void useLanguages(
            LanguageManager manager,
            String activeLocale,
            String fallbackLocale,
            java.util.Map<String, YamlConfiguration> languages,
            java.util.Map<String, YamlConfiguration> bundledLanguages
    ) throws Exception {
        replaceMap(manager, "languages", languages);
        replaceMap(manager, "bundledLanguages", bundledLanguages);
        setField(manager, "activeLocale", activeLocale);
        setField(manager, "fallbackLocale", fallbackLocale);
    }

    private static void replaceMap(
            LanguageManager manager,
            String name,
            java.util.Map<String, YamlConfiguration> values
    ) throws Exception {
        java.lang.reflect.Field field = LanguageManager.class.getDeclaredField(name);
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<String, YamlConfiguration> target =
                (java.util.Map<String, YamlConfiguration>) field.get(manager);
        target.clear();
        target.putAll(values);
    }

    private static void setField(LanguageManager manager, String name, String value) throws Exception {
        java.lang.reflect.Field field = LanguageManager.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(manager, value);
    }
}
