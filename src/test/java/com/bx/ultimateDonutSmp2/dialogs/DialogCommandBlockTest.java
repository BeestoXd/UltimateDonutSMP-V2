package com.bx.ultimateDonutSmp2.dialogs;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every button on the pause screen has to stand for a command, or freeze, FFA and the other command
 * blocks don't stop it (#405).
 */
class DialogCommandBlockTest {

    private static final Set<String> RUN_THEIR_OWN_COMMAND = Set.of(
            DialogActions.CLOSE, DialogActions.HOME_TEAM, DialogActions.RUN_COMMAND, DialogActions.MAIN_COMMAND);

    @Test
    void everyButtonStandsForACommandThatExists() throws Exception {
        YamlConfiguration plugin = YamlConfiguration.loadConfiguration(
                Path.of("src/main/resources/plugin.yml").toFile());
        Set<String> commands = plugin.getConfigurationSection("commands").getKeys(false);

        for (Field field : DialogActions.class.getDeclaredFields()) {
            if (field.getType() != String.class || !Modifier.isPublic(field.getModifiers())
                    || field.getName().equals("NAMESPACE")) {
                continue;
            }
            String action = (String) field.get(null);
            String command = DialogActions.commandOf(action);
            if (RUN_THEIR_OWN_COMMAND.contains(action)) {
                assertNull(command, field.getName());
            } else {
                assertTrue(commands.contains(command), field.getName() + " stands for /" + command);
            }
        }
    }

    @Test
    void teleportsAndNewHomesAreTheirOwnCommands() {
        assertEquals("home", DialogActions.commandOf("teleport_home_3"));
        assertEquals("sethome", DialogActions.commandOf("execute_create_home"));
        assertEquals("homes", DialogActions.commandOf("manage_home_0"));
        assertEquals("tpahere", DialogActions.commandOf("tpa_here_00000000-0000-0000-0000-000000000001"));
        assertEquals("tpa", DialogActions.commandOf("execute_tpa_request"));
        assertEquals("rtp", DialogActions.commandOf("rtp"));
        assertEquals("rtp", DialogActions.commandOf("rtp_world_overworld"));
        assertEquals("rtpq", DialogActions.commandOf("rtp_queue_accept"));
        assertEquals("pay", DialogActions.commandOf("pay_execute_250"));
    }

    @Test
    void anUnknownButtonCountsAsTheMenu() {
        assertEquals("menu", DialogActions.commandOf("something_new"));
        assertNull(DialogActions.commandOf(null));
    }
}
