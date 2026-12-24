package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.models.Home;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** /sethome without a name takes the next free slot, and homes can be used by their number (#449). */
class HomeNamesTest {

    private final UUID owner = UUID.randomUUID();

    private HomeManager withHomes(String... names) {
        HomeManager homes = new HomeManager(null);
        List<Home> saved = new ArrayList<>();
        for (int index = 0; index < names.length; index++) {
            // Stored newest first, to see that the order comes from the time and not from the list.
            saved.add(0, new Home(owner, names[index], null, 1000L + index));
        }
        homes.loadHomes((Player) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> method.getName().equals("getUniqueId") ? owner : null), saved);
        return homes;
    }

    private static String nameOf(Home home) {
        return home == null ? null : home.getName();
    }

    @Test
    void theNextNameIsTheFirstFreeNumber() {
        assertEquals("Home 1", withHomes().nextHomeName(owner));
        assertEquals("Home 3", withHomes("Home 1", "Home 2").nextHomeName(owner));
        assertEquals("Home 1", withHomes("Home 2", "base").nextHomeName(owner));
        assertEquals("Home 2", withHomes("home 1").nextHomeName(owner));
    }

    @Test
    void aNumberMeansTheHomeWithThatNameThenTheNumberedOneThenThePosition() {
        HomeManager homes = withHomes("base", "Home 1", "farm", "2");
        assertEquals("2", nameOf(homes.findHome(owner, "2")));
        assertEquals("Home 1", nameOf(homes.findHome(owner, "1")));
        assertEquals("farm", nameOf(homes.findHome(owner, "3")));
        assertEquals("farm", nameOf(homes.findHome(owner, "FARM")));
    }

    @Test
    void unknownNamesAndNumbersFindNothing() {
        HomeManager homes = withHomes("base");
        assertNull(homes.findHome(owner, "0"));
        assertNull(homes.findHome(owner, "2"));
        assertNull(homes.findHome(owner, "9999999999"));
        assertNull(homes.findHome(owner, "-1"));
        assertNull(homes.findHome(owner, "mine"));
        assertNull(homes.findHome(owner, null));
    }

    @Test
    void namesMayHaveSpacesInside() {
        HomeManager homes = withHomes();
        assertTrue(homes.isValidHomeName("Home 1"));
        assertTrue(homes.isValidHomeName("base"));
        assertFalse(homes.isValidHomeName(" base"));
        assertFalse(homes.isValidHomeName("base "));
        assertFalse(homes.isValidHomeName("my  base"));
        assertFalse(homes.isValidHomeName(" "));
        assertFalse(homes.isValidHomeName(null));
    }
}
