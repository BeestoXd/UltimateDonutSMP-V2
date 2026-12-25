package com.bx.ultimateDonutSmp2.listeners;

import net.md_5.bungee.api.chat.TranslatableComponent;
import org.bukkit.NamespacedKey;
import org.bukkit.advancement.AdvancementDisplayType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AdvancementMessageSuppressionTest {

    @Test
    void clearAdvancementMessageDoesNotThrowOnNull() {
        assertDoesNotThrow(() -> PlayerAdvancementDoneListener.clearAdvancementMessage(null));
    }

    @Test
    void theClientPutsTheAnnouncementInItsOwnLanguage() {
        TranslatableComponent line = (TranslatableComponent) PlayerAdvancementDoneListener.announcement(
                "&bSteve", AdvancementDisplayType.GOAL, NamespacedKey.minecraft("nether/create_beacon"),
                "Bring Home the Beacon");

        assertEquals("chat.type.advancement.goal", line.getTranslate());
        assertEquals("Steve", line.getWith().get(0).toPlainText());
        TranslatableComponent title = (TranslatableComponent) line.getWith().get(1).getExtra().get(0);
        assertEquals("advancements.nether.create_beacon.title", title.getTranslate());
        assertEquals("Bring Home the Beacon", title.getFallback());
    }

    @Test
    void anAdvancementOfADataPackKeepsItsTitle() {
        TranslatableComponent line = (TranslatableComponent) PlayerAdvancementDoneListener.announcement(
                "Steve", AdvancementDisplayType.TASK, new NamespacedKey("pack", "dig/deep"), "Dig Deep");

        assertEquals("[Dig Deep]", line.getWith().get(1).toPlainText());
    }
}
