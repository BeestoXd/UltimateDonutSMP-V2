package com.bx.ultimateDonutSmp2.dialogs;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The dialog screens as chests, for Spigot and servers without dialogs (#448). */
class ChestDialogMenuTest {

    @Test
    void everyButtonHasASlotOfItsOwnBetweenTheTopAndTheBottomRow() {
        for (int buttons = 0; buttons <= 28; buttons++) {
            int size = ChestDialogMenu.sizeFor(buttons);
            Set<Integer> slots = new HashSet<>();
            for (int index = 0; index < buttons; index++) {
                int slot = ChestDialogMenu.slotOf(index, buttons);
                assertTrue(slot >= 9 && slot < size - 9, buttons + " buttons, slot " + slot);
                assertTrue(slots.add(slot), buttons + " buttons share slot " + slot);
            }
        }
    }

    @Test
    void aFullPageIsADoubleChest() {
        assertEquals(27, ChestDialogMenu.sizeFor(0));
        assertEquals(27, ChestDialogMenu.sizeFor(7));
        assertEquals(36, ChestDialogMenu.sizeFor(8));
        assertEquals(54, ChestDialogMenu.sizeFor(28));
        assertEquals(54, ChestDialogMenu.sizeFor(90));
    }

    @Test
    void theLongestMatchingActionDecidesTheIcon() {
        List<String> keys = List.of("tpa", "tpa_to", "homes", "friends_filter");
        assertEquals("tpa_to", ChestDialogMenu.iconKey(keys, "tpa_to_Steve"));
        assertEquals("tpa", ChestDialogMenu.iconKey(keys, "tpa_add_prompt"));
        assertEquals("tpa", ChestDialogMenu.iconKey(keys, "tpa"));
        assertNull(ChestDialogMenu.iconKey(keys, "tpauto"));
        assertNull(ChestDialogMenu.iconKey(keys, "friends"));
    }

    @Test
    void theShippedIconsAreItemsForActionsThatExist() throws Exception {
        YamlConfiguration menus = new YamlConfiguration();
        menus.load(Path.of("src/main/resources/menus.yml").toFile());
        ConfigurationSection icons = menus.getConfigurationSection("DIALOG-CHEST.ICONS");
        assertNotNull(icons);

        // Names that screens ask for, see DialogFactory.Screen#icon(String), a command of the teleport
        // screen, and one that was in the main menu before.
        Set<String> known = new HashSet<>(Set.of("toggle_on", "toggle_off", "accept", "decline", "rtp", "shop"));
        for (var field : DialogActions.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == String.class) {
                field.setAccessible(true);
                known.add((String) field.get(null));
            }
        }
        YamlConfiguration dialog = new YamlConfiguration();
        dialog.load(Path.of("src/main/resources/dialog.yml").toFile());
        for (String key : icons.getKeys(false)) {
            assertNotNull(Material.matchMaterial(icons.getString(key, "")), key);
            assertTrue(known.stream().anyMatch(action -> action.equals(key) || action.equals(key + "_"))
                            || commandsOf(dialog).contains(key),
                    key + " is neither an action nor a command of the main menu");
        }
    }

    private static List<String> commandsOf(YamlConfiguration dialog) {
        return Arrays.stream(dialog.saveToString().split("\n"))
                .map(String::trim)
                .filter(line -> line.startsWith("COMMAND:"))
                .map(line -> line.substring("COMMAND:".length()).replace("'", "").replace("\"", "").trim())
                .map(command -> command.startsWith("/") ? command.substring(1) : command)
                .toList();
    }
}
