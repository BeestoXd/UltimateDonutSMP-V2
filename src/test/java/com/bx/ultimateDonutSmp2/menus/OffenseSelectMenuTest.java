package com.bx.ultimateDonutSmp2.menus;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OffenseSelectMenuTest {

    @Test
    void pagesHoldFortyFiveOffensesEach() {
        assertEquals(0, OffenseSelectMenu.maxPage(0));
        assertEquals(0, OffenseSelectMenu.maxPage(45));
        assertEquals(1, OffenseSelectMenu.maxPage(46));
        assertEquals(1, OffenseSelectMenu.maxPage(61), "the bundled offenses.yml needs two pages");
    }
}
