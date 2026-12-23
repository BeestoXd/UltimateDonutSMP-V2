package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkKeyAllTest {

    private static final UUID ID = UUID.fromString("8f14e45f-ceea-467f-a0e6-b2f3a1c5d7e9");

    @Test
    void aRequestSurvivesTheTrip() {
        var request = new NetworkKeyAll.Request(ID, "my,crate;1", 3);
        assertEquals(request, NetworkKeyAll.parseRequest(NetworkKeyAll.format(request)));
    }

    @Test
    void anAnswerSaysHowManyGotKeysOrThatTheCrateIsMissing() {
        var reached = new NetworkKeyAll.Answer(ID, "beta", 0);
        assertEquals(reached, NetworkKeyAll.parseAnswer(NetworkKeyAll.format(reached)));
        assertTrue(reached.knowsTheCrate(), "nobody online is not the same as no crate");
        assertFalse(NetworkKeyAll.parseAnswer(ID + ",gamma,-1").knowsTheCrate());
    }

    @Test
    void nonsenseIsIgnored() {
        assertNull(NetworkKeyAll.parseRequest("-"));
        assertNull(NetworkKeyAll.parseRequest(ID + ",common,0"), "no keys to give");
        assertNull(NetworkKeyAll.parseRequest(ID + ",common,many"));
        assertNull(NetworkKeyAll.parseAnswer(ID + ",beta"));
    }
}
