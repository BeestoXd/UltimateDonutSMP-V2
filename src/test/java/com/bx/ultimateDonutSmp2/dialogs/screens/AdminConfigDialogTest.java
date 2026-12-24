package com.bx.ultimateDonutSmp2.dialogs.screens;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminConfigDialogTest {

    private static final List<String> LORE = List.of("&7Breaks 9 blocks", "", "  &7Time left: {time}");

    @Test
    void openingAListAndSavingItChangesNothing() {
        assertEquals(LORE, AdminConfigDialog.listToSave(LORE, LORE));
    }

    @Test
    void onlyABoxThatWasEmptiedRemovesItsLine() {
        assertEquals(List.of("", "  &7Time left: {time}"),
                AdminConfigDialog.listToSave(LORE, List.of("", "", "  &7Time left: {time}")));
    }

    @Test
    void newLinesAreAddedOnceTheyHaveText() {
        assertEquals(List.of("&7Breaks 9 blocks", "", "  &7Time left: {time}", "&aNew"),
                AdminConfigDialog.listToSave(LORE, List.of("&7Breaks 9 blocks", "", "  &7Time left: {time}", "", " &aNew ")));
    }
}
