package com.bx.ultimateDonutSmp2.migration;

import com.bx.ultimateDonutSmp2.utils.YamlLines;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a server that is updated gets for a setting its files don't have yet.
 *
 * <p>Usually that is the value in the shipped file. Where that would switch something on or take
 * money from players, {@code updated-server-defaults.yml} has the value that keeps the server as it
 * was. Files that are created from scratch are copied as they are, so new servers never see it.</p>
 */
public final class UpdatedServerDefaults {

    private static final String RESOURCE = "/updated-server-defaults.yml";

    /** What is written behind each key, by file and path: {@code config.yml.SHARDS.SOMETHING}. */
    private final Map<String, String> values = new LinkedHashMap<>();

    UpdatedServerDefaults(List<String> lines) {
        for (YamlLines.Node node : YamlLines.nodes(lines)) {
            if (!node.sectionSyntax()) {
                values.put(node.path(), YamlLines.value(lines.get(node.lineIndex())));
            }
        }
    }

    /** The list shipped in the jar. */
    public static UpdatedServerDefaults bundled() {
        return Bundled.LIST;
    }

    Map<String, String> values() {
        return values;
    }

    /** The shipped lines of a file, with the values for an updated server. */
    public List<String> applyTo(String file, List<String> bundledLines) {
        String prefix = file + ".";
        if (values.keySet().stream().noneMatch(path -> path.startsWith(prefix))) {
            return bundledLines;
        }
        List<String> lines = new ArrayList<>(bundledLines);
        for (YamlLines.Node node : YamlLines.index(bundledLines).values()) {
            String value = values.get(prefix + node.path());
            if (value != null && !node.sectionSyntax() && !node.blockScalar()) {
                lines.set(node.lineIndex(), YamlLines.withValue(lines.get(node.lineIndex()), value));
            }
        }
        return lines;
    }

    private static final class Bundled {
        private static final UpdatedServerDefaults LIST = load();

        private static UpdatedServerDefaults load() {
            try (InputStream input = UpdatedServerDefaults.class.getResourceAsStream(RESOURCE)) {
                if (input == null) {
                    throw new IllegalStateException("Missing " + RESOURCE + " in the plugin jar");
                }
                return new UpdatedServerDefaults(
                        new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8)).lines().toList());
            } catch (IOException e) {
                throw new IllegalStateException("Could not read " + RESOURCE, e);
            }
        }
    }
}
