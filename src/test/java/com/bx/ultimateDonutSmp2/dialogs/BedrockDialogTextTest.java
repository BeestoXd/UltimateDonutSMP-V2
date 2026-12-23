package com.bx.ultimateDonutSmp2.dialogs;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Bedrock forms showed "[item/oak_sign@items] Chat", and labels in white on light grey (#390). */
class BedrockDialogTextTest {

    private static final Component ICON = Component.object(
            ObjectContents.sprite(Key.key("items"), Key.key("item/oak_sign")));

    @Test
    void anIconInFrontOfALabelLeavesNoGap() {
        assertEquals("Chat", legacy(DialogText.bedrockLabel(ICON.append(Component.text(" Chat")))));
        assertEquals("Chat", legacy(DialogText.bedrockLabel(
                Component.empty().append(ICON).append(Component.space()).append(Component.text("Chat")))));
    }

    @Test
    void buttonLabelsLoseTheirColours() {
        Component label = Component.text("$ ", NamedTextColor.GREEN)
                .append(Component.text("250", NamedTextColor.WHITE));
        assertEquals("$ 250", legacy(DialogText.bedrockLabel(label)));
    }

    @Test
    void theTextAboveTheButtonsKeepsItsColours() {
        Component line = Component.text("#1 ", NamedTextColor.GOLD)
                .append(ICON)
                .append(Component.text("Steve", NamedTextColor.WHITE));
        assertEquals("§6#1 §fSteve", legacy(DialogText.withoutIcons(line)));
    }

    @Test
    void spacesInsideATextStay() {
        assertEquals("Show More", legacy(DialogText.bedrockLabel(Component.text("Show More"))));
        assertEquals("", legacy(DialogText.bedrockLabel(ICON)));
        Component translated = Component.translatable("item.minecraft.diamond").append(Component.text(" x5"));
        assertEquals(translated, DialogText.withoutIcons(translated));
    }

    private static String legacy(Component component) {
        return LegacyComponentSerializer.legacySection().serialize(component);
    }
}
