package com.bx.ultimateDonutSmp2.utils;

import org.bukkit.block.Container;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

/** What is inside an item that can hold others: a shulker box, any other container, or a bundle. */
public final class ItemContents {

    private ItemContents() {
    }

    /** The slots of the item, null if nothing fits into it. */
    public static ItemStack[] of(ItemStack item) {
        ItemMeta meta = item == null || item.getType().isAir() ? null : item.getItemMeta();
        if (meta instanceof BundleMeta bundle) {
            return bundle.getItems().toArray(ItemStack[]::new);
        }
        if (meta instanceof BlockStateMeta block && block.getBlockState() instanceof Container container) {
            return container.getInventory().getContents();
        }
        return null;
    }

    public static boolean hasAny(ItemStack item) {
        return hasAny(of(item));
    }

    public static boolean hasAny(ItemStack[] contents) {
        return contents != null && Arrays.stream(contents).anyMatch(ItemContents::isItem);
    }

    /** A copy of the item with this inside. */
    public static ItemStack with(ItemStack item, ItemStack[] contents) {
        ItemStack copy = item.clone();
        ItemMeta meta = copy.getItemMeta();
        if (meta instanceof BundleMeta bundle) {
            bundle.setItems(Arrays.stream(contents).filter(ItemContents::isItem).toList());
        } else if (meta instanceof BlockStateMeta block && block.getBlockState() instanceof Container container) {
            container.getInventory().setContents(contents);
            block.setBlockState(container);
        }
        copy.setItemMeta(meta);
        return copy;
    }

    private static boolean isItem(ItemStack item) {
        return item != null && !item.getType().isAir();
    }
}
