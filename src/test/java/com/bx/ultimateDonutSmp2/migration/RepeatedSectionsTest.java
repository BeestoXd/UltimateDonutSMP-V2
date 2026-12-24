package com.bx.ultimateDonutSmp2.migration;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RepeatedSectionsTest {

    private static final List<String> BUNDLED = List.of(
            "# Sounds for payments",
            "PAY:",
            "  # Played for the sender",
            "  SUCCESS: levelup",
            "",
            "MENUS:",
            "  CLICK: click",
            "  LORE:",
            "  - one",
            "  - two");

    @Test
    void keepsOneOfTheCopiesAndDropsTheEmptySection() throws Exception {
        List<String> lines = new ArrayList<>(List.of("VERSION: 1", ""));
        for (int copy = 0; copy < 20; copy++) {
            lines.addAll(BUNDLED.subList(0, 5));
        }
        lines.addAll(List.of("PAY:", "MENUS:", "  CLICK: other"));

        assertEquals(20, remove(lines));

        assertEquals(List.of(
                "VERSION: 1", "", "# Sounds for payments", "PAY:", "  # Played for the sender",
                "  SUCCESS: levelup", "", "MENUS:", "  CLICK: other"), lines);
    }

    @Test
    void theCopyTheOwnerChangedIsTheOneThatStays() throws Exception {
        List<String> lines = new ArrayList<>(List.of(
                "PAY:", "  SUCCESS: levelup",
                "PAY:", "  SUCCESS: bell",
                "PAY:", "  SUCCESS: levelup",
                "PAY:"));

        assertEquals(3, remove(lines));

        assertEquals(List.of("PAY:", "  SUCCESS: bell"), lines);
    }

    @Test
    void anEmptyTextStaysEmpty() throws Exception {
        List<String> lines = new ArrayList<>(List.of(
                "MENUS:", "  CLICK: click", "  CLICK: click", "  CLICK:",
                "  LORE:", "  - one", "  - two", "  LORE:"));

        assertEquals(3, remove(lines));

        assertEquals(List.of("MENUS:", "  CLICK:", "  LORE:"), lines);
    }

    @Test
    void sectionsAnOwnerWroteTwiceAreLeftAlone() throws Exception {
        List<String> own = List.of("PAY:", "  SUCCESS: bell", "PAY:", "  SUCCESS: anvil", "OTHER: 1", "OTHER: 1");
        List<String> lines = new ArrayList<>(own);

        assertEquals(0, remove(lines));

        assertEquals(own, lines);
    }

    private static int remove(List<String> lines) throws Exception {
        YamlConfiguration bundled = new YamlConfiguration();
        bundled.loadFromString(String.join("\n", BUNDLED) + "\n");
        return RepeatedSections.remove(lines, BUNDLED, bundled);
    }
}
