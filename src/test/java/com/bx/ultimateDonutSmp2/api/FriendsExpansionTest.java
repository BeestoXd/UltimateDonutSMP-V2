package com.bx.ultimateDonutSmp2.api;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FriendsExpansionTest {

    @Test
    void listsUpToTheLimitThenCountsTheRest() {
        List<String> names = List.of("Alex", "Bo", "Sam", "Zoe");
        assertEquals("Alex, Bo +2 more", FriendsExpansion.formatList(names, 2, "None"));
        assertEquals("Alex, Bo, Sam, Zoe", FriendsExpansion.formatList(names, 5, "None"));
    }

    @Test
    void anEmptyListShowsTheNoneText() {
        assertEquals("None", FriendsExpansion.formatList(List.of(), 5, "None"));
    }

    @Test
    void theLimitComesFromTheLastSegment() {
        assertEquals(3, FriendsExpansion.parseLimit("online_3"));
        assertEquals(FriendsExpansion.DEFAULT_LIMIT, FriendsExpansion.parseLimit("online"));
        assertEquals(FriendsExpansion.DEFAULT_LIMIT, FriendsExpansion.parseLimit("list_abc"));
        assertEquals(FriendsExpansion.DEFAULT_LIMIT, FriendsExpansion.parseLimit("all_0"));
    }
}
