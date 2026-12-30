package com.bx.ultimateDonutSmp2.menus;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfirmPurchaseFillGapsTest {

    @Test
    void defaultsToFillingGapsAndHonorsFalse() {
        YamlConfiguration empty = new YamlConfiguration();
        assertTrue(ConfirmPurchaseGui.shouldFillGaps(null));
        assertTrue(ConfirmPurchaseGui.shouldFillGaps(empty));

        YamlConfiguration disabled = new YamlConfiguration();
        disabled.set("GUI.CONFIRM_PURCHASE.FILL-GAPS", false);
        assertFalse(ConfirmPurchaseGui.shouldFillGaps(disabled));

        YamlConfiguration underscoreDisabled = new YamlConfiguration();
        underscoreDisabled.set("GUI.CONFIRM_PURCHASE.FILL_GAPS", false);
        assertFalse(ConfirmPurchaseGui.shouldFillGaps(underscoreDisabled));

        YamlConfiguration enabled = new YamlConfiguration();
        enabled.set("GUI.CONFIRM_PURCHASE.FILL-GAPS", true);
        assertTrue(ConfirmPurchaseGui.shouldFillGaps(enabled));
    }

    @Test
    void bundledAuctionHouseYamlShipsConfirmPurchaseFillGapsTrue() throws Exception {
        YamlConfiguration auction = new YamlConfiguration();
        auction.load(Path.of("src/main/resources/auction-house.yml").toFile());
        assertTrue(auction.contains("GUI.CONFIRM_PURCHASE.FILL-GAPS"));
        assertTrue(auction.getBoolean("GUI.CONFIRM_PURCHASE.FILL-GAPS"));
    }
}
