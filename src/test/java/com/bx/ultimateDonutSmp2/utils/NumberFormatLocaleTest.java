package com.bx.ultimateDonutSmp2.utils;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A decimal number must look the same on every machine (#446). Java uses the language of the system
 * when a format isn't given one, which turns 0.5 into 0,5 on half of the world's servers.
 */
class NumberFormatLocaleTest {

    private static final Path SOURCES = Path.of("src/main/java");
    private static final Pattern WITHOUT_LANGUAGE = Pattern.compile(
            "String\\.format\\(\\s*\"[^\"]*%[,.0-9]*(?:f|,d)"
                    + "|new DecimalFormat\\(\\s*\"[^\"]*\"\\s*\\)"
                    + "|\"[^\"]*%[,.0-9]*f[^\"]*\"\\.formatted\\(");

    @Test
    void decimalNumbersAreFormattedWithAFixedLanguage() throws IOException {
        try (Stream<Path> files = Files.walk(SOURCES)) {
            List<String> found = files.filter(file -> file.toString().endsWith(".java"))
                    .flatMap(file -> WITHOUT_LANGUAGE.matcher(read(file)).results()
                            .map(match -> file.getFileName() + ": " + match.group()))
                    .toList();

            assertEquals(List.of(), found);
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
