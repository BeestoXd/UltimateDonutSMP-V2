package com.bx.ultimateDonutSmp2.migration;

import com.bx.ultimateDonutSmp2.utils.YamlLines;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Brings better translations to a language file that is on a server already.
 *
 * <p>An update leaves the texts in there alone, so one that was still in English or was translated
 * badly would stay for good. When the jar has a higher {@code META.VERSION} than the file, those are
 * replaced once. A text that no version shipped is the owner's and stays, and so does everything the
 * owner changes afterwards.</p>
 */
public final class OldTranslations {

    private static final String VERSION = "META.VERSION";

    private OldTranslations() {
    }

    /**
     * @param texts   what the lines say
     * @param english the shipped English texts, which is what a text looks like before it is translated
     * @return how many texts were replaced, 0 when the lines are untouched
     */
    public static int replace(
            List<String> lines,
            ConfigurationSection texts,
            List<String> shippedLines,
            ConfigurationSection shipped,
            ConfigurationSection english,
            FormerDefaultTexts former
    ) {
        if (texts.getInt(VERSION) >= shipped.getInt(VERSION)) {
            return 0;
        }

        Map<String, YamlLines.Node> shippedNodes = YamlLines.index(shippedLines);
        int replaced = 0;
        // From the bottom up, so the line numbers of what is still to come stay right.
        for (YamlLines.Node node : new ArrayList<>(YamlLines.index(lines).values()).reversed()) {
            YamlLines.Node better = shippedNodes.get(node.path());
            Object text = texts.get(node.path());
            if (better == null || text == null || text instanceof ConfigurationSection
                    || text.equals(shipped.get(node.path()))
                    || !VERSION.equals(node.path())
                    && !text.equals(english.get(node.path()))
                    && !former.contains(node.path(), text)) {
                continue;
            }
            List<String> old = lines.subList(node.lineIndex(), YamlLines.end(lines, node));
            old.clear();
            old.addAll(YamlLines.shifted(
                    YamlLines.block(shippedLines, better, false), node.indent() - better.indent()));
            replaced++;
        }
        return replaced;
    }
}
