package com.bx.ultimateDonutSmp2.utils;

import com.comphenix.protocol.reflect.EquivalentConverter;
import com.comphenix.protocol.wrappers.BukkitConverters;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.function.Supplier;

/** What the installed ProtocolLib can do on the Minecraft version of this server. */
public final class ProtocolLibSupport {

    private static Boolean readsItems;

    private ProtocolLibSupport() {
    }

    /**
     * ProtocolLib 5.4.0 looks for a method that Minecraft 26.4 no longer has. From then on it throws
     * for every packet with an item in it, so this is tried out once before anything listens to them.
     */
    public static synchronized boolean readsItems() {
        if (readsItems == null) {
            readsItems = works(() -> {
                EquivalentConverter<ItemStack> items = BukkitConverters.getItemStackConverter();
                return items.getSpecific(items.getGeneric(new ItemStack(Material.STONE)));
            });
        }
        return readsItems;
    }

    /** The dev build comes as two files. The one for Paper has no plugin.yml, so Spigot can't load it. */
    public static String neededFile() {
        return fileFor(works(() -> {
            try {
                return Class.forName("io.papermc.paper.plugin.configuration.PluginMeta");
            } catch (ClassNotFoundException e) {
                return null;
            }
        }));
    }

    static String fileFor(boolean paper) {
        return paper
                ? "ProtocolLib.jar from https://github.com/dmulloy2/ProtocolLib/releases/tag/dev-build"
                : "ProtocolLib-Spigot.jar from https://ci.dmulloy2.net/job/ProtocolLib/";
    }

    static boolean works(Supplier<?> attempt) {
        try {
            return attempt.get() != null;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }
}
