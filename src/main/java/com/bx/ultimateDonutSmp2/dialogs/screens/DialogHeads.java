package com.bx.ultimateDonutSmp2.dialogs.screens;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.TablistManager;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.UUID;

/**
 * Builds the player head shown at the top of a dialog without blocking the main thread on offline
 * profile lookups.
 */
final class DialogHeads {

    private DialogHeads() {
    }

    static ItemStack item(UltimateDonutSmp2 plugin, UUID uuid, String name) {
        if (uuid == null || Bukkit.getServer() == null) {
            return null;
        }
        try {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            if (!(head.getItemMeta() instanceof SkullMeta meta)) {
                return null;
            }
            if (name != null && !name.isBlank()) {
                meta.setDisplayName(name);
            }

            TablistManager.SkinTexture texture = DialogPlayerHeads.resolveSkinTexture(uuid, name);
            if (texture != null && texture.isValid()) {
                ItemUtils.applyTextureToSkullMeta(meta, texture.value());
            } else {
                // Only set owning player directly when online; setOwningPlayer on an offline
                // player triggers synchronous profile lookups on the tick thread (#547).
                Player online = Bukkit.getPlayer(uuid);
                if (online != null && online.isOnline()) {
                    meta.setOwningPlayer(online);
                } else {
                    return null;
                }
            }

            head.setItemMeta(meta);
            return head;
        } catch (RuntimeException exception) {
            if (plugin != null) {
                plugin.getLogger().fine(() -> "Could not build a dialog head for " + uuid + ": " + exception);
            }
            return null;
        }
    }
}
