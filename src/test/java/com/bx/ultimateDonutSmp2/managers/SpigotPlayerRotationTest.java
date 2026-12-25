package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpigotPlayerRotationTest {

    @Test
    void noPlayerIsTurnedWithoutATeleport() throws IOException {
        Pattern turned = Pattern.compile("[pP]layer\\.setRotation\\(");
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            List<Path> found = files.filter(file -> file.toString().endsWith(".java"))
                    .filter(file -> turned.matcher(read(file)).find())
                    .toList();
            assertEquals(List.of(), found, "Spigot throws UnsupportedOperationException when a player is turned directly");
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
