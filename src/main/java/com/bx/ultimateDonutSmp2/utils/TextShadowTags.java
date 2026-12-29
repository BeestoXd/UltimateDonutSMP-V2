package com.bx.ultimateDonutSmp2.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;

import java.awt.Color;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses MiniMessage text-shadow tags ({@code <shadow:#000000FF>}, {@code <shadow:black:0.8>},
 * {@code </shadow>}, {@code <!shadow>}, {@code <shadow:false>}) and carries them through the
 * plugin's legacy colour pipeline to Adventure and BungeeCord components.
 */
public final class TextShadowTags {

    /** Unicode noncharacters reserved for encoded shadow markers; never used by resource packs. */
    public static final char OPEN = '\uFDD2';
    public static final char CLOSE = '\uFDD3';

    private static final float DEFAULT_ALPHA = 0.25f;
    private static final int MAX_TAG_LENGTH = 64;
    private static final char SECTION_CHAR = '\u00A7';

    private static final Pattern MARK = Pattern.compile(OPEN + "([SNPR])([0-9A-F]{0,8})" + CLOSE);

    private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private static final Map<String, Integer> NAMED_RGB = Map.ofEntries(
            Map.entry("black", 0x000000),
            Map.entry("dark_blue", 0x0000AA),
            Map.entry("dark_green", 0x00AA00),
            Map.entry("dark_aqua", 0x00AAAA),
            Map.entry("dark_red", 0xAA0000),
            Map.entry("dark_purple", 0xAA00AA),
            Map.entry("gold", 0xFFAA00),
            Map.entry("gray", 0xAAAAAA),
            Map.entry("grey", 0xAAAAAA),
            Map.entry("dark_gray", 0x555555),
            Map.entry("dark_grey", 0x555555),
            Map.entry("blue", 0x5555FF),
            Map.entry("green", 0x55FF55),
            Map.entry("aqua", 0x55FFFF),
            Map.entry("red", 0xFF5555),
            Map.entry("light_purple", 0xFF55FF),
            Map.entry("yellow", 0xFFFF55),
            Map.entry("white", 0xFFFFFF)
    );

    private static final Method BUNGEE_SET_SHADOW = findBungeeShadowMethod();

    private TextShadowTags() {
    }

    private static Method findBungeeShadowMethod() {
        try {
            return BaseComponent.class.getMethod("setShadowColor", Color.class);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    /** Fast check for raw shadow tags in an uncolorized string. */
    public static boolean hasShadowTags(String text) {
        if (text == null || text.indexOf('<') < 0) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("<shadow:")
                || lower.contains("</shadow>")
                || lower.contains("<!shadow>");
    }

    /** Fast check for encoded shadow tokens in a colorized string. */
    public static boolean hasShadowTokens(String text) {
        return text != null && text.indexOf(OPEN) >= 0;
    }

    /**
     * Returns whether the content inside angle brackets (without {@code <} and {@code >}) is a
     * valid shadow tag that {@link TextShadowTags} understands.
     */
    public static boolean isRecognisedShadowTag(String rawInsideAngles) {
        if (rawInsideAngles == null || rawInsideAngles.isEmpty()) {
            return false;
        }
        String trimmed = rawInsideAngles.trim();
        if (trimmed.equalsIgnoreCase("/shadow") || trimmed.equalsIgnoreCase("!shadow")) {
            return true;
        }
        int colon = trimmed.indexOf(':');
        if (colon < 0) {
            return false;
        }
        String name = trimmed.substring(0, colon);
        if (!name.equalsIgnoreCase("shadow")) {
            return false;
        }
        String argument = trimmed.substring(colon + 1);
        return argument.equalsIgnoreCase("false") || parseShadowArgb(argument) != null;
    }

    /**
     * Encodes shadow tags into internal noncharacter markers before {@link ColorUtils} translates
     * legacy codes and MiniMessage colours. Explicit {@code <reset>} tags also get a shadow-reset
     * marker so internal {@code &r} resets emitted by closing colour/decoration tags keep any
     * enclosing shadow intact.
     */
    public static String encode(String raw) {
        if (raw == null || raw.indexOf('<') < 0) {
            return raw;
        }
        if (!hasShadowTags(raw)) {
            return raw;
        }

        StringBuilder out = new StringBuilder(raw.length() + 16);
        int len = raw.length();
        int i = 0;
        while (i < len) {
            char c = raw.charAt(i);
            if (c != '<') {
                out.append(c);
                i++;
                continue;
            }
            int close = raw.indexOf('>', i + 1);
            if (close < 0 || close - i > MAX_TAG_LENGTH) {
                out.append(c);
                i++;
                continue;
            }
            String inside = raw.substring(i + 1, close);
            if (inside.equalsIgnoreCase("reset")) {
                out.append(OPEN).append('R').append(CLOSE).append(raw, i, close + 1);
                i = close + 1;
                continue;
            }
            String token = encodeSingleTag(inside);
            if (token != null) {
                out.append(token);
                i = close + 1;
                continue;
            }
            out.append(raw, i, close + 1);
            i = close + 1;
        }
        return out.toString();
    }

    private static String encodeSingleTag(String rawInsideAngles) {
        String trimmed = rawInsideAngles.trim();
        if (trimmed.equalsIgnoreCase("/shadow")) {
            return OPEN + "P" + CLOSE;
        }
        if (trimmed.equalsIgnoreCase("!shadow")) {
            return OPEN + "N" + CLOSE;
        }
        int colon = trimmed.indexOf(':');
        if (colon < 0) {
            return null;
        }
        if (!trimmed.substring(0, colon).equalsIgnoreCase("shadow")) {
            return null;
        }
        String arg = trimmed.substring(colon + 1);
        if (arg.equalsIgnoreCase("false")) {
            return OPEN + "N" + CLOSE;
        }
        Integer argb = parseShadowArgb(arg);
        if (argb == null) {
            return null;
        }
        return OPEN + "S" + String.format(Locale.ROOT, "%08X", argb) + CLOSE;
    }

    /**
     * Parses a MiniMessage shadow argument into an ARGB integer:
     * {@code #RRGGBBAA}, {@code #RRGGBB}, {@code #RRGGBB:alpha}, {@code named}, or
     * {@code named:alpha}.
     */
    static Integer parseShadowArgb(String argument) {
        if (argument == null || argument.isBlank()) {
            return null;
        }
        String trimmed = argument.trim();
        int colon = trimmed.indexOf(':');
        String colorPart = (colon < 0 ? trimmed : trimmed.substring(0, colon)).trim();
        String alphaPart = colon < 0 ? null : trimmed.substring(colon + 1).trim();

        if (alphaPart == null && colorPart.startsWith("#") && colorPart.length() == 9) {
            String hex = colorPart.substring(1);
            if (!isHex(hex)) {
                return null;
            }
            int r = Integer.parseInt(hex.substring(0, 2), 16);
            int g = Integer.parseInt(hex.substring(2, 4), 16);
            int b = Integer.parseInt(hex.substring(4, 6), 16);
            int a = Integer.parseInt(hex.substring(6, 8), 16);
            return (a << 24) | (r << 16) | (g << 8) | b;
        }

        Integer rgb = parseRgb(colorPart);
        if (rgb == null) {
            return null;
        }

        float alpha = DEFAULT_ALPHA;
        if (alphaPart != null) {
            if (alphaPart.isEmpty()) {
                return null;
            }
            try {
                double parsed = Double.parseDouble(alphaPart);
                if (!Double.isFinite(parsed) || parsed < 0.0D || parsed > 1.0D) {
                    return null;
                }
                alpha = (float) parsed;
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        int a = Math.max(0, Math.min(255, (int) (alpha * 0xFF)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private static Integer parseRgb(String colorPart) {
        if (colorPart.startsWith("#") && colorPart.length() == 7) {
            String hex = colorPart.substring(1);
            if (!isHex(hex)) {
                return null;
            }
            return Integer.parseInt(hex, 16);
        }
        return NAMED_RGB.get(colorPart.toLowerCase(Locale.ROOT));
    }

    private static boolean isHex(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean digit = (c >= '0' && c <= '9')
                    || (c >= 'a' && c <= 'f')
                    || (c >= 'A' && c <= 'F');
            if (!digit) {
                return false;
            }
        }
        return !value.isEmpty();
    }

    /** Removes any encoded shadow markers from a string. */
    public static String stripTokens(String text) {
        if (text == null || text.indexOf(OPEN) < 0) {
            return text;
        }
        return MARK.matcher(text).replaceAll("");
    }

    /**
     * Deserializes a legacy-coloured ({@code §}) string that may contain encoded shadow markers
     * into an Adventure {@link Component}.
     */
    public static Component deserialize(String colored) {
        if (colored == null || colored.isEmpty()) {
            return Component.empty();
        }
        if (!hasShadowTokens(colored)) {
            return LEGACY_SERIALIZER.deserialize(colored);
        }

        Matcher matcher = MARK.matcher(colored);
        if (!matcher.find()) {
            return LEGACY_SERIALIZER.deserialize(colored);
        }

        Component result = Component.empty();
        Deque<ShadowColor> stack = new ArrayDeque<>();
        String activeFormatting = "";
        int lastIndex = 0;

        do {
            int start = matcher.start();
            int end = matcher.end();
            if (start > lastIndex) {
                String segment = colored.substring(lastIndex, start);
                result = appendAdventureSegment(result, segment, activeFormatting, stack.peek());
                activeFormatting = extractTrailingFormatting(segment, activeFormatting);
            }

            applyToken(stack, matcher.group(1).charAt(0), matcher.group(2));
            lastIndex = end;
        } while (matcher.find());

        if (lastIndex < colored.length()) {
            String remainder = colored.substring(lastIndex);
            result = appendAdventureSegment(result, remainder, activeFormatting, stack.peek());
        }

        return result;
    }

    private static Component appendAdventureSegment(
            Component base,
            String segment,
            String activeFormatting,
            ShadowColor shadow
    ) {
        if (segment.isEmpty()) {
            return base;
        }
        String input = (!activeFormatting.isEmpty() && !startsWithColorReset(segment))
                ? activeFormatting + segment
                : segment;
        Component part = LEGACY_SERIALIZER.deserialize(input);
        if (shadow != null) {
            part = applyShadow(part, shadow);
        }
        return base.append(part);
    }

    /** Applies a shadow colour across a component tree wherever no inner shadow is already set. */
    public static Component applyShadow(Component component, ShadowColor shadow) {
        if (component == null || shadow == null) {
            return component;
        }
        List<Component> children = component.children();
        if (children.isEmpty()) {
            return component.shadowColorIfAbsent(shadow);
        }
        List<Component> updated = new ArrayList<>(children.size());
        for (Component child : children) {
            updated.add(applyShadow(child, shadow));
        }
        return component.shadowColorIfAbsent(shadow).children(updated);
    }

    /**
     * Converts a legacy-coloured string that may contain encoded shadow markers into BungeeCord
     * {@link BaseComponent}s with {@code shadowColor} applied where supported.
     */
    public static BaseComponent[] toBaseComponents(String colored) {
        if (colored == null || colored.isEmpty()) {
            return new BaseComponent[0];
        }
        if (!hasShadowTokens(colored)) {
            return TextComponent.fromLegacyText(colored);
        }

        Matcher matcher = MARK.matcher(colored);
        if (!matcher.find()) {
            return TextComponent.fromLegacyText(colored);
        }

        List<BaseComponent> out = new ArrayList<>();
        Deque<ShadowColor> stack = new ArrayDeque<>();
        String activeFormatting = "";
        int lastIndex = 0;

        do {
            int start = matcher.start();
            int end = matcher.end();
            if (start > lastIndex) {
                String segment = colored.substring(lastIndex, start);
                appendBungeeSegment(out, segment, activeFormatting, stack.peek());
                activeFormatting = extractTrailingFormatting(segment, activeFormatting);
            }

            applyToken(stack, matcher.group(1).charAt(0), matcher.group(2));
            lastIndex = end;
        } while (matcher.find());

        if (lastIndex < colored.length()) {
            appendBungeeSegment(out, colored.substring(lastIndex), activeFormatting, stack.peek());
        }

        return out.toArray(BaseComponent[]::new);
    }

    private static void appendBungeeSegment(
            List<BaseComponent> out,
            String segment,
            String activeFormatting,
            ShadowColor shadow
    ) {
        if (segment.isEmpty()) {
            return;
        }
        String input = (!activeFormatting.isEmpty() && !startsWithColorReset(segment))
                ? activeFormatting + segment
                : segment;
        BaseComponent[] parts = TextComponent.fromLegacyText(input);
        Color awtShadow = toAwtColor(shadow);
        for (BaseComponent part : parts) {
            if (awtShadow != null) {
                applyBungeeShadow(part, awtShadow);
            }
            out.add(part);
        }
    }

    private static Color toAwtColor(ShadowColor shadow) {
        if (shadow == null) {
            return null;
        }
        return new Color(shadow.red(), shadow.green(), shadow.blue(), shadow.alpha());
    }

    private static void applyBungeeShadow(BaseComponent component, Color color) {
        if (BUNGEE_SET_SHADOW == null || component == null) {
            return;
        }
        try {
            BUNGEE_SET_SHADOW.invoke(component, color);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
        List<BaseComponent> extra = component.getExtra();
        if (extra != null) {
            for (BaseComponent child : extra) {
                applyBungeeShadow(child, color);
            }
        }
    }

    private static void applyToken(Deque<ShadowColor> stack, char kind, String data) {
        switch (kind) {
            case 'S' -> {
                if (data != null && data.length() == 8 && isHex(data)) {
                    int argb = (int) Long.parseLong(data, 16);
                    stack.push(ShadowColor.shadowColor(argb));
                }
            }
            case 'N' -> stack.push(ShadowColor.none());
            case 'P' -> {
                if (!stack.isEmpty()) {
                    stack.pop();
                }
            }
            case 'R' -> stack.clear();
            default -> {
            }
        }
    }

    private static boolean startsWithColorReset(String segment) {
        if (segment.length() < 2 || segment.charAt(0) != SECTION_CHAR) {
            return false;
        }
        char code = Character.toLowerCase(segment.charAt(1));
        return code == 'x' || code == 'r' || "0123456789abcdef".indexOf(code) >= 0;
    }

    static String extractTrailingFormatting(String text, String initial) {
        String activeColor = "";
        StringBuilder activeFormats = new StringBuilder();

        if (initial != null && !initial.isEmpty()) {
            int idx = 0;
            while (idx < initial.length()) {
                if (initial.charAt(idx) == SECTION_CHAR && idx + 1 < initial.length()) {
                    int hexLen = legacyHexLength(initial, idx);
                    if (hexLen > 0) {
                        activeColor = initial.substring(idx, idx + hexLen);
                        activeFormats.setLength(0);
                        idx += hexLen;
                        continue;
                    }
                    char code = Character.toLowerCase(initial.charAt(idx + 1));
                    if (code == 'r') {
                        activeColor = "";
                        activeFormats.setLength(0);
                    } else if ("0123456789abcdef".indexOf(code) >= 0) {
                        activeColor = initial.substring(idx, idx + 2);
                        activeFormats.setLength(0);
                    } else if ("klmno".indexOf(code) >= 0) {
                        String marker = initial.substring(idx, idx + 2);
                        if (activeFormats.indexOf(marker) < 0) {
                            activeFormats.append(marker);
                        }
                    }
                    idx += 2;
                    continue;
                }
                idx++;
            }
        }

        int index = 0;
        while (index < text.length()) {
            if (text.charAt(index) == SECTION_CHAR && index + 1 < text.length()) {
                int hexLen = legacyHexLength(text, index);
                if (hexLen > 0) {
                    activeColor = text.substring(index, index + hexLen);
                    activeFormats.setLength(0);
                    index += hexLen;
                    continue;
                }
                char code = Character.toLowerCase(text.charAt(index + 1));
                if (code == 'r') {
                    activeColor = "";
                    activeFormats.setLength(0);
                } else if ("0123456789abcdef".indexOf(code) >= 0) {
                    activeColor = text.substring(index, index + 2);
                    activeFormats.setLength(0);
                } else if ("klmno".indexOf(code) >= 0) {
                    String marker = text.substring(index, index + 2);
                    if (activeFormats.indexOf(marker) < 0) {
                        activeFormats.append(marker);
                    }
                }
                index += 2;
                continue;
            }
            index++;
        }
        return activeColor + activeFormats;
    }

    private static int legacyHexLength(String text, int start) {
        if (start + 14 > text.length()) {
            return 0;
        }
        char marker = text.charAt(start);
        if (Character.toLowerCase(text.charAt(start + 1)) != 'x') {
            return 0;
        }
        for (int i = 0; i < 6; i++) {
            if (text.charAt(start + 2 + i * 2) != marker
                    || Character.digit(text.charAt(start + 3 + i * 2), 16) < 0) {
                return 0;
            }
        }
        return 14;
    }
}
