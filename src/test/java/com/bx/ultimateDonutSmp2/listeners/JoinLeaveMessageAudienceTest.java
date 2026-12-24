package com.bx.ultimateDonutSmp2.listeners;

import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.PaperJoinQuitMessages;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JoinLeaveMessageAudienceTest {

    @Test
    void emptyJoinAndLeaveTextIsNotBroadcast() {
        assertFalse(PaperJoinQuitMessages.hasText(null));
        assertFalse(PaperJoinQuitMessages.hasText(""));
        assertTrue(PaperJoinQuitMessages.hasText("BeestoXd joined the game"));
    }
}
