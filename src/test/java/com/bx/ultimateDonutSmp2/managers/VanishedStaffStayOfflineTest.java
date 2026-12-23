package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Players must not find vanished staff in a list or a suggestion (#412). HideManager knows who may see
 * whom, so the menus and completions for players have to ask it instead of listing everybody online.
 */
class VanishedStaffStayOfflineTest {

    private static final Path COMMANDS = Path.of("src/main/java/com/bx/ultimateDonutSmp2/commands");
    private static final Path DIALOGS = Path.of("src/main/java/com/bx/ultimateDonutSmp2/dialogs/screens");

    @Test
    void completionsForPlayersComeFromTheHideManager() throws Exception {
        for (String completer : List.of("FriendsTabCompleter", "IgnoreTabCompleter", "MessageTabCompleter")) {
            String source = Files.readString(COMMANDS.resolve(completer + ".java"));
            assertEquals(0, count(source, "getOnlinePlayers()"), completer);
        }
    }

    @Test
    void dialogsThatListPlayersSkipConcealedOnes() throws Exception {
        assertEquals(1, count(Files.readString(DIALOGS.resolve("PlayerListDialog.java")),
                "isConcealedFrom(viewer, target)"));
        for (String dialog : List.of("FriendsDialog", "StatsDialog", "PlayerListDialog")) {
            String source = Files.readString(DIALOGS.resolve(dialog + ".java"));
            assertEquals(1, count(source, "getOnlinePlayers()"), dialog);
            assertEquals(1, count(source, "hiddenFrom(player, online)") + count(source, "!hiddenFrom(viewer, online)) {"),
                    dialog);
        }
    }

    private static long count(String source, String needle) {
        return Stream.of(source.split("\\R")).filter(line -> line.contains(needle)).count();
    }
}
