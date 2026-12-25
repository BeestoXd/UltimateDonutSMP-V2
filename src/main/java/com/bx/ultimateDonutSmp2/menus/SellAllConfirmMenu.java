package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class SellAllConfirmMenu extends BaseMenu {

    private final String path;

    public SellAllConfirmMenu(UltimateDonutSmp2 plugin) {
        this(plugin, "SELLALL-CONFIRM-MENU");
    }

    protected SellAllConfirmMenu(UltimateDonutSmp2 plugin, String path) {
        super(
                plugin,
                plugin.getConfigManager().getMenus().getString(path + ".TITLE", "&8Confirm sell all"),
                plugin.getConfigManager().getMenus().getInt(path + ".SIZE", 27)
        );
        this.path = path;
    }

    /** Fills in the placeholders of a text in this menu. */
    protected String fillIn(Player player, String text) {
        return text;
    }

    /** @return what the player got for it, 0 if nothing was sold */
    protected double sell(Player player) {
        return plugin.getShopManager().sellInventory(player);
    }

    @Override
    public void build(Player player) {
        clear();
        fill(path, Material.GRAY_STAINED_GLASS_PANE);

        FileConfiguration menus = plugin.getConfigManager().getMenus();

        button(player, menus, ".DECLINE-BUTTON", 11, "RED_STAINED_GLASS_PANE", "&cCancel");
        button(player, menus, ".INFO-BUTTON", 13, "CHEST", "&eSell all items");
        button(player, menus, ".ACCEPT-BUTTON", 15, "LIME_STAINED_GLASS_PANE", "&aConfirm");
    }

    private void button(Player player, FileConfiguration menus, String key, int slot, String material, String title) {
        String button = path + key;
        set(
                menus.getInt(button + ".SLOT", slot),
                ItemUtils.createItem(
                        ItemUtils.parseMaterial(menus.getString(button + ".MATERIAL", material)),
                        fillIn(player, menus.getString(button + ".TITLE", title)),
                        menus.getStringList(button + ".LORE").stream().map(line -> fillIn(player, line)).toList()
                )
        );
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        FileConfiguration menus = plugin.getConfigManager().getMenus();
        int cancelSlot = menus.getInt(path + ".DECLINE-BUTTON.SLOT", 11);
        int confirmSlot = menus.getInt(path + ".ACCEPT-BUTTON.SLOT", 15);

        if (slot != cancelSlot && slot != confirmSlot) {
            return;
        }

        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
        player.closeInventory();

        if (slot == confirmSlot) {
            double total = sell(player);
            if (total <= 0) {
                player.sendMessage(ColorUtils.toComponent(
                        plugin.getConfigManager().getMessage("WORTH.NOTHING-TO-SELL", "&cNobody buys this item.")));
            }
        }
    }
}
