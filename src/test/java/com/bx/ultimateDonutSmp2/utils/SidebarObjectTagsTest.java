package com.bx.ultimateDonutSmp2.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.ObjectComponent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SidebarObjectTagsTest {

    private static final String OPEN = String.valueOf(SidebarObjectTags.OPEN);
    private static final String CLOSE = String.valueOf(SidebarObjectTags.CLOSE);

    @Test
    void itemAndSpriteTagsBecomeTokens() {
        assertEquals(OPEN + "Sitems|item/diamond_sword" + CLOSE + " Kills",
                SidebarObjectTags.encode("<item:diamond_sword> Kills", null));
        assertEquals(OPEN + "Sblocks|block/cake" + CLOSE,
                SidebarObjectTags.encode("<sprite:blocks:block/cake>", null));
        assertEquals(OPEN + "Sblocks|block/stone" + CLOSE,
                SidebarObjectTags.encode("<sprite:block/stone>", null));
    }

    @Test
    void resourceKeysAreLowercased() {
        assertEquals(OPEN + "Sitems|item/diamond_sword" + CLOSE,
                SidebarObjectTags.encode("<item:Diamond_Sword>", null));
    }

    @Test
    void privateUseIconsFromResourcePacksAreNotTokens() {
        String line = "\uE000 Money \uE001";
        assertFalse(SidebarObjectTags.hasObjects(line));
        assertEquals(line, SidebarObjectTags.strip(line));
    }

    @Test
    void stripRemovesOnlyTokens() {
        String encoded = SidebarObjectTags.encode("<item:emerald> Money", null);
        assertTrue(SidebarObjectTags.hasObjects(encoded));
        assertEquals(" Money", SidebarObjectTags.strip(encoded));
    }

    @Test
    void validTokensRenderAsObjectComponents() {
        Component component = SidebarObjectTags.toComponent(
                SidebarObjectTags.encode("<item:emerald> Money", null));
        assertEquals(1, objects(component).size());
    }

    @Test
    void anInvalidKeyDropsTheIconInsteadOfThrowing() {
        String encoded = SidebarObjectTags.encode("<sprite:bad key!> Money", null);
        Component component = assertDoesNotThrow(() -> SidebarObjectTags.toComponent(encoded));
        assertTrue(objects(component).isEmpty());
    }

    private static List<ObjectComponent> objects(ComponentLike like) {
        List<ObjectComponent> found = new ArrayList<>();
        Component component = like.asComponent();
        if (component instanceof ObjectComponent object) {
            found.add(object);
        }
        for (Component child : component.children()) {
            found.addAll(objects(child));
        }
        return found;
    }
}
