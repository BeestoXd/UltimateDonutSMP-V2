package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogSupport;
import com.bx.ultimateDonutSmp2.managers.BedrockScreens;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public abstract class BaseMenu implements InventoryHolder {

    protected final UltimateDonutSmp2 plugin;
    protected Inventory inventory;

    public BaseMenu(UltimateDonutSmp2 plugin, String title, int size) {
        this.plugin = plugin;
        this.inventory = Bukkit.getServer() != null ? Bukkit.createInventory(this, size, ColorUtils.toComponent(title)) : null;
    }

    public BaseMenu(UltimateDonutSmp2 plugin, String title, org.bukkit.event.inventory.InventoryType type) {
        this.plugin = plugin;
        this.inventory = Bukkit.getServer() != null ? Bukkit.createInventory(this, type, ColorUtils.toComponent(title)) : null;
    }

    public abstract void build(Player player);

    /** Override this to handle clicks with click-type awareness. */
    public void handleClick(int slot, Player player, ClickType clickType) {
        handleClick(slot, player); // default: delegate to simple version
    }

    /** Legacy simple click handler — override if you don't need click type. */
    public void handleClick(int slot, Player player) {}

    public void onClose(Player player) {}

    public void open(Player player) {
        Viewer.run(player, () -> buildAndShow(player));
    }

    private void buildAndShow(Player player) {
        if (player != null) {
            DialogSupport.forget(player.getUniqueId());
        }
        MenuNavigationTracker tracker = plugin != null ? plugin.getMenuNavigationTracker() : null;
        if (tracker != null) {
            tracker.recordOpen(player, this);
            tracker.setTransitioning(player.getUniqueId(), true);
        }
        try {
            build(player);
            show(player);
        } finally {
            if (tracker != null) {
                tracker.setTransitioning(player.getUniqueId(), false);
            }
        }
    }

    /**
     * Puts the chest on the player's screen. For a Bedrock player that can take half a second, so
     * whatever needs the menu to be visible belongs into {@link #onShown(Player)}.
     */
    protected final void show(Player player) {
        BedrockScreens screens = plugin == null ? null : plugin.getBedrockScreens();
        if (screens == null || !screens.defer(player, this)) {
            showNow(player);
        }
    }

    /** For {@link BedrockScreens}, which decides when. Everything else calls {@link #open(Player)}. */
    public final void showNow(Player player) {
        player.openInventory(inventory);
        onShown(player);
    }

    /** Called when the menu has appeared on the player's screen. */
    protected void onShown(Player player) {}

    /** Whether this menu is on the player's screen, or about to be. */
    protected final boolean isShownTo(Player player) {
        // Compared by inventory, because asking a chest block for its holder reads the world and Folia
        // only allows that from the region the block is in.
        if (inventory.equals(player.getOpenInventory().getTopInventory())) {
            return true;
        }
        BedrockScreens screens = plugin == null ? null : plugin.getBedrockScreens();
        return screens != null && screens.isWaiting(player, this);
    }

    /** Whether the player is still somewhere in the plugin's menus, or on the way to the next one. */
    protected final boolean isInAnyMenu(Player player) {
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof BaseMenu) {
            return true;
        }
        BedrockScreens screens = plugin == null ? null : plugin.getBedrockScreens();
        return screens != null && screens.isWaiting(player);
    }

    /**
     * Explicitly closes the menu for the player and clears their menu navigation history.
     */
    public void close(Player player) {
        if (player == null) {
            return;
        }
        if (plugin != null && plugin.getMenuNavigationTracker() != null) {
            plugin.getMenuNavigationTracker().clear(player.getUniqueId());
        }
        if (plugin != null && plugin.getBedrockScreens() != null) {
            plugin.getBedrockScreens().discard(player);
        }
        player.closeInventory();
    }

    /**
     * Determines whether another menu is considered the "same screen" (e.g. page turns or refreshes),
     * which replaces the current entry in navigation history rather than pushing a new parent.
     */
    public boolean isSameScreen(BaseMenu other) {
        if (other == null) {
            return false;
        }
        return this.getClass().equals(other.getClass());
    }

    /**
     * Whether Escape may reopen this menu as a parent. One-shot escrow screens return false so a
     * listed item cannot be confirmed or refunded a second time from history.
     */
    public boolean isEscBackTarget() {
        return true;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    protected Material getPlaceholderMaterial(String menuPath, Material defaultMaterial) {
        if (menuPath == null || menuPath.isBlank()) {
            return defaultMaterial;
        }
        org.bukkit.configuration.file.FileConfiguration menus = plugin.getConfigManager().getMenus();
        if (menus == null) {
            return defaultMaterial;
        }
        String configured = menus.getString(menuPath + ".FILLER-MATERIAL");
        if (configured == null || configured.isBlank()) {
            return defaultMaterial;
        }
        return ItemUtils.parseMaterial(configured, defaultMaterial);
    }

    protected void fill(Material material) {
        ItemUtils.fillInventory(inventory, material);
    }

    protected void fill(String menuPath, Material defaultMaterial) {
        fill(getPlaceholderMaterial(menuPath, defaultMaterial));
    }

    protected void set(int slot, ItemStack item) {
        if (slot >= 0 && slot < inventory.getSize()) {
            inventory.setItem(slot, item);
        }
    }

    protected void clear() {
        inventory.clear();
    }

    protected boolean isPlaceholder(ItemStack item) {
        if (item == null) return true;
        return item.getType() == Material.GRAY_STAINED_GLASS_PANE
                || item.getType() == Material.BLACK_STAINED_GLASS_PANE;
    }

    protected void playPageTurn(Player player) {
        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.PAGE-FLIP"));
    }

    protected void playButtonClick(Player player) {
        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
    }
}
