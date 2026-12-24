package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A text that is only in the code can't be changed or translated, and nobody notices that the entry
 * in the file does nothing (#471, #473).
 */
class TextsInCodeExistTest {

    private static final Path SOURCES = Path.of("src/main/java");
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Pattern MESSAGE =
            Pattern.compile("getMessage(?:OrDefault)?\\(\\s*\"([A-Z][\\w.\\-]*\\.[\\w.\\-]+)\"\\s*[,)]");
    private static final Pattern DUEL_MENU_TEXT =
            Pattern.compile("getGuiText(?:List)?\\(\\s*\"([\\w.\\-]+)\"");

    @Test
    void everyMessageIsInEveryLanguageFile() throws Exception {
        Set<String> messages = used(MESSAGE);
        assertTrue(messages.size() > 250, "found only " + messages.size());

        List<String> missing = new ArrayList<>();
        try (Stream<Path> languages = Files.list(RESOURCES.resolve("languages"))) {
            for (Path file : languages.sorted().toList()) {
                YamlConfiguration language = load(file);
                for (String message : messages) {
                    if (!language.contains("MESSAGES." + message)) {
                        missing.add(file.getFileName() + ": " + message);
                    }
                }
            }
        }
        assertEquals(List.of(), missing);
    }

    @Test
    void everyTextOfTheDuelMenusIsInDuelsYml() throws Exception {
        Set<String> texts = used(DUEL_MENU_TEXT);
        assertTrue(texts.size() > 50, "found only " + texts.size());

        YamlConfiguration duels = load(RESOURCES.resolve("duels.yml"));
        assertEquals(List.of(), texts.stream().filter(text -> !duels.contains("GUI." + text)).toList());
    }

    private static Set<String> used(Pattern pattern) throws IOException {
        Set<String> found = new TreeSet<>();
        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                Matcher matcher = pattern.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (matcher.find()) {
                    found.add(matcher.group(1));
                }
            }
        }
        return found;
    }

    private static YamlConfiguration load(Path file) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.load(file.toFile());
        return configuration;
    }
}
