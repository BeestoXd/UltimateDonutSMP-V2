package com.bx.ultimateDonutSmp2.admin;

import org.yaml.snakeyaml.nodes.NodeId;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.resolver.Resolver;

import java.util.List;
import java.util.Locale;

/**
 * Reads and writes a single yaml scalar the way the bundled configs already spell them.
 */
public final class AdminConfigValues {

    public enum Kind {
        STRING,
        BOOLEAN,
        INTEGER,
        DECIMAL,
        NULL,
        BLOCK
    }

    /** A value without quotes, and what it is to Bukkit. */
    public record Decoded(Kind kind, String raw) {
    }

    /** Settings with one of these in the name can have a decimal, also when the file has a whole number. */
    private static final List<String> DECIMAL_NAMES = List.of(
            "PRICE", "PERCENT", "FEE", "TAX", "BUDGET", "BALANCE", "MULTIPLIER", "CHANCE", "RADIUS");

    private AdminConfigValues() {
    }

    /** @param value a yaml value without quotes around it */
    public static Decoded decode(String value) {
        String trimmed = value == null ? "" : value.trim();
        Tag tag = new Resolver().resolve(NodeId.scalar, trimmed, true);
        if (tag.equals(Tag.NULL)) {
            return new Decoded(Kind.NULL, "");
        }
        if (tag.equals(Tag.BOOL)) {
            String lower = trimmed.toLowerCase(Locale.ROOT);
            return new Decoded(Kind.BOOLEAN, String.valueOf(List.of("true", "yes", "on").contains(lower)));
        }
        if (tag.equals(Tag.INT) && trimmed.matches("-?(0|[1-9]\\d*)")) {
            return new Decoded(Kind.INTEGER, trimmed);
        }
        if (tag.equals(Tag.FLOAT) && trimmed.matches("-?\\d+\\.\\d+")) {
            return new Decoded(Kind.DECIMAL, trimmed);
        }
        return new Decoded(Kind.STRING, trimmed);
    }

    /**
     * Formats a value an operator typed. The kind is the value already in the file, so a title
     * stays text even when it looks like a number.
     *
     * @param key the name of the setting, null for an entry of a list
     */
    public static String format(String key, Kind kind, String typed, boolean originallyQuoted)
            throws AdminConfigEditException {
        String text = typed == null ? "" : typed;
        return switch (kind) {
            case BOOLEAN -> formatBoolean(text);
            case INTEGER -> formatInteger(text, key != null && DECIMAL_NAMES.stream().anyMatch(
                    key.toUpperCase(Locale.ROOT)::contains));
            case DECIMAL -> formatDecimal(text);
            case NULL -> formatNull(text);
            case STRING, BLOCK -> formatString(text, originallyQuoted);
        };
    }

    public static String formatListItem(Kind kind, String typed, boolean originallyQuoted) throws AdminConfigEditException {
        return format(null, kind == Kind.NULL ? Kind.STRING : kind, typed, originallyQuoted || kind == Kind.STRING);
    }

    private static String formatBoolean(String text) throws AdminConfigEditException {
        String trimmed = text.trim().toLowerCase(Locale.ROOT);
        if (trimmed.equals("true") || trimmed.equals("false")) {
            return trimmed;
        }
        throw new AdminConfigEditException("Enter true or false.");
    }

    private static String formatInteger(String text, boolean decimalAllowed) throws AdminConfigEditException {
        try {
            // Not the typed text: yaml reads 010 as 8.
            return Long.toString(Long.parseLong(text.trim()));
        } catch (NumberFormatException exception) {
            if (decimalAllowed) {
                return formatDecimal(text);
            }
            throw new AdminConfigEditException("Enter a whole number.");
        }
    }

    private static String formatDecimal(String text) throws AdminConfigEditException {
        String trimmed = text.trim();
        if (!trimmed.matches("[-+]?(\\d+(\\.\\d*)?|\\.\\d+)")) {
            throw new AdminConfigEditException("Enter a decimal number.");
        }
        java.math.BigDecimal value = new java.math.BigDecimal(trimmed.endsWith(".") ? trimmed + "0" : trimmed);
        return (value.scale() < 1 ? value.setScale(1) : value).toPlainString();
    }

    private static String formatNull(String text) throws AdminConfigEditException {
        String trimmed = text.trim();
        if (trimmed.isEmpty() || trimmed.equalsIgnoreCase("null")) {
            return "null";
        }
        return formatString(trimmed, true);
    }

    private static String formatString(String text, boolean originallyQuoted) {
        return !originallyQuoted && isPlain(text) ? text : quote(text);
    }

    static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r\n", "\\n").replace("\n", "\\n").replace("\r", "\\n").replace("\t", "\\t") + "\"";
    }

    /** Whether yaml reads the text as text when it stands there without quotes. */
    private static boolean isPlain(String text) {
        return text.matches("[A-Za-z0-9_/][A-Za-z0-9_./+;*-]*")
                && new Resolver().resolve(NodeId.scalar, text, true).equals(Tag.STR);
    }
}
