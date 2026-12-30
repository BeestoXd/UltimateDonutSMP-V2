package com.bx.ultimateDonutSmp2.amethyst;

import org.bukkit.GameMode;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AmethystToolsListenerTest {

    @Test
    void inventoryUpkeepStaysOffInCreative() {
        assertFalse(AmethystToolsListener.shouldManageInventory(GameMode.CREATIVE));
        assertTrue(AmethystToolsListener.shouldManageInventory(GameMode.SURVIVAL));
        assertTrue(AmethystToolsListener.shouldManageInventory(GameMode.ADVENTURE));
        assertTrue(AmethystToolsListener.shouldManageInventory(GameMode.SPECTATOR));
    }

    @Test
    void areaBreaksDropLootOutsideCreativeOnly() {
        assertFalse(AmethystToolsListener.shouldDropAoeLoot(GameMode.CREATIVE));
        assertTrue(AmethystToolsListener.shouldDropAoeLoot(GameMode.SURVIVAL));
        assertTrue(AmethystToolsListener.shouldDropAoeLoot(GameMode.ADVENTURE));
    }

    @Test
    void aDrunkBoosterComesFromTheHandThatDrankIt() {
        // Slot 40 is the off hand. Clearing the held slot instead would delete whatever the player
        // happened to be holding while they drank.
        assertEquals(40, AmethystToolsListener.consumedSlot(EquipmentSlot.OFF_HAND, 3));
        assertEquals(3, AmethystToolsListener.consumedSlot(EquipmentSlot.HAND, 3));
        assertEquals(8, AmethystToolsListener.consumedSlot(EquipmentSlot.HAND, 8));
    }

    @Test
    void anAbsentHandFallsBackToTheHeldSlot() {
        assertEquals(5, AmethystToolsListener.consumedSlot(null, 5));
    }

    @Test
    void aoeMiningDoesNotSendBreakChat() throws Exception {
        String source = java.nio.file.Files.readString(
                java.nio.file.Path.of("src/main/java/com/bx/ultimateDonutSmp2/amethyst/AmethystToolsListener.java")
        );
        assertFalse(source.contains("DRILL-BREAK"), "drill/shovel mining must stay silent");
        assertFalse(source.contains("CHOP-BREAK"), "tree chopping must stay silent");
        assertFalse(source.contains("shouldSendBreakMessages"));
    }

    @Test
    void sellAxeRightClickDefaultsTrueAndSupportsBreakMode() throws Exception {
        org.bukkit.configuration.file.YamlConfiguration empty = new org.bukkit.configuration.file.YamlConfiguration();
        assertTrue(AmethystToolsListener.isSellAxeRightClick(null));
        assertTrue(AmethystToolsListener.isSellAxeRightClick(empty));

        org.bukkit.configuration.file.YamlConfiguration hyphenFalse = new org.bukkit.configuration.file.YamlConfiguration();
        hyphenFalse.set("RIGHT-CLICK", false);
        assertFalse(AmethystToolsListener.isSellAxeRightClick(hyphenFalse));

        org.bukkit.configuration.file.YamlConfiguration plainFalse = new org.bukkit.configuration.file.YamlConfiguration();
        plainFalse.set("RIGHTCLICK", false);
        assertFalse(AmethystToolsListener.isSellAxeRightClick(plainFalse));

        assertTrue(AmethystToolsListener.isSellableContainerMaterial(org.bukkit.Material.CHEST));
        assertTrue(AmethystToolsListener.isSellableContainerMaterial(org.bukkit.Material.TRAPPED_CHEST));
        assertTrue(AmethystToolsListener.isSellableContainerMaterial(org.bukkit.Material.BARREL));
        assertFalse(AmethystToolsListener.isSellableContainerMaterial(org.bukkit.Material.OAK_LOG));

        org.bukkit.configuration.file.YamlConfiguration bundled = new org.bukkit.configuration.file.YamlConfiguration();
        bundled.load(java.nio.file.Path.of("src/main/resources/amethyst-tools.yml").toFile());
        assertTrue(bundled.contains("AMETHYST-GEAR.SELL-AXE.RIGHT-CLICK"));
        assertTrue(bundled.getBoolean("AMETHYST-GEAR.SELL-AXE.RIGHT-CLICK"));
    }
}
