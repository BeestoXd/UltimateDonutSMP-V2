package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TablistBadgeTokenTest {

    @Test
    void badgeIsOnlyResolvedForTextsThatUseIt() {
        assertTrue(TablistManager.containsBadgeToken("%player_name% %donut_badge%"));
        assertTrue(TablistManager.containsBadgeToken("<donutplus_badge>"));
        assertTrue(TablistManager.containsBadgeToken("%economy_donutplusplus%"));
        assertTrue(TablistManager.containsBadgeToken("%donutplus%"));
        assertFalse(TablistManager.containsBadgeToken("&7Online: %online% | Ping: %ping%"));
        assertFalse(TablistManager.containsBadgeToken(null));
    }
}
