package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.models.PvpMatch;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class PvpMatchDistinctTest {

    @Test
    void aMatchStoredUnderBothPlayersIsVisitedOnce() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PvpMatch match = new PvpMatch(1L, first, "A", second, "B", "basic", 0L);
        Map<UUID, PvpMatch> active = new LinkedHashMap<>();
        active.put(first, match);
        active.put(second, match);

        List<PvpMatch> distinct = PvpMatchManager.distinctMatches(active.values());
        assertEquals(1, distinct.size(), "the countdown was sent once per map entry, so twice (#312)");
        assertSame(match, distinct.get(0));
    }

    @Test
    void separateMatchesAreAllKept() {
        PvpMatch one = new PvpMatch(1L, UUID.randomUUID(), "A", UUID.randomUUID(), "B", "basic", 0L);
        PvpMatch two = new PvpMatch(2L, UUID.randomUUID(), "C", UUID.randomUUID(), "D", "basic", 0L);
        assertEquals(2, PvpMatchManager.distinctMatches(List.of(one, two, one, two)).size());
    }
}
