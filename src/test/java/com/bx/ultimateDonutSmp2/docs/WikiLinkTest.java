package com.bx.ultimateDonutSmp2.docs;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A link to a heading that isn't there still opens the page, so nobody notices it: the reader just
 * lands at the top. That is how 46 rows in the contents tables of the config pages went nowhere, and
 * how the FAQ came to point at a guide that only existed on the published wiki.
 *
 * <p>Anchors are built the way GitHub builds them: lower case, punctuation dropped, spaces to
 * hyphens. Underscores stay, which is what the contents tables got wrong.
 */
class WikiLinkTest {

    private static final Path WIKI = Path.of("docs", "wiki");

    private static final Pattern FENCED_BLOCK = Pattern.compile("(?ms)^[ \\t]*```.*?^[ \\t]*```[ \\t]*$");
    private static final Pattern HEADING = Pattern.compile("(?m)^#{1,6}[ \\t]+(.+?)[ \\t]*$");
    private static final Pattern NAMED_ANCHOR = Pattern.compile("<a[^>]*\\b(?:id|name)=\"([^\"]+)\"");
    private static final Pattern LINK = Pattern.compile("\\[(?:[^\\[\\]]|\\[[^\\]]*])*]\\(([^)\\s]+)\\)");
    private static final Pattern OUTSIDE_LINK = Pattern.compile("^[a-z]+:.*");

    @Test
    void everyLinkLeadsToAPageAndAHeadingOnIt() throws IOException {
        Map<String, String> pages = pagesWithoutCode();
        Map<String, Set<String>> anchors = new HashMap<>();
        pages.forEach((page, text) -> anchors.put(page, anchorsOf(text)));

        List<String> problems = new ArrayList<>();
        int checked = 0;
        for (Map.Entry<String, String> page : pages.entrySet()) {
            Matcher link = LINK.matcher(page.getValue());
            while (link.find()) {
                String target = link.group(1);
                if (OUTSIDE_LINK.matcher(target).matches()) {
                    continue;
                }
                checked++;
                int hash = target.indexOf('#');
                String targetPage = hash < 0 ? target : target.substring(0, hash);
                if (targetPage.isEmpty()) {
                    targetPage = page.getKey();
                }
                if (!pages.containsKey(targetPage)) {
                    problems.add(page.getKey() + " -> " + target + ": there is no such page");
                } else if (hash >= 0 && !anchors.get(targetPage).contains(target.substring(hash + 1))) {
                    problems.add(page.getKey() + " -> " + target + ": there is no such heading");
                }
            }
        }

        assertTrue(checked > 300, "only " + checked + " links were found, so the scan is not working");
        assertTrue(problems.isEmpty(), () -> problems.size() + " wiki link(s) lead nowhere:\n"
                + String.join("\n", problems));
    }

    /** Page name, as a wiki link writes it, to the text of the page without its code blocks. */
    private static Map<String, String> pagesWithoutCode() throws IOException {
        Map<String, String> pages = new TreeMap<>();
        try (Stream<Path> files = Files.list(WIKI)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".md")).toList()) {
                String name = file.getFileName().toString();
                String text = Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n");
                pages.put(name.substring(0, name.length() - ".md".length()),
                        FENCED_BLOCK.matcher(text).replaceAll(""));
            }
        }
        return pages;
    }

    private static Set<String> anchorsOf(String text) {
        Set<String> anchors = new HashSet<>();
        Matcher named = NAMED_ANCHOR.matcher(text);
        while (named.find()) {
            anchors.add(named.group(1));
        }
        Map<String, Integer> used = new HashMap<>();
        Matcher heading = HEADING.matcher(text);
        while (heading.find()) {
            String anchor = heading.group(1)
                    .replaceAll("\\[([^\\]]*)]\\([^)]*\\)", "$1")
                    .toLowerCase(Locale.ROOT)
                    .replaceAll("[^\\p{L}\\p{N}_\\- ]", "")
                    .replace(' ', '-');
            // The second heading with the same text gets "-1", the third "-2".
            int before = used.merge(anchor, 1, Integer::sum) - 1;
            anchors.add(before == 0 ? anchor : anchor + "-" + before);
        }
        return anchors;
    }
}
