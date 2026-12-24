package com.bx.ultimateDonutSmp2.migration;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormerDefaultTextsTest {

    private static final String LABEL = "CONFIG.NETWORK.MAINTENANCE.SERVER_LIST.VERSION_LABEL";

    @Test
    void knowsAnEarlierDefaultAtItsOwnPathOnly() {
        FormerDefaultTexts texts = FormerDefaultTexts.bundled();

        assertTrue(texts.contains(LABEL, "&cMaintenance"));
        assertFalse(texts.contains(LABEL, "&cmaintenance"), "an edit as small as a capital letter is the owner's");
        assertFalse(texts.contains("MENUS.CHECKOUT-MENU.TITLE", "&cMaintenance"));
        assertFalse(texts.contains(LABEL, null));
    }

    @Test
    void comparesAListAsAWhole() {
        String path = "MENUS.EXAMPLE.LORE";
        FormerDefaultTexts texts = new FormerDefaultTexts(
                List.of(FormerDefaultTexts.checksum(path, List.of("first line", "second line"))));

        assertTrue(texts.contains(path, List.of("first line", "second line")));
        assertFalse(texts.contains(path, List.of("second line", "first line")));
        assertFalse(texts.contains(path, List.of("first line")));
    }

    /**
     * A current default on the list would mean that its old wording was never replaced, or that a
     * rewrite was undone without taking the checksum out again.
     */
    @Test
    void listsNoneOfTheCurrentDefaults() {
        FormerDefaultTexts texts = FormerDefaultTexts.bundled();
        YamlConfiguration english = YamlConfiguration.loadConfiguration(
                new File("src/main/resources/languages/en_US.yml"));

        List<String> current = english.getKeys(true).stream()
                .filter(path -> !english.isConfigurationSection(path))
                .filter(path -> texts.contains(path, english.get(path)))
                .toList();

        assertEquals(List.of(), current);
        assertTrue(texts.size() > 0, "the list is empty");
    }
}
