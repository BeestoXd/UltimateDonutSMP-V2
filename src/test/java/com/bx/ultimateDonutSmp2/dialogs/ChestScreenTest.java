package com.bx.ultimateDonutSmp2.dialogs;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChestScreenTest {

    /** The teleport screen has a button that runs /rtp, and asking for its action broke the chest. */
    @Test
    void aButtonWithACommandIsNoWayBack() {
        ChestScreen screen = new ChestScreen(null, false);
        screen.commandButton("RTP", null, 150, "rtp");
        screen.button("Back", null, 150, DialogActions.MAIN_MENU);

        assertEquals(List.of("RTP"), screen.buttons().stream().map(ChestScreen.Button::name).toList());
        assertEquals("rtp", screen.buttons().get(0).command());
        assertNull(screen.buttons().get(0).action());
        assertEquals("Back", screen.exit().name());
    }

    @Test
    void picturesStayOutOfItemNames() {
        assertEquals("Homes", ChestScreen.withoutIcons("<item:oak_door> Homes"));
        assertEquals("&fFriends", ChestScreen.withoutIcons("&f<head:entity/player/slim/alex> Friends"));
        assertEquals("<3 Homes", ChestScreen.withoutIcons("<3 Homes"));
    }
}
