package com.bx.ultimateDonutSmp2.utils;

import com.bx.ultimateDonutSmp2.dialogs.DialogText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.md_5.bungee.api.chat.BaseComponent;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextShadowTagsTest {

    @Test
    void eightDigitHexAppliesExactRgbaShadowColor() {
        Component component = ColorUtils.toAdventureComponent("<shadow:#000000FF>&aHello</shadow>");
        List<TextComponent> leaves = textLeaves(component);
        assertFalse(leaves.isEmpty());
        for (TextComponent leaf : leaves) {
            assertEquals("Hello", leaf.content());
            assertEquals(NamedTextColor.GREEN, leaf.color());
            ShadowColor shadow = leaf.shadowColor();
            assertNotNull(shadow);
            assertEquals(0, shadow.red());
            assertEquals(0, shadow.green());
            assertEquals(0, shadow.blue());
            assertEquals(255, shadow.alpha());
        }
    }

    @Test
    void rgbaChannelsAndNamedAlphaParseAccordingToMiniMessageSpec() {
        Component rgba = ColorUtils.toAdventureComponent("<shadow:#11223380>A</shadow>");
        ShadowColor rgbaShadow = textLeaves(rgba).get(0).shadowColor();
        assertNotNull(rgbaShadow);
        assertEquals(0x11, rgbaShadow.red());
        assertEquals(0x22, rgbaShadow.green());
        assertEquals(0x33, rgbaShadow.blue());
        assertEquals(0x80, rgbaShadow.alpha());

        Component named = ColorUtils.toAdventureComponent("<shadow:red:0.5>B</shadow>");
        ShadowColor namedShadow = textLeaves(named).get(0).shadowColor();
        assertNotNull(namedShadow);
        assertEquals(0xFF, namedShadow.red());
        assertEquals(0x55, namedShadow.green());
        assertEquals(0x55, namedShadow.blue());
        assertEquals(127, namedShadow.alpha());

        Component disabled = ColorUtils.toAdventureComponent("<!shadow>C");
        assertEquals(ShadowColor.none(), textLeaves(disabled).get(0).shadowColor());
    }

    @Test
    void nestedShadowsRestoreOuterShadowAndKeepLegacyFormatting() {
        Component component = ColorUtils.toAdventureComponent(
                "&eA<shadow:#000000FF>B<shadow:#FF0000FF>C</shadow>D</shadow>E");
        List<TextComponent> leaves = textLeaves(component);
        assertEquals(5, leaves.size());

        assertEquals("A", leaves.get(0).content());
        assertNull(leaves.get(0).shadowColor());
        assertEquals(NamedTextColor.YELLOW, leaves.get(0).color());

        assertEquals("B", leaves.get(1).content());
        assertEquals(ShadowColor.shadowColor(0xFF000000), leaves.get(1).shadowColor());
        assertEquals(NamedTextColor.YELLOW, leaves.get(1).color());

        assertEquals("C", leaves.get(2).content());
        assertEquals(ShadowColor.shadowColor(0xFFFF0000), leaves.get(2).shadowColor());
        assertEquals(NamedTextColor.YELLOW, leaves.get(2).color());

        assertEquals("D", leaves.get(3).content());
        assertEquals(ShadowColor.shadowColor(0xFF000000), leaves.get(3).shadowColor());
        assertEquals(NamedTextColor.YELLOW, leaves.get(3).color());

        assertEquals("E", leaves.get(4).content());
        assertNull(leaves.get(4).shadowColor());
        assertEquals(NamedTextColor.YELLOW, leaves.get(4).color());
    }

    @Test
    void innerMiniMessageCloseDoesNotDropOuterShadowButResetDoes() {
        Component kept = ColorUtils.toAdventureComponent("<shadow:#000000FF><bold>One</bold> Two</shadow>");
        List<TextComponent> keptLeaves = textLeaves(kept);
        assertEquals(2, keptLeaves.size());
        assertEquals(ShadowColor.shadowColor(0xFF000000), keptLeaves.get(0).shadowColor());
        assertEquals(ShadowColor.shadowColor(0xFF000000), keptLeaves.get(1).shadowColor());

        Component reset = ColorUtils.toAdventureComponent("<shadow:#000000FF>One<reset>Two");
        List<TextComponent> resetLeaves = textLeaves(reset);
        assertEquals(2, resetLeaves.size());
        assertEquals(ShadowColor.shadowColor(0xFF000000), resetLeaves.get(0).shadowColor());
        assertNull(resetLeaves.get(1).shadowColor());
    }

    @Test
    void legacyColorizeAndStripRemoveShadowTagsWithoutCorruptingHex() {
        assertEquals("\u00A7aHello", ColorUtils.colorize("<shadow:#000000FF>&aHello</shadow>"));
        assertEquals("Hello", ColorUtils.strip("<shadow:#000000FF>&aHello</shadow>"));
        assertEquals("Hello", ColorUtils.strip("<!shadow>&aHello"));
        assertEquals("Invalid <shadow:nope> stays",
                ColorUtils.strip("Invalid <shadow:nope> stays"));
    }

    @Test
    void dialogTextAndSidebarObjectTagsCombineShadowsWithSprites() {
        Component dialog = DialogText.of("<shadow:#000000FF><item:emerald> &aShop</shadow>", null);
        assertTrue(countObjects(dialog) == 1);
        List<TextComponent> dialogLeaves = textLeaves(dialog);
        assertTrue(dialogLeaves.stream().anyMatch(leaf ->
                leaf.content().contains("Shop")
                        && ShadowColor.shadowColor(0xFF000000).equals(leaf.shadowColor())));

        String encodedSidebar = ColorUtils.colorizePreservingShadows(
                SidebarObjectTags.encode("<shadow:#000000FF><item:emerald> &fMoney</shadow>", null),
                null
        );
        assertTrue(SidebarObjectTags.hasRichTags(encodedSidebar));
        Component sidebar = SidebarObjectTags.toComponent(encodedSidebar);
        assertEquals(1, countObjects(sidebar));
        List<TextComponent> sidebarLeaves = textLeaves(sidebar);
        assertTrue(sidebarLeaves.stream().anyMatch(leaf ->
                leaf.content().contains("Money")
                        && ShadowColor.shadowColor(0xFF000000).equals(leaf.shadowColor())));
    }

    @Test
    void bungeeBaseComponentsAndSplitTrailingVisiblePreserveShadow() {
        BaseComponent[] parts = ColorUtils.toBaseComponents("<shadow:#000000FF>&bHi</shadow>", null);
        assertTrue(parts.length >= 1);
        boolean foundShadow = false;
        for (BaseComponent part : parts) {
            if ("Hi".equals(part.toPlainText())) {
                assertEquals(new Color(0, 0, 0, 255), part.getShadowColor());
                foundShadow = true;
            }
        }
        assertTrue(foundShadow);

        String encoded = ColorUtils.colorizePreservingShadows("<shadow:#000000FF>&c[VIP] Steve", null);
        String[] split = ColorUtils.splitTrailingVisible(encoded, "Steve".length());
        BaseComponent[] nameParts = TextShadowTags.toBaseComponents(split[1]);
        assertTrue(nameParts.length >= 1);
        assertEquals("Steve", nameParts[0].toPlainText());
        assertEquals(new Color(0, 0, 0, 255), nameParts[0].getShadowColor());
    }

    private static List<TextComponent> textLeaves(Component component) {
        List<TextComponent> out = new ArrayList<>();
        collectTextLeaves(component, null, out);
        return out;
    }

    private static void collectTextLeaves(Component component, ShadowColor inheritedShadow, List<TextComponent> out) {
        ShadowColor effectiveShadow = component.shadowColor() != null ? component.shadowColor() : inheritedShadow;
        if (component instanceof TextComponent text && !text.content().isEmpty()) {
            out.add(effectiveShadow != null ? text.shadowColor(effectiveShadow) : text);
        }
        for (Component child : component.children()) {
            collectTextLeaves(child, effectiveShadow, out);
        }
    }

    private static int countObjects(Component component) {
        int count = component instanceof ObjectComponent ? 1 : 0;
        for (Component child : component.children()) {
            count += countObjects(child);
        }
        return count;
    }
}
