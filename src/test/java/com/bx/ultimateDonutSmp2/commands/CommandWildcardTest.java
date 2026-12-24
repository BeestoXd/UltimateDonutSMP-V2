package com.bx.ultimateDonutSmp2.commands;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code ultimatedonutsmp2.command.*} stands for every command, so a new command has to be added to it. */
class CommandWildcardTest {

    private static final String WILDCARD = "ultimatedonutsmp2.command.*";

    private static final YamlConfiguration PLUGIN = plugin();

    /** Permission nodes contain dots, so the file is read with another path separator. */
    private static YamlConfiguration plugin() {
        YamlConfiguration plugin = new YamlConfiguration();
        plugin.options().pathSeparator('/');
        try {
            plugin.load(new File("src/main/resources/plugin.yml"));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return plugin;
    }

    @Test
    void theWildcardGrantsEveryCommand() {
        Set<String> granted = grantedBy(WILDCARD);
        ConfigurationSection commands = PLUGIN.getConfigurationSection("commands");
        List<String> missing = commands.getKeys(false).stream()
                .filter(command -> !granted.contains(commands.getString(command + "/permission")))
                .toList();
        assertEquals(List.of(), missing, "commands that " + WILDCARD + " does not grant");
    }

    @Test
    void everyCommandNodeBelongsToTheWildcardAndIsDeclared() {
        Set<String> granted = grantedBy(WILDCARD);
        Set<String> declared = PLUGIN.getConfigurationSection("permissions").getKeys(false);
        assertEquals(List.of(), declared.stream()
                .filter(node -> node.startsWith("ultimatedonutsmp2.command.") && !granted.contains(node)).toList());
        assertEquals(List.of(), granted.stream().filter(node -> !declared.contains(node)).sorted().toList());
    }

    private static Set<String> grantedBy(String node) {
        Set<String> granted = new HashSet<>();
        Deque<String> open = new ArrayDeque<>(List.of(node));
        while (!open.isEmpty()) {
            String next = open.pop();
            ConfigurationSection children = granted.add(next)
                    ? PLUGIN.getConfigurationSection("permissions/" + next + "/children") : null;
            if (children != null) {
                children.getKeys(false).stream().filter(children::getBoolean).forEach(open::push);
            }
        }
        return granted;
    }
}
