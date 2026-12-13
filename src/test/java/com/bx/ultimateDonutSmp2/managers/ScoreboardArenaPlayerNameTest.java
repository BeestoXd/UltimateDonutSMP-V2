package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScoreboardArenaPlayerNameTest {

    @Test
    void playerNameIsFilledWithoutPlaceholderApi() {
        assertEquals("&fPLAYER: &cSteve", ScoreboardManager.replacePlayerName("&fPLAYER: &c%player_name%", "Steve"));
    }

    @Test
    void linesWithoutTheTokenAreUntouched() {
        assertEquals("&fRANK: %pvp_rank%", ScoreboardManager.replacePlayerName("&fRANK: %pvp_rank%", "Steve"));
    }
}
