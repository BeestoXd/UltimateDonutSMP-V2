package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.amethyst.AmethystToolAppearance;
import com.bx.ultimateDonutSmp2.migration.BuiltInTextSection;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The texts that no other section covers can be changed in the language files (#475). */
class BuiltInTextsTest {

    private static final Pattern UNICODE = Pattern.compile("(?<!\\\\)\\\\u([0-9a-fA-F]{4})");
    private static final Pattern LITERAL = Pattern.compile("\"((?:[^\"\\\\\\n]|\\\\.)*)\"");

    @Test
    void aChangedTextReplacesTheOneInTheCode() throws Exception {
        YamlConfiguration shipped = yaml("BUILTIN:", "  a: '&aYes'", "  b: '&cNo'", "  c: '&7Maybe'");
        YamlConfiguration edited = yaml("BUILTIN:", "  a: '&aSure'", "  b: '&cNo'");

        assertEquals(Map.of("&aYes", "&aSure"), LanguageManager.builtInTexts(shipped, edited::getString));
        assertEquals(Map.of(), LanguageManager.builtInTexts(null, edited::getString));
    }

    @Test
    void everyTextStandsInTheCodeAndItsKeyFitsToIt() throws Exception {
        ConfigurationSection texts = load("en_US").getConfigurationSection("BUILTIN");
        Set<String> literals = literalsInTheCode();
        for (String file : List.of("dialog.yml", "config.yml", "menus.yml", "shop.yml", "pvp.yml", "crates.yml",
                "freeze.yml", "duels.yml")) {
            YamlConfiguration config = new YamlConfiguration();
            config.load(Path.of("src/main/resources/" + file).toFile());
            collectTexts(config.getValues(true), literals);
        }
        YamlConfiguration filter = new YamlConfiguration();
        filter.load(Path.of("src/main/resources/filter.yml").toFile());
        literals.addAll(filter.getKeys(false));
        literals.add(AmethystToolAppearance.ownedLoreTemplate(List.of("&cLasts 24h")).getFirst());
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        List<String> unknown = new ArrayList<>();
        for (String key : texts.getKeys(false)) {
            String text = texts.getString(key);
            assertEquals(HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)), 0, 10), key,
                    text);
            if (!literals.contains(text)) {
                unknown.add(text);
            }
        }
        assertTrue(texts.getKeys(false).size() > 1000);
        assertEquals(List.of(), unknown, "these texts are gone");
    }

    @Test
    void anUpdateReplacesTheTextsThatAreGoneAndKeepsWhatAnOwnerWrote() {
        List<String> lines = new ArrayList<>(List.of(
                "MESSAGES:",
                "  HELLO: 'Hi'",
                "BUILTIN:",
                "    old: 'a long text",
                "      in two lines'",
                "    a: '&aSure'",
                "    older: A long text without",
                "      quotes, that goes on",
                "      in the next lines.",
                "    b: A text of the owner",
                "      in two lines",
                "QUICK_BUY:",
                "  old: 'x'"));
        List<String> shipped = List.of(
                "BUILTIN:",
                "  b: '&cNo'",
                "  c: '&7New',",
                "  a: '&aYes'",
                "QUICK_BUY:",
                "  new: 'y'");

        assertEquals(3, BuiltInTextSection.sync(lines, shipped));

        assertEquals(List.of(
                "MESSAGES:",
                "  HELLO: 'Hi'",
                "BUILTIN:",
                "    b: A text of the owner",
                "      in two lines",
                "    c: '&7New',",
                "    a: '&aSure'",
                "QUICK_BUY:",
                "  old: 'x'"), lines);
        assertEquals(0, BuiltInTextSection.sync(lines, shipped));
    }

    private static void collectTexts(Object value, Set<String> texts) {
        switch (value) {
            case String text -> texts.add(text);
            case List<?> list -> list.forEach(entry -> collectTexts(entry, texts));
            case Map<?, ?> map -> map.values().forEach(entry -> collectTexts(entry, texts));
            default -> {
            }
        }
    }

    private static Set<String> literalsInTheCode() throws Exception {
        Set<String> literals = new HashSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                Matcher matcher = LITERAL.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (matcher.find()) {
                    literals.add(UNICODE.matcher(matcher.group(1))
                            .replaceAll(code -> Matcher.quoteReplacement(
                                    String.valueOf((char) Integer.parseInt(code.group(1), 16))))
                            .translateEscapes());
                }
            }
        }
        return literals;
    }

    private static YamlConfiguration load(String locale) throws Exception {
        YamlConfiguration language = new YamlConfiguration();
        language.load(Path.of("src/main/resources/languages/" + locale + ".yml").toFile());
        return language;
    }

    private static YamlConfiguration yaml(String... lines) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(String.join("\n", lines) + "\n");
        return configuration;
    }
}
