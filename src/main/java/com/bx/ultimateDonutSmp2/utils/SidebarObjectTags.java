package com.bx.ultimateDonutSmp2.utils;

import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SidebarObjectTags {
    public static final char OPEN = '\uE000';
    public static final char CLOSE = '\uE001';

    private static final Pattern TAG = Pattern.compile("<(head|sprite|item)(?::([^>]*))?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern MARK = Pattern.compile("\uE000([HS])([^\uE001]*)\uE001");
    private static volatile Method asVanilla;

    private SidebarObjectTags() {
    }

    public static boolean hasObjects(String text) {
        return text != null && text.indexOf(OPEN) >= 0;
    }

    /** Run before ColorUtils.colorize: turns <head>/<item>/<sprite> into self-contained tokens. */
    public static String encode(String raw, Player player) {
        if (raw == null || raw.indexOf('<') < 0) {
            return raw;
        }
        Matcher m = TAG.matcher(raw);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String arg = m.group(2) == null ? "" : m.group(2);
            if (!arg.isEmpty() && arg.indexOf('%') >= 0
                    && Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                arg = PlaceholderAPI.setPlaceholders(player, arg);
            }
            arg = arg.trim();
            String replacement = switch (m.group(1).toLowerCase(Locale.ROOT)) {
                case "head" -> OPEN + "H" + (arg.isEmpty() ? player.getUniqueId().toString() : arg) + CLOSE;
                case "item" -> OPEN + "S" + "items|item/" + arg + CLOSE;
                default -> {
                    int i = arg.indexOf(':');
                    yield OPEN + "S" + (i < 0 ? "blocks|" + arg : arg.substring(0, i) + "|" + arg.substring(i + 1)) + CLOSE;
                }
            };
            m.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Coloured (§) text with tokens to an Adventure component. */
    public static Component toComponent(String colored) {
        return LegacyComponentSerializer.legacySection().deserialize(colored)
                .replaceText(TextReplacementConfig.builder()
                        .match(MARK)
                        .replacement((result, builder) -> object(result.group(1).charAt(0), result.group(2)))
                        .build());
    }

    private static Component object(char kind, String data) {
        if (kind == 'H') {
            try {
                return Component.object(ObjectContents.playerHead(UUID.fromString(data)));
            } catch (IllegalArgumentException notUuid) {
                return Component.object(ObjectContents.playerHead(data));
            }
        }
        String[] parts = data.split("\\|", 2);
        return Component.object(ObjectContents.sprite(Key.key(parts[0]), Key.key(parts[1])));
    }

    /** Folia packet path: the server's own (NMS) component, or null when it cannot be built. */
    public static Object toVanilla(String colored) {
        try {
            Method method = asVanilla;
            if (method == null) {
                Class<?> type = Class.forName("io.papermc.paper.adventure.PaperAdventure", true,
                        Bukkit.getServer().getClass().getClassLoader());
                method = type.getMethod("asVanilla", Component.class);
                asVanilla = method;
            }
            return method.invoke(null, toComponent(colored));
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    public static String strip(String text) {
        return MARK.matcher(text).replaceAll("");
    }
}