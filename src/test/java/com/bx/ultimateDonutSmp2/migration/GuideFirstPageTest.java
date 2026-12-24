package com.bx.ultimateDonutSmp2.migration;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuideFirstPageTest {

    private static final Path MENUS = Path.of("src/main/resources/menus.yml");

    private YamlConfiguration bundled;
    private List<String> lines;

    @BeforeEach
    void buildAMenusFileFromBeforeTheChange() throws Exception {
        bundled = YamlConfiguration.loadConfiguration(MENUS.toFile());
        lines = new ArrayList<>(Files.readAllLines(MENUS));

        // The shipped file used to have page 1 at the top as well, without the commands.
        int page = lines.indexOf("    '1':");
        int next = lines.indexOf("    '2':");
        List<String> top = lines.subList(page + 1, next).stream()
                .filter(line -> !line.strip().startsWith("COMMAND:"))
                .map(line -> line.substring(4))
                .toList();
        lines.addAll(lines.indexOf("GUIDE-MENU:") + 2, top);
    }

    @Test
    void theShippedFileHasTheFirstPageOnce() throws Exception {
        List<String> shipped = new ArrayList<>(Files.readAllLines(MENUS));

        assertFalse(GuideFirstPage.tidy(shipped, bundled, bundled));
        assertEquals(Files.readAllLines(MENUS), shipped);
    }

    @Test
    void aFileNobodyChangedEndsUpLikeTheShippedOne() throws Exception {
        assertTrue(tidy());

        assertEquals(Files.readAllLines(MENUS), lines);
    }

    @Test
    void changesAtTheTopMoveToPageOne() throws Exception {
        replace("  TITLE: '&8Server Guide'", "  TITLE: '&8Welcome'");
        replace("      NAME: '&#00A4FCYour Server'", "      NAME: '&eMy Server' # our name");
        replace("      SLOT: 12", "      SLOT: 3");

        assertTrue(tidy());

        ConfigurationSection guide = parsed().getConfigurationSection("GUIDE-MENU");
        ConfigurationSection first = guide.getConfigurationSection("PAGES.1");
        assertEquals("&8Welcome", first.getString("TITLE"));
        assertEquals("&eMy Server", first.getString("BUTTONS.SERVER.NAME"));
        assertEquals(3, first.getInt("BUTTONS.RULES.SLOT"));
        assertEquals("rules", first.getString("BUTTONS.RULES.COMMAND"), "the button has to keep its command");
        assertEquals(7, first.getConfigurationSection("BUTTONS").getKeys(false).size());
        assertNull(guide.get("BUTTONS"));
        assertNull(guide.get("TITLE"));
        assertEquals(bundled.getConfigurationSection("GUIDE-MENU.PAGES").getKeys(false),
                guide.getConfigurationSection("PAGES").getKeys(false));
        assertTrue(lines.contains("          NAME: '&eMy Server' # our name"), "comments belong to the owner");
    }

    @Test
    void aButtonAddedOrDeletedAtTheTopCounts() throws Exception {
        int rules = lines.indexOf("    RULES:");
        int leaderboards = lines.indexOf("    LEADERBOARDS:");
        lines.subList(rules, leaderboards).clear();
        lines.addAll(rules, List.of("    VOTE:", "      MATERIAL: PAPER", "      SLOT: 12", "      NAME: Vote"));

        assertTrue(tidy());

        ConfigurationSection buttons = parsed().getConfigurationSection("GUIDE-MENU.PAGES.1.BUTTONS");
        assertNull(buttons.get("RULES"));
        assertEquals("Vote", buttons.getString("VOTE.NAME"));
    }

    @Test
    void aPageOneThatWasChangedStaysAsItIs() throws Exception {
        replace("  TITLE: '&8Server Guide'", "  TITLE: '&8At the top'");
        replace("      TITLE: '&8Server Guide'", "      TITLE: '&8On the page'");

        assertTrue(tidy());

        assertEquals("&8On the page", parsed().getString("GUIDE-MENU.PAGES.1.TITLE"));
        assertNull(parsed().get("GUIDE-MENU.TITLE"));
    }

    @Test
    void withoutPagesTheBlockAtTheTopIsTheWholeMenu() throws Exception {
        int pages = lines.indexOf("  PAGES:");
        int next = lines.indexOf("RULE-PAGES-MENU:");
        int end = next > pages ? next : lines.size();
        lines.subList(pages, end).clear();

        assertTrue(tidy());

        ConfigurationSection menu = parsed().getConfigurationSection("GUIDE-MENU.PAGES");
        assertEquals(List.of("1"), List.copyOf(menu.getKeys(false)));
        assertEquals(7, menu.getConfigurationSection("1.BUTTONS").getKeys(false).size());
    }

    private boolean tidy() throws Exception {
        return GuideFirstPage.tidy(lines, parsed(), bundled);
    }

    private YamlConfiguration parsed() throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(String.join("\n", lines) + "\n");
        return configuration;
    }

    private void replace(String line, String replacement) {
        int menu = lines.indexOf("GUIDE-MENU:");
        int index = lines.subList(menu, lines.size()).indexOf(line);
        assertTrue(index >= 0, () -> "Missing line: " + line);
        lines.set(menu + index, replacement);
    }
}
