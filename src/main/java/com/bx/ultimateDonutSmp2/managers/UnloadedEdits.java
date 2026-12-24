package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.Objects;

/**
 * Commands like {@code /setspawn} write a config file from memory. When its owner has edited the
 * file since it was read and not reloaded yet, only what the plugin changed goes into it.
 */
final class UnloadedEdits {

    /** Not a dot, because names like a permission contain dots. */
    private static final char SEPARATOR = '\u001f';

    private UnloadedEdits() {
    }

    /**
     * @param read   the settings as they were read from the file
     * @param now    the settings in memory, with the change of the plugin
     * @param onDisk the file as its owner left it
     * @return the text to write
     */
    static String merge(String read, String now, String onDisk) throws InvalidConfigurationException {
        YamlConfiguration before = parse(read);
        YamlConfiguration after = parse(now);
        YamlConfiguration merged = parse(onDisk);
        for (String path : after.getKeys(true)) {
            if (after.isConfigurationSection(path)) {
                if (!before.contains(path) && !merged.isConfigurationSection(path)) {
                    merged.createSection(path);
                }
            } else if (!Objects.equals(before.get(path), after.get(path))) {
                merged.set(path, after.get(path));
            }
        }
        for (String path : before.getKeys(true)) {
            if (!after.contains(path)) {
                merged.set(path, null);
            }
        }
        return merged.saveToString();
    }

    private static YamlConfiguration parse(String text) throws InvalidConfigurationException {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.options().pathSeparator(SEPARATOR);
        configuration.options().parseComments(true);
        configuration.loadFromString(text);
        return configuration;
    }
}
