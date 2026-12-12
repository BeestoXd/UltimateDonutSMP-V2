package com.bx.ultimateDonutSmp2.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemUtilsBlankLabelTest {

    @Test
    void namesThatShowNothingCountAsBlank() {
        assertTrue(ItemUtils.isBlankLabel(null));
        assertTrue(ItemUtils.isBlankLabel(""));
        assertTrue(ItemUtils.isBlankLabel(" "));
        assertTrue(ItemUtils.isBlankLabel("&7 "), "the filler name used by several menus");
        assertTrue(ItemUtils.isBlankLabel("§7 "));
        assertTrue(ItemUtils.isBlankLabel("&#A303F9 "));
    }

    @Test
    void realNamesAreNotBlank() {
        assertFalse(ItemUtils.isBlankLabel("&cClose"));
        assertFalse(ItemUtils.isBlankLabel("Back"));
    }
}
