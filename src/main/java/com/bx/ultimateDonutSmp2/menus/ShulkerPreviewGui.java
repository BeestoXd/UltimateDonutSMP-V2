package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.ShulkerBoxSupport;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.function.Consumer;

public class ShulkerPreviewGui extends BaseMenu {

    private final ItemStack shulkerItem;
    private final Consumer<Player> returnAction;

    /** @param returnAction where the back button leads */
    public ShulkerPreviewGui(UltimateDonutSmp2 plugin, ItemStack shulkerItem, Consumer<Player> returnAction) {
        super(plugin, getTitle(plugin, shulkerItem), 54);
        this.shulkerItem = shulkerItem.clone();
        this.returnAction = returnAction;
    }

    private static String getTitle(UltimateDonutSmp2 plugin, ItemStack item) {
        return AuctionHouseMenuSupport.configText(
                plugin,
                "GUI.SHULKER_PREVIEW.TITLE",
                "&8Preview: {item}",
                "{item}", plugin.getAuctionHouseManager().describeItem(item)
        );
    }

    @Override
    public void build(Player player) {
        clear();
        fill("SHULKER-PREVIEW-MENU", Material.GRAY_STAINED_GLASS_PANE);

        List<ItemStack> contents = ShulkerBoxSupport.getContents(shulkerItem);
        for (int i = 0; i < 27 && i < contents.size(); i++) {
            ItemStack current = contents.get(i);
            if (current != null) {
                current = current.clone();
                if (plugin.getAmethystToolsManager().isAmethystTool(current)) {
                    plugin.getAmethystToolsManager().updateLoreCountdown(current);
                }
                set(i, current);
            }
        }

        set(AuctionHouseMenuSupport.slot(plugin, "GUI.SHULKER_PREVIEW.BACK", 49),
                AuctionHouseMenuSupport.control(
                        plugin,
                        "GUI.SHULKER_PREVIEW.BACK",
                        Material.ARROW,
                        "&fBack to auction",
                        List.of("&7Return to the auction browser")
                ));
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        if (slot == AuctionHouseMenuSupport.slot(plugin, "GUI.SHULKER_PREVIEW.BACK", 49)) {
            AuctionHouseSounds.click(player, plugin);
            plugin.getAuctionHouseManager().startNavigating(player.getUniqueId());
            returnAction.accept(player);
        }
    }

    @Override
    public void onClose(Player player) {
        plugin.getAuctionHouseManager().stopNavigating(player.getUniqueId());
    }
}
