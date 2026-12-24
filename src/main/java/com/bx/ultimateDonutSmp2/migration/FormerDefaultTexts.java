package com.bx.ultimateDonutSmp2.migration;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Recognises the default texts of earlier versions.
 *
 * <p>A config file keeps the wording it was created with. When the plugin later rewrites a default,
 * that old wording looks like something the server owner typed, and text an owner typed beats the
 * language files. This class tells the two apart. {@code former-default-texts.txt} holds checksums
 * only, so the old wording itself is not shipped.</p>
 */
public final class FormerDefaultTexts {

    private static final String RESOURCE = "/former-default-texts.txt";
    private static final int CHECKSUM_BYTES = 8;

    private final Set<String> checksums;

    FormerDefaultTexts(Collection<String> checksums) {
        this.checksums = Set.copyOf(checksums);
    }

    /** The list shipped in the jar. */
    public static FormerDefaultTexts bundled() {
        return Bundled.LIST;
    }

    /**
     * @param path path in the language files, for example {@code MENUS.CHECKOUT-MENU.TITLE}
     * @param text a text or a list of lines, as read from a config file
     * @return whether an earlier version shipped exactly this text at this path
     */
    public boolean contains(String path, Object text) {
        return checksums.contains(checksum(path, text));
    }

    int size() {
        return checksums.size();
    }

    static String checksum(String path, Object text) {
        String joined = text instanceof List<?> lines
                ? lines.stream().map(String::valueOf).collect(Collectors.joining("\n"))
                : String.valueOf(text);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((path + "\n" + joined).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, CHECKSUM_BYTES);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java runtime has SHA-256", e);
        }
    }

    private static final class Bundled {
        private static final FormerDefaultTexts LIST = load();

        private static FormerDefaultTexts load() {
            try (InputStream input = FormerDefaultTexts.class.getResourceAsStream(RESOURCE)) {
                if (input == null) {
                    throw new IllegalStateException("Missing " + RESOURCE + " in the plugin jar");
                }
                BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
                return new FormerDefaultTexts(reader.lines()
                        .map(String::trim)
                        .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                        .collect(Collectors.toSet()));
            } catch (IOException e) {
                throw new IllegalStateException("Could not read " + RESOURCE, e);
            }
        }
    }
}
