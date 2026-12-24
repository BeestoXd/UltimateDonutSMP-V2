package com.bx.ultimateDonutSmp2.dialogs.screens;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LinkDialogTest {

    @Test
    void theAddressIsFoundBetweenTheOtherLines() {
        assertEquals("https://store.yourserver.net",
                LinkDialog.addressIn(List.of("", "&fStore: &#6BF18Dstore.yourserver.net", "")));
        assertEquals("https://example.org/shop?rank=1",
                LinkDialog.addressIn(List.of("&bBuy a rank: &fhttps://example.org/shop?rank=1 &7today")));
        assertEquals("http://play.example.org:8080/vote",
                LinkDialog.addressIn(List.of("http://play.example.org:8080/vote")));
    }

    @Test
    void aTextWithoutAnAddressHasNone() {
        assertNull(LinkDialog.addressIn(List.of("&cWe have no store yet.", "&7Come back later")));
        assertNull(LinkDialog.addressIn(List.of()));
    }
}
