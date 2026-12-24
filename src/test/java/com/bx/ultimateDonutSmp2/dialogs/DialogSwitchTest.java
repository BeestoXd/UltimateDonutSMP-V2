package com.bx.ultimateDonutSmp2.dialogs;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code ENABLED: false} in dialog.yml has to keep every dialog closed, also those that a menu opens. */
class DialogSwitchTest {

    private static final Path SOURCES = Path.of("src/main/java/com/bx/ultimateDonutSmp2");

    @Test
    void aMenuGetsNoScreenWhileDialogsAreOff() throws IOException {
        String manager = Files.readString(SOURCES.resolve("dialogs/DialogManager.java"));
        assertTrue(Pattern.compile("T getScreen\\(Class<T> screenClass\\) \\{\\s+if \\(!config\\.isEnabled\\(\\)\\) \\{\\s+return null;")
                .matcher(manager).find());
    }

    @Test
    void menusAskTheManagerForTheirScreens() throws IOException {
        Pattern created = Pattern.compile("new (?:QuickBuyItemDialog|OrdersDialog|BountyDialog|\\w+Dialog)\\(plugin");
        try (Stream<Path> files = Files.walk(SOURCES)) {
            List<String> direct = files.filter(file -> file.toString().endsWith(".java"))
                    .filter(file -> !file.startsWith(SOURCES.resolve("dialogs")))
                    .filter(file -> created.matcher(read(file)).find())
                    .map(Path::toString).toList();
            assertEquals(List.of(), direct);
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
