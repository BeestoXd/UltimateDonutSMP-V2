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
 * <p>In {@link SellMode#CONFIRM} mode, items sit in the grid until the player clicks the sell
 * button, or closes the menu if {@code SELL-ON-CLOSE} is enabled. In {@link SellMode#AUTO} mode,
 * the button is omitted so all 54 slots accept items, and sellable stacks sell as soon as they land
 * in the grid. Category multiplier progress lives on {@code /sellmulti}.
 */
public class SellMenu extends BaseMenu {

    public enum SellMode {
        CONFIRM,
        AUTO;

        public static SellMode parse(String configured) {
            if (configured != null && configured.trim().equalsIgnoreCase("auto")) {
                return AUTO;
            }
            return CONFIRM;
        }
    }

    private static final int SIZE = 54;
    private static final int DEFAULT_SELL_BUTTON_SLOT = 53;
    private static final long REFRESH_DELAY_TICKS = 1L;

    private final SellMode mode;
    private final int sellButtonSlot;
    private final int sellableSlotCount;
    private boolean refreshScheduled;
    private boolean asking;
    private ItemStack[] lastAutoChecked;

    public SellMenu(UltimateDonutSmp2 plugin) {
        super(plugin, plugin.getConfigManager().getMenus().getString(
                "SELL-CHEST-MENU.TITLE",
                "&8Put in what you want to sell"
        ), SIZE);
        this.mode = resolveMode(plugin);
        if (this.mode == SellMode.AUTO) {
            this.sellButtonSlot = -1;
            this.sellableSlotCount = SIZE;
        } else {
            this.sellButtonSlot = resolveSellButtonSlot(plugin);
            this.sellableSlotCount = this.sellButtonSlot;
        }
    }

    @Override
    public void build(Player player) {
        clear();
        asking = false;
        lastAutoChecked = null;
        if (mode == SellMode.CONFIRM) {
            refreshSellButton(player);
        }
    }

    /** Redraws the sell button so its label matches what is currently in the grid. */
    private void refreshSellButton(Player player) {
        if (mode != SellMode.CONFIRM) {
            return;
        }
        FileConfiguration menus = plugin.getConfigManager().getMenus();
        double worth = plugin.getShopManager().previewSellWorth(player, inventory, 0, sellableSlotCount);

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
        if (mode != SellMode.CONFIRM || slot != sellButtonSlot) {
            return;
        }

        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
        List<ItemStack> boxes = plugin.getShopManager().shulkersToAskAbout(player, stacks());
        ShopManager.SellResult result = sell(player, boxes);
        if (!boxes.isEmpty()) {
            asking = true;
            openShulkerConfirm(player, boxes);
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
                player, inventory, 0, sellableSlotCount,
                item -> askedAbout.isEmpty() || !ShopManager.isFullShulker(item),
                EconomyReason.SELL_PAYOUT, true);
        for (int slot = 0; slot < sellableSlotCount; slot++) {
            if (ItemContents.hasAny(before[slot]) && !before[slot].equals(inventory.getItem(slot))) {
                giveBack(player, slot);
            }
        }
        return result;
    }

    /** Copies of what is in the grid. */
    private ItemStack[] stacks() {
        ItemStack[] stacks = new ItemStack[sellableSlotCount];
        for (int slot = 0; slot < sellableSlotCount; slot++) {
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

        // A click in the player's own inventory can shift items into the grid, so the total
        // (or auto-sell pass) still has to run even though the top inventory was not clicked.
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
        // SELL-CHEST-MENU.SELL-ON-CLOSE (#277) in confirm mode, or pending items placed on the
        // closing tick in auto mode: sell what is sellable before handing the rest back.
        List<ItemStack> boxes = List.of();
        boolean sellOnClose = mode == SellMode.AUTO
                || plugin.getConfigManager().getMenus().getBoolean("SELL-CHEST-MENU.SELL-ON-CLOSE", false);
        if (!asking && sellOnClose
                && plugin.getShopManager().previewSellWorth(player, inventory, 0, sellableSlotCount) > 0D) {
            boxes = plugin.getShopManager().shulkersToAskAbout(player, stacks());
            sell(player, boxes);
        }
        for (int slot = 0; slot < sellableSlotCount; slot++) {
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
                openShulkerConfirm(player, boxes);
            }
        }, 1L);
    }

    void openShulkerConfirm(Player player, List<ItemStack> boxes) {
        new SellShulkersConfirmMenu(plugin, boxes).open(player);
    }

    /**
     * The click event fires before the item actually lands in the slot, so the grid is read a
     * tick later. One pending pass at a time is enough for a burst of shift-clicks.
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
            if (mode == SellMode.AUTO) {
                processAutoSell(player);
            } else {
                refreshSellButton(player);
                player.updateInventory();
            }
        }, REFRESH_DELAY_TICKS);
    }

    /** Sells any newly placed sellable items right away while leaving unsellable stacks intact. */
    void processAutoSell(Player player) {
        if (asking) {
            return;
        }
        ItemStack[] current = stacks();
        if (!hasAddedOrChangedItem(lastAutoChecked, current)) {
            lastAutoChecked = current;
            return;
        }

        List<ItemStack> boxes = plugin.getShopManager().shulkersToAskAbout(player, current);
        ShopManager.SellResult result = sell(player, boxes);
        if (!boxes.isEmpty()) {
            asking = true;
            lastAutoChecked = null;
            openShulkerConfirm(player, boxes);
            return;
        }
        if (result.status() == ShopManager.SellStatus.NO_SELLABLE_ITEMS) {
            player.sendMessage(ColorUtils.toComponent(
                    plugin.getConfigManager().getMessageOrDefault("WORTH.NOTHING-TO-SELL", "&cNobody buys this item.")
            ));
        }
        lastAutoChecked = stacks();
        player.updateInventory();
    }

    static boolean hasAddedOrChangedItem(ItemStack[] previous, ItemStack[] current) {
        for (int slot = 0; slot < current.length; slot++) {
            ItemStack now = current[slot];
            if (now == null || now.getType().isAir()) {
                continue;
            }
            ItemStack prev = previous != null && slot < previous.length ? previous[slot] : null;
            if (prev != null && !prev.getType().isAir()
                    && (now.equals(prev) || (prev.isSimilar(now) && now.getAmount() <= prev.getAmount()))) {
                continue;
            }
            return true;
        }
        return false;
    }

    public SellMode getMode() {
        return mode;
    }

    /** Slots 0 until this index hold the player's own items, so they keep their worth line. */
    public int getSellableSlotCount() {
        return sellableSlotCount;
    }

    private boolean isSellableSlot(int slot) {
        return slot >= 0 && slot < sellableSlotCount;
    }

    static SellMode resolveMode(UltimateDonutSmp2 plugin) {
        return SellMode.parse(plugin.getConfigManager().getMenus().getString("SELL-CHEST-MENU.MODE", "confirm"));
    }

    /** Everything before the button is sellable in confirm mode, so the slot doubles as the grid size. */
    static int resolveSellButtonSlot(UltimateDonutSmp2 plugin) {
        int configured = plugin.getConfigManager().getMenus()
                .getInt("SELL-CHEST-MENU.SELL-NOW-BUTTON.SLOT", DEFAULT_SELL_BUTTON_SLOT);
        return clampSellButtonSlot(configured);
    }

    static int clampSellButtonSlot(int configured) {
        return configured < 1 || configured >= SIZE ? DEFAULT_SELL_BUTTON_SLOT : configured;
    }
}
