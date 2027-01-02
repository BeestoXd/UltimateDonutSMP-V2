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
    /*
     * Unicode noncharacters: never assigned and never mapped by a resource pack, unlike the
     * private-use range (U+E000...), which servers use for their own font icons. A line that
     * shows such an icon must not be mistaken for one of these tokens.
     */
    public static final char OPEN = '\uFDD0';
    public static final char CLOSE = '\uFDD1';

    private static final Pattern TAG = Pattern.compile("<(head|sprite|item)(?::([^>]*))?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern MARK = Pattern.compile(OPEN + "([HSI])([^" + CLOSE + "]*)" + CLOSE);
    private static final String SHARD_TOKEN = OPEN + "I" + CLOSE;
    private static volatile Method asVanilla;

    private SidebarObjectTags() {
    }

    public static boolean hasObjects(String text) {
        return text != null && text.indexOf(OPEN) >= 0;
    }

    /** True when the string needs the Adventure component path (inline icons or text shadows). */
    public static boolean hasRichTags(String text) {
        return hasObjects(text) || TextShadowTags.hasShadowTokens(text);
    }

    /** Run before ColorUtils.colorize: turns <head>/<item>/<sprite>/<shard> into self-contained tokens. */
    public static String encode(String raw, Player player) {
        if (raw == null || raw.indexOf('<') < 0) {
            return raw;
        }
        Matcher m = TAG.matcher(encodeShard(raw));
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String arg = m.group(2) == null ? "" : m.group(2);
            if (!arg.isEmpty() && arg.indexOf('%') >= 0
                    && Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                arg = PlaceholderAPI.setPlaceholders(player, arg);
            }
            arg = arg.trim();
            String kind = m.group(1).toLowerCase(Locale.ROOT);
            if (!kind.equals("head")) {
                arg = arg.toLowerCase(Locale.ROOT);   // resource keys are lowercase: <item:Diamond_Sword> works too
            }
            String replacement = switch (kind) {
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

    /** The same for <shard> alone. Elsewhere the other tags can be meant literally, like <item> in a command. */
    public static String encodeShard(String raw) {
        return ShardIcon.isIn(raw) ? raw.replace(ShardIcon.TAG, SHARD_TOKEN) : raw;
    }

    /** Coloured text as this player can see it. Geyser would write out the names of the pictures (#390). */
    public static String shownTo(Player player, String colored) {
        return hasObjects(colored) && BedrockPlayers.isBedrock(player) ? strip(colored) : colored;
    }

    /** Coloured (§) text with tokens to an Adventure component. */
    public static Component toComponent(String colored) {
        return TextShadowTags.deserialize(colored)
                .replaceText(TextReplacementConfig.builder()
                        .match(MARK)
                        .replacement((result, builder) -> object(result.group(1).charAt(0), result.group(2)))
                        .build());
    }

    private static Component object(char kind, String data) {
        try {
            if (kind == 'I') {
                return ShardIcon.component();
            }
            if (kind == 'H') {
                try {
                    return Component.object(ObjectContents.playerHead(UUID.fromString(data)));
                } catch (IllegalArgumentException notUuid) {
                    return Component.object(ObjectContents.playerHead(data));
                }
            }
            String[] parts = data.split("\\|", 2);
            return Component.object(ObjectContents.sprite(Key.key(parts[0]), Key.key(parts[1])));
        } catch (RuntimeException invalid) {
            // A typo in scoreboard.yml or a placeholder that resolved to something odd, such as
            // <item:%foo%> -> "item/ " (InvalidKeyException), drops the icon, not the whole line.
            return Component.empty();
        }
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
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return null;
        }
    }

    /** Coloured text without pictures. Only the shards have a symbol that can stand in for theirs. */
    public static String strip(String text) {
        if (text == null) {
            return null;
        }
        return TextShadowTags.stripTokens(MARK.matcher(withShardSymbol(text)).replaceAll(""));
    }

    private static String withShardSymbol(String text) {
        int at = text.indexOf(SHARD_TOKEN);
        if (at < 0) {
            return text;
        }
        String symbol = ColorUtils.colorize(ShardIcon.symbol());
        StringBuilder out = new StringBuilder(text.length() + symbol.length());
        int from = 0;
        for (; at >= 0; at = text.indexOf(SHARD_TOKEN, from)) {
            out.append(text, from, at);
            // The symbol brings its own color, so what follows gets back the one it had.
            String formatting = TextShadowTags.extractTrailingFormatting(out.toString(), "");
            out.append(symbol).append("\u00A7r").append(formatting);
            from = at + SHARD_TOKEN.length();
        }
        return out.append(text, from, text.length()).toString();
    }
}
