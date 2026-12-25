package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.managers.ShopManager;
import com.bx.ultimateDonutSmp2.models.EconomyReason;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemContents;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * The sell grid.
 *
 * <p>Items sit in the grid until the player clicks the sell button, or closes the menu if the server
 * sells on close. The button's label carries the running total, so a player always sees the price
 * before agreeing to it. Category multiplier progress lives on {@code /sellmulti}.
 */
public class SellMenu extends BaseMenu {

    private static final int SIZE = 54;
    private static final int DEFAULT_SELL_BUTTON_SLOT = 53;
    private static final long REFRESH_DELAY_TICKS = 1L;

    private final int sellButtonSlot;
    private boolean refreshScheduled;
    private boolean asking;

    public SellMenu(UltimateDonutSmp2 plugin) {
        super(plugin, plugin.getConfigManager().getMenus().getString(
                "SELL-CHEST-MENU.TITLE",
                "&8Put in what you want to sell"
        ), SIZE);
        this.sellButtonSlot = resolveSellButtonSlot(plugin);
    }

    @Override
    public void build(Player player) {
        clear();
        asking = false;
        refreshSellButton(player);
    }

    /** Redraws the sell button so its label matches what is currently in the grid. */
    private void refreshSellButton(Player player) {
        FileConfiguration menus = plugin.getConfigManager().getMenus();
        double worth = plugin.getShopManager().previewSellWorth(player, inventory, 0, sellButtonSlot);

        Material material = ItemUtils.parseMaterial(
                menus.getString("SELL-CHEST-MENU.SELL-NOW-BUTTON.MATERIAL", "LIME_STAINED_GLASS_PANE"));
        String title = applyWorth(menus.getString("SELL-CHEST-MENU.SELL-NOW-BUTTON.TITLE", "&#00FC00$ &f{worth}"), worth);
        List<String> lore = menus.getStringList("SELL-CHEST-MENU.SELL-NOW-BUTTON.LORE");
        if (lore.isEmpty()) {
            lore = List.of("&7Sell everything in here");
        }
        lore = lore.stream().map(line -> applyWorth(line, worth)).toList();

        set(sellButtonSlot, ItemUtils.createItem(material, title, lore));
    }

    private String applyWorth(String text, double worth) {
        if (text == null) {
            return "";
        }
        String compact = plugin.getCurrencyManager()
                .formatCompactAmount(CurrencyManager.CurrencyType.MONEY, worth);
        String formatted = plugin.getCurrencyManager().formatMoney(worth);
        return ShopManager.applySellPricePlaceholders(text, compact, formatted)
                .replace("{worth_full}", formatted)
                .replace("{worth}", compact);
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        if (slot != sellButtonSlot) {
            return;
        }

        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
        List<ItemStack> boxes = plugin.getShopManager().shulkersToAskAbout(player, stacks());
        ShopManager.SellResult result = sell(player, boxes);
        if (!boxes.isEmpty()) {
            asking = true;
            new SellShulkersConfirmMenu(plugin, boxes).open(player);
            return;
        }
        if (result.status() == ShopManager.SellStatus.NO_SELLABLE_ITEMS) {
            player.sendMessage(ColorUtils.toComponent(
                    plugin.getConfigManager().getMessageOrDefault("WORTH.NOTHING-TO-SELL", "&cNobody buys this item.")
            ));
        }
        refreshSellButton(player);
        player.updateInventory();
    }

    /**
     * Sells the grid without the boxes the player is asked about, and hands back whatever was emptied
     * by that. It would be for sale itself if it stayed in here.
     */
    private ShopManager.SellResult sell(Player player, List<ItemStack> askedAbout) {
        ItemStack[] before = stacks();
        ShopManager.SellResult result = plugin.getShopManager().sellInventoryContents(
                player, inventory, 0, sellButtonSlot,
                item -> askedAbout.isEmpty() || !ShopManager.isFullShulker(item),
                EconomyReason.SELL_PAYOUT, true);
        for (int slot = 0; slot < sellButtonSlot; slot++) {
            if (ItemContents.hasAny(before[slot]) && !before[slot].equals(inventory.getItem(slot))) {
                giveBack(player, slot);
            }
        }
        return result;
    }

    /** Copies of what is in the grid. */
    private ItemStack[] stacks() {
        ItemStack[] stacks = new ItemStack[sellButtonSlot];
        for (int slot = 0; slot < sellButtonSlot; slot++) {
            ItemStack item = inventory.getItem(slot);
            stacks[slot] = item == null ? null : item.clone();
        }
        return stacks;
    }

    private void giveBack(Player player, int slot) {
        ItemStack item = inventory.getItem(slot);
        if (item == null || item.getType().isAir()) {
            return;
        }
        inventory.setItem(slot, null);
        player.getInventory().addItem(item).values()
                .forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
    }

    public void handleInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.isShiftClick()) {
            plugin.getSpigotScheduler().runEntityLater(player, player::updateInventory, 1L);
        }

        int rawSlot = event.getRawSlot();
        if (rawSlot >= 0 && rawSlot < inventory.getSize()) {
            if (isSellableSlot(rawSlot)) {
                event.setCancelled(false);
                scheduleRefresh(player);
                return;
            }

            event.setCancelled(true);
            handleClick(rawSlot, player, event.getClick());
            return;
        }

        if (event.getClickedInventory() == null) {
            return;
        }

        // A click in the player's own inventory can shift items into the grid, so the total has
        // to be recomputed even though the top inventory was not the one clicked.
        event.setCancelled(false);
        scheduleRefresh(player);
    }

    public void handleInventoryDrag(InventoryDragEvent event) {
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < inventory.getSize() && !isSellableSlot(rawSlot)) {
                event.setCancelled(true);
                return;
            }
        }

        event.setCancelled(false);
        if (event.getWhoClicked() instanceof Player player) {
            scheduleRefresh(player);
        }
    }

    @Override
    public void onClose(Player player) {
        // SELL-CHEST-MENU.SELL-ON-CLOSE (#277): closing the menu sells the grid like the button does.
        // Whatever is not sellable is still handed back below.
        List<ItemStack> boxes = List.of();
        if (!asking && plugin.getConfigManager().getMenus().getBoolean("SELL-CHEST-MENU.SELL-ON-CLOSE", false)
                && plugin.getShopManager().previewSellWorth(player, inventory, 0, sellButtonSlot) > 0D) {
            boxes = plugin.getShopManager().shulkersToAskAbout(player, stacks());
            sell(player, boxes);
        }
        for (int slot = 0; slot < sellButtonSlot; slot++) {
            giveBack(player, slot);
        }
        askAbout(player, boxes);
    }

    /** Asks a tick later, because no menu can open while this one closes. */
    private void askAbout(Player player, List<ItemStack> boxes) {
        if (boxes.isEmpty()) {
            return;
        }
        plugin.getSpigotScheduler().runEntityLater(player, () -> {
            InventoryType open = player.getOpenInventory().getType();
            if (player.isOnline() && !player.isDead()
                    && (open == InventoryType.CRAFTING || open == InventoryType.CREATIVE)) {
                new SellShulkersConfirmMenu(plugin, boxes).open(player);
            }
        }, 1L);
    }

    /**
     * The click event fires before the item actually lands in the slot, so the total is read a
     * tick later. One pending refresh at a time is enough for a burst of shift-clicks.
     */
    private void scheduleRefresh(Player player) {
        if (refreshScheduled) {
            return;
        }

        refreshScheduled = true;
        plugin.getSpigotScheduler().runEntityLater(player, () -> {
            refreshScheduled = false;
            if (!player.isOnline() || !inventory.equals(player.getOpenInventory().getTopInventory())) {
                return;
            }
            refreshSellButton(player);
            player.updateInventory();
        }, REFRESH_DELAY_TICKS);
    }

    /** Slots 0 until this index hold the player's own items, so they keep their worth line. */
    public int getSellableSlotCount() {
        return sellButtonSlot;
    }

    private boolean isSellableSlot(int slot) {
        return slot >= 0 && slot < sellButtonSlot;
    }

    /** Everything before the button is sellable, so the slot doubles as the grid size. */
    static int resolveSellButtonSlot(UltimateDonutSmp2 plugin) {
        int configured = plugin.getConfigManager().getMenus()
                .getInt("SELL-CHEST-MENU.SELL-NOW-BUTTON.SLOT", DEFAULT_SELL_BUTTON_SLOT);
        return clampSellButtonSlot(configured);
    }

    static int clampSellButtonSlot(int configured) {
        return configured < 1 || configured >= SIZE ? DEFAULT_SELL_BUTTON_SLOT : configured;
    }
}
