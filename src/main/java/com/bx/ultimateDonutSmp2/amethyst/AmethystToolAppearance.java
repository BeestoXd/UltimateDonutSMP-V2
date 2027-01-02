package com.bx.ultimateDonutSmp2.amethyst;

import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.ShardIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Shop identity for a granted amethyst tool: the Shards Shop tooltip, without the price line,
 * and with a live {@code {time}} placeholder on the line that says how long it lasts.
 */
public record AmethystToolAppearance(String name, List<String> loreTemplate, List<String> enchantments) {

    private static final Pattern PRICE_LINE = Pattern.compile(
            ".*\\d.*shards.*|" + ShardIcon.TAG + ".*\\d.*", Pattern.CASE_INSENSITIVE);
    private static final Pattern DURATION_TOKEN = Pattern.compile(
            "(?i)\\d+d(?:\\s+\\d+h)?(?:\\s+\\d+m)?(?:\\s+\\d+s)?"
                    + "|\\d+h(?:\\s+\\d+m)?(?:\\s+\\d+s)?"
                    + "|\\d+m(?:\\s+\\d+s)?"
    );

    public AmethystToolAppearance {
        loreTemplate = loreTemplate == null ? List.of() : List.copyOf(loreTemplate);
        enchantments = enchantments == null ? List.of() : List.copyOf(enchantments);
    }

    public static AmethystToolAppearance fromShop(String displayName, List<String> shopLore, List<String> enchantments) {
        return new AmethystToolAppearance(displayName, ownedLoreTemplate(shopLore), enchantments);
    }

    public boolean hasName() {
        return name != null && !name.isBlank();
    }

    public boolean hasLore() {
        return loreTemplate != null && !loreTemplate.isEmpty();
    }

    public boolean hasEnchantments() {
        return enchantments != null && !enchantments.isEmpty();
    }

    public static List<String> ownedLoreTemplate(List<String> shopLore) {
        List<String> owned = new ArrayList<>();
        for (String line : stripPriceLines(shopLore)) {
            owned.add(injectTimePlaceholder(line));
        }
        return List.copyOf(owned);
    }

    /**
     * Shop lore as it should appear on a purchased item: same text, without the price line.
     * Timed tools then replace the duration on that line with {@code {time}}.
     */
    public static List<String> stripPriceLines(List<String> shopLore) {
        if (shopLore == null || shopLore.isEmpty()) {
            return List.of();
        }
        List<String> owned = new ArrayList<>();
        for (String line : shopLore) {
            if (line == null || isPriceLine(line)) {
                continue;
            }
            owned.add(line);
        }
        return List.copyOf(owned);
    }

    public static List<String> resolveLore(List<String> template, long remainingSeconds) {
        if (template == null || template.isEmpty()) {
            return List.of();
        }
        String time = remainingSeconds > 0L ? NumberUtils.formatTimeLong(remainingSeconds) : "&cexpired";
        List<String> resolved = new ArrayList<>(template.size());
        for (String line : template) {
            resolved.add(line == null ? "" : LanguageManager.translateColoredText(line).replace("{time}", time));
        }
        return resolved;
    }

    public static String encodeTemplate(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return "";
        }
        return String.join("\n", lines);
    }

    public static List<String> decodeTemplate(String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return List.of();
        }
        return List.of(encoded.split("\n", -1));
    }

    static boolean isPriceLine(String line) {
        String stripped = ColorUtils.strip(line).trim();
        if (stripped.isEmpty()) {
            return false;
        }
        if (isTimerLine(stripped)) {
            return false;
        }
        return PRICE_LINE.matcher(stripped).matches();
    }

    /**
     * The line that says how long a tool lasts. Files from earlier versions, and tools bought back
     * then, call it "Self Destruct".
     *
     * @param plain the line without its colour codes
     */
    public static boolean isTimerLine(String plain) {
        String lower = plain.trim().toLowerCase(Locale.US);
        return lower.startsWith("lasts ") || lower.contains("time left") || lower.contains("self destruct");
    }

    static String injectTimePlaceholder(String line) {
        if (line.contains("{time}")) {
            return line;
        }
        String stripped = ColorUtils.strip(line);
        if (!isTimerLine(stripped)) {
            return line;
        }
        return DURATION_TOKEN.matcher(line).replaceFirst("{time}");
    }
}
