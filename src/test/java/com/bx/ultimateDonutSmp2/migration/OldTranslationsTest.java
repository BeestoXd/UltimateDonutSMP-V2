package com.bx.ultimateDonutSmp2.migration;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OldTranslationsTest {

    private static final List<String> ENGLISH = List.of(
            "META:",
            "  VERSION: 2",
            "MENU:",
            "  TITLE: Orders",
            "  LORE:",
            "  - Click to open",
            "  - your orders",
            "  BUTTON: Use /ah sell",
            "  CLOSE: Close",
            "  PAGES: Page one");

    private static final List<String> SHIPPED = List.of(
            "META:",
            "  VERSION: 2",
            "MENU:",
            "  TITLE: Bestellungen",
            "  LORE:",
            "  - Klicke für",
            "  - deine",
            "  - Bestellungen",
            "  BUTTON: Nimm /ah sell",
            "  CLOSE: Zu",
            "  PAGES: \"Seite\\n",
            "    eins\"");

    private static final FormerDefaultTexts FORMER = new FormerDefaultTexts(List.of(
            FormerDefaultTexts.checksum("MENU.BUTTON", "Nimm /ah verkaufe")));

    @Test
    void replacesWhatWasEnglishOrTranslatedBadlyAndKeepsTheOwnersTexts() {
        List<String> lines = new ArrayList<>(List.of(
                "META:",
                "    VERSION: 1",
                "MENU:",
                "    # what players see on top",
                "    TITLE: Orders",
                "    LORE:",
                "      - Click to open",
                "      - your orders",
                "    BUTTON: 'Nimm",
                "      /ah verkaufe'",
                "    CLOSE: Tschüss",
                "    PAGES: Page one",
                "    MINE: Orders"));

        assertEquals(5, replace(lines));

        assertEquals(List.of(
                "META:",
                "    VERSION: 2",
                "MENU:",
                "    # what players see on top",
                "    TITLE: Bestellungen",
                "    LORE:",
                "    - Klicke für",
                "    - deine",
                "    - Bestellungen",
                "    BUTTON: Nimm /ah sell",
                "    CLOSE: Tschüss",
                "    PAGES: \"Seite\\n",
                "      eins\"",
                "    MINE: Orders"), lines);
    }

    @Test
    void anOwnerCanPutTheEnglishTextBackAfterwards() {
        List<String> lines = new ArrayList<>(List.of("META:", "  VERSION: 2", "MENU:", "  TITLE: Orders"));

        assertEquals(0, replace(lines));
        assertEquals("  TITLE: Orders", lines.get(3));
    }

    private static int replace(List<String> lines) {
        return OldTranslations.replace(
                lines, yaml(lines), SHIPPED, yaml(SHIPPED), yaml(ENGLISH), FORMER);
    }

    private static YamlConfiguration yaml(List<String> lines) {
        return YamlConfiguration.loadConfiguration(new java.io.StringReader(String.join("\n", lines)));
    }
}
