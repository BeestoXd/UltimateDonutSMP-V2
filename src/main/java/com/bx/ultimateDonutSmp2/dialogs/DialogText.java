package com.bx.ultimateDonutSmp2.dialogs;

import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ShardIcon;
import com.bx.ultimateDonutSmp2.utils.TextShadowTags;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the legacy colour strings the rest of the plugin speaks into the Adventure components
 * the dialog API wants.
 *
 * <p>{@link ColorUtils} already resolves PlaceholderAPI, MiniMessage and {@code &#RRGGBB} down to
 * section-sign text, including the {@code §x§R§R§G§G§B§B} hex form, so the serializer here is
 * configured to read that form back.
 */
public final class DialogText {

    private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private static final Pattern OBJECT_TAG_PATTERN = Pattern.compile(
            "<(item|sprite|head):([a-zA-Z0-9_:/.-]+)>",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern OBJECT_OR_SHADOW_PATTERN = Pattern.compile(
            "<(item|sprite|head):([a-zA-Z0-9_:/.-]+)>|"
                    + TextShadowTags.OPEN + "([SNPR])([0-9A-F]{0,8})" + TextShadowTags.CLOSE
                    + "|" + ShardIcon.TAG,
            Pattern.CASE_INSENSITIVE
    );

    private DialogText() {
    }

    /** Colourises and converts a single line, resolving placeholders against the viewer. */
    public static Component of(String raw, Player viewer) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        String colorized = ColorUtils.colorizePreservingShadows(raw, viewer);
        boolean hasSprites = hasSpriteTag(colorized);
        boolean hasShadows = TextShadowTags.hasShadowTokens(colorized);
        if (!hasSprites && !hasShadows) {
            return upright(SERIALIZER.deserialize(colorized));
        }
        if (!hasSprites) {
            return upright(TextShadowTags.deserialize(colorized));
        }
        return upright(parseWithSprites(colorized));
    }

    /**
     * Dialog labels and item text default to italic. Colour codes split a line into children, and
     * a decoration on the parent alone does not reach those children, so the client still slants them.
     */
    public static Component upright(Component component) {
        if (component == null) {
            return Component.empty();
        }
        List<Component> children = new ArrayList<>();
        for (Component child : component.children()) {
            children.add(upright(child));
        }
        var style = component.style().decoration(TextDecoration.ITALIC, false);
        if (component instanceof net.kyori.adventure.text.TextComponent text) {
            return net.kyori.adventure.text.Component.text(text.content(), style).children(children);
        }
        return component.style(style).children(children);
    }

    /**
     * The same text for a Bedrock form. Bedrock has no icons in text, so Geyser would write out their
     * names, as in "[item/oak_sign@items] Chat" (#390).
     */
    public static Component withoutIcons(Component component) {
        return trimStart(rebuild(component, false));
    }

    /**
     * A button label for a Bedrock form: no icons and no colours. The buttons are light grey there, and
     * the white, grey and green labels made for Java's dark ones can't be read on them.
     */
    public static Component bedrockLabel(Component component) {
        return trimStart(rebuild(component, true));
    }

    private static Component rebuild(Component component, boolean dropColours) {
        if (component == null) {
            return Component.empty();
        }
        List<Component> children = new ArrayList<>();
        for (Component child : component.children()) {
            children.add(rebuild(child, dropColours));
        }
        Component self = isIcon(component) ? Component.empty() : component;
        if (dropColours) {
            self = self.color(null);
        }
        return self.children(children);
    }

    private static boolean isIcon(Component component) {
        return component instanceof ObjectComponent;
    }

    /** Drops the space that stood between an icon and its text. */
    private static Component trimStart(Component component) {
        if (!(component instanceof TextComponent text)) {
            return component;
        }
        String content = text.content().stripLeading();
        if (!content.isEmpty()) {
            return text.content(content);
        }
        List<Component> children = new ArrayList<>(component.children());
        for (int index = 0; index < children.size(); index++) {
            Component trimmed = trimStart(children.get(index));
            children.set(index, trimmed);
            if (!isBlankText(trimmed)) {
                break;
            }
        }
        return text.content("").children(children);
    }

    private static boolean isBlankText(Component component) {
        return component instanceof TextComponent text
                && text.content().isEmpty()
                && component.children().stream().allMatch(DialogText::isBlankText);
    }

    private static boolean hasSpriteTag(String text) {
        return text.indexOf('<') >= 0 && (
                text.contains("<item:") || text.contains("<sprite:") || text.contains("<head:")
                        || text.contains("<ITEM:") || text.contains("<SPRITE:") || text.contains("<HEAD:")
                        || ShardIcon.isIn(text)
        );
    }

    private static Component parseWithSprites(String colorized) {
        Matcher matcher = OBJECT_OR_SHADOW_PATTERN.matcher(colorized);
        if (!matcher.find()) {
            return TextShadowTags.deserialize(colorized);
        }

        Component result = Component.empty();
        Deque<ShadowColor> shadowStack = new ArrayDeque<>();
        int lastIndex = 0;
        String activeFormatting = "";

        do {
            int start = matcher.start();
            int end = matcher.end();

            if (start > lastIndex) {
                String segment = colorized.substring(lastIndex, start);
                result = appendSegment(result, segment, activeFormatting, shadowStack.peek());
                activeFormatting = extractTrailingFormatting(segment, activeFormatting);
            }

            if (matcher.group(1) != null) {
                String tagArg = matcher.group(2);
                Component sprite = "head".equalsIgnoreCase(matcher.group(1))
                        ? playerHead(tagArg)
                        : itemSprite(tagArg);
                if (sprite != null) {
                    result = result.append(sprite);
                }
            } else if (matcher.group(3) != null) {
                applyShadowToken(shadowStack, matcher.group(3).charAt(0), matcher.group(4));
            } else {
                result = result.append(ShardIcon.component());
            }

            lastIndex = end;
        } while (matcher.find());

        if (lastIndex < colorized.length()) {
            String remainder = colorized.substring(lastIndex);
            result = appendSegment(result, remainder, activeFormatting, shadowStack.peek());
        }

        return result;
    }

    private static Component appendSegment(
            Component base,
            String segment,
            String activeFormatting,
            ShadowColor shadow
    ) {
        if (segment.isEmpty()) {
            return base;
        }
        String input = (!activeFormatting.isEmpty()
                && !segment.startsWith(String.valueOf(LegacyComponentSerializer.SECTION_CHAR)))
                ? activeFormatting + segment
                : segment;
        Component part = SERIALIZER.deserialize(input);
        if (shadow != null) {
            part = TextShadowTags.applyShadow(part, shadow);
        }
        return base.append(part);
    }

    private static void applyShadowToken(Deque<ShadowColor> stack, char kind, String data) {
        switch (kind) {
            case 'S' -> {
                if (data != null && data.length() == 8) {
                    stack.push(ShadowColor.shadowColor((int) Long.parseLong(data, 16)));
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

    private static final Key ITEMS_ATLAS = Key.key("minecraft", "items");
    private static final Key BLOCKS_ATLAS = Key.key("minecraft", "blocks");
    private static final Key GUI_ATLAS = Key.key("minecraft", "gui");

    /** Builds an object component sprite for an item or sprite texture. */
    public static Component itemSprite(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            Key key = parseSpriteKey(raw);
            String path = key.value();
            Key atlas;
            if (path.startsWith("block/")) {
                atlas = BLOCKS_ATLAS;
            } else if (path.startsWith("gui/")) {
                atlas = GUI_ATLAS;
            } else {
                atlas = ITEMS_ATLAS;
            }
            return Component.object(ObjectContents.sprite(atlas, key));
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Builds a head drawn with an explicit skin texture, for the things no atlas holds.
     *
     * <p>A mob texture lays its face out where a player skin keeps one, so pointing a head at
     * {@code entity/creeper/creeper} draws a creeper face. The hat layer is left off because on a
     * mob texture that region belongs to some other body part and would paint over the face.
     */
    public static Component playerHead(String rawTexture) {
        if (rawTexture == null || rawTexture.isBlank()) {
            return null;
        }
        try {
            return Component.object(ObjectContents.playerHead()
                    .texture(parseTextureKey(rawTexture))
                    .hat(false)
                    .build());
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** A skin texture is a path under {@code textures/}, so it takes no {@code item/} prefix. */
    private static Key parseTextureKey(String raw) {
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        int colon = trimmed.indexOf(':');
        return colon >= 0
                ? Key.key(trimmed.substring(0, colon), trimmed.substring(colon + 1))
                : Key.key("minecraft", trimmed);
    }

    public static Key parseSpriteKey(String raw) {
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        String namespace = "minecraft";
        String path = trimmed;
        int colon = trimmed.indexOf(':');
        if (colon >= 0) {
            namespace = trimmed.substring(0, colon);
            path = trimmed.substring(colon + 1);
        }
        if (!path.startsWith("item/") && !path.startsWith("block/") && !path.startsWith("gui/")) {
            path = "item/" + path;
        }
        return Key.key(namespace, path);
    }

    private static String extractTrailingFormatting(String text, String initial) {
        String activeColor = "";
        StringBuilder activeFormats = new StringBuilder();

        if (initial != null && !initial.isEmpty()) {
            int idx = 0;
            while (idx < initial.length()) {
                if (initial.charAt(idx) == LegacyComponentSerializer.SECTION_CHAR && idx + 1 < initial.length()) {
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
                    } else if (code == 'k' || code == 'l' || code == 'm' || code == 'n' || code == 'o') {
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
            char current = text.charAt(index);
            if (current == LegacyComponentSerializer.SECTION_CHAR && index + 1 < text.length()) {
                int hexLength = legacyHexLength(text, index);
                if (hexLength > 0) {
                    activeColor = text.substring(index, index + hexLength);
                    activeFormats.setLength(0);
                    index += hexLength;
                    continue;
                }
                char code = Character.toLowerCase(text.charAt(index + 1));
                if (code == 'r') {
                    activeColor = "";
                    activeFormats.setLength(0);
                } else if ("0123456789abcdef".indexOf(code) >= 0) {
                    activeColor = text.substring(index, index + 2);
                    activeFormats.setLength(0);
                } else if (code == 'k' || code == 'l' || code == 'm' || code == 'n' || code == 'o') {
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

    /** Same as {@link #of(String, Player)} but keeps a blank string as an empty component. */
    public static Component ofOrEmpty(String raw, Player viewer) {
        return raw == null || raw.isBlank() ? Component.empty() : of(raw, viewer);
    }

    /** Converts a multi-line block, splitting on literal {@code \n} as well as real newlines. */
    public static List<Component> lines(String raw, Player viewer) {
        List<Component> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        for (String line : raw.replace("\\n", "\n").split("\n", -1)) {
            out.add(of(line, viewer));
        }
        return out;
    }

    /** Joins several lines into one component separated by newlines, for button tooltips. */
    public static Component tooltip(String raw, Player viewer) {
        List<Component> lines = lines(raw, viewer);
        if (lines.isEmpty()) {
            return null;
        }
        Component result = lines.get(0);
        for (int index = 1; index < lines.size(); index++) {
            result = result.append(Component.newline()).append(lines.get(index));
        }
        return result;
    }

    /** Strips colour codes so a value can be compared or logged. */
    /** The same text with section codes and without icons, for the name of an item. */
    static String legacy(Component component) {
        return component == null ? "" : SERIALIZER.serialize(withoutIcons(component));
    }

    public static String plain(String raw) {
        return raw == null ? "" : ColorUtils.stripColorCodesAndPlaceholders(raw);
    }
}
