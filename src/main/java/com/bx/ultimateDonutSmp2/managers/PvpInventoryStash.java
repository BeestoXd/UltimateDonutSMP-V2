package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.utils.ItemSerializationUtils;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Keeps a player's survival inventory safe while they fight in the ranked arena (#311).
 *
 * <p>Handing out a kit empties the inventory and leaving the arena empties it again, so without
 * this everything the player walked in with was gone for good. The inventory is written to disk
 * before the first kit replaces it, so it also survives a crash or restart, and is put back when
 * the player leaves (or on respawn / the next login if they could not take it right then).</p>
 */
public final class PvpInventoryStash {

    private final File folder;
    private final Logger logger;

    public PvpInventoryStash(File dataFolder, Logger logger) {
        this.folder = new File(dataFolder, "pvp-inventory-stash");
        this.logger = logger;
    }

    public boolean has(UUID uuid) {
        return uuid != null && file(uuid).isFile();
    }

    /**
     * Saves the inventory unless one is already stored. A respawn inside the arena hands out the
     * kit again, and that kit must never overwrite the survival inventory stored the first time.
     *
     * @return true when the inventory is safely on disk (now or from before), false if it is not
     */
    public boolean saveIfAbsent(Player player) {
        if (player == null) {
            return false;
        }
        if (has(player.getUniqueId())) {
            return true;
        }

        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getContents();
        List<String> serialized = new ArrayList<>(contents.length);
        try {
            for (ItemStack item : contents) {
                serialized.add(encode(item));
            }
        } catch (RuntimeException exception) {
            logger.log(Level.SEVERE, "Could not serialize the survival inventory of " + player.getName(), exception);
            return false;
        }

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", player.getName());
        yaml.set("saved-at", System.currentTimeMillis());
        yaml.set("contents", serialized);
        yaml.set("effects", new ArrayList<>(player.getActivePotionEffects()));
        try {
            if (!folder.isDirectory() && !folder.mkdirs()) {
                throw new IOException("could not create " + folder);
            }
            yaml.save(file(player.getUniqueId()));
            return true;
        } catch (IOException exception) {
            logger.log(Level.SEVERE, "Could not save the survival inventory of " + player.getName()
                    + " before giving a PvP kit", exception);
            return false;
        }
    }

    /**
     * Puts the stored inventory back and deletes the stash. Anything currently in the inventory
     * (the kit) is replaced. The stash is kept if it cannot be read, so nothing is ever lost.
     */
    public boolean restore(Player player) {
        if (player == null || !has(player.getUniqueId())) {
            return false;
        }

        File file = file(player.getUniqueId());
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        List<String> serialized = yaml.getStringList("contents");
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = new ItemStack[inventory.getSize()];
        try {
            for (int slot = 0; slot < Math.min(contents.length, serialized.size()); slot++) {
                contents[slot] = decode(serialized.get(slot));
            }
        } catch (IOException | ClassNotFoundException | RuntimeException exception) {
            logger.log(Level.SEVERE, "Could not read the stored survival inventory of " + player.getName()
                    + " (" + file.getName() + "); it was kept on disk", exception);
            return false;
        }

        inventory.setContents(contents);
        List<?> effects = yaml.getList("effects", List.of());
        for (Object effect : effects) {
            if (effect instanceof PotionEffect potionEffect) {
                player.addPotionEffect(potionEffect);
            }
        }
        player.updateInventory();
        if (!file.delete()) {
            logger.warning("Could not delete the PvP inventory stash " + file.getName());
        }
        return true;
    }

    private File file(UUID uuid) {
        return new File(folder, uuid + ".yml");
    }

    private static String encode(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return "";
        }
        try {
            return ItemSerializationUtils.serialize(item);
        } catch (IOException exception) {
            throw new IllegalStateException("could not serialize " + item.getType(), exception);
        }
    }

    private static ItemStack decode(String encoded) throws IOException, ClassNotFoundException {
        return encoded == null || encoded.isEmpty() ? null : ItemSerializationUtils.deserialize(encoded);
    }
}
