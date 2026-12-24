package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrdersCatalogTest {

    /** Without dialogs, an item in no category of filter.yml could not be ordered at all. */
    @Test
    void whatNoCategoryHasIsStillThere() {
        List<Material> others = OrdersManager.uncategorized(
                EnumSet.of(Material.DIRT, Material.STONE), material -> material != Material.BEDROCK);

        assertTrue(others.contains(Material.CLAY_BALL));
        assertFalse(others.contains(Material.DIRT));
        assertFalse(others.contains(Material.BEDROCK));
    }
}
