package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.managers.WorthManager;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Asks before what is inside shulker boxes is sold. The boxes are in the inventory of the player while
 * the question is open, so nothing is lost if it never gets an answer.
 */
public class SellShulkersConfirmMenu extends SellAllConfirmMenu {

    private static final long PRICE_DELAY_TICKS = 10L;

    private final List<ItemStack> boxes;
    private boolean pricedAgain;

    public SellShulkersConfirmMenu(UltimateDonutSmp2 plugin, List<ItemStack> boxes) {
        super(plugin, "SELL-SHULKERS-CONFIRM-MENU");
        this.boxes = boxes.stream().map(plugin.getWorthManager()::stripWorthDisplay).toList();
    }

    /** The first price can come from orders that are out of date, see OrderMatching#previewSale. */
    @Override
    public void build(Player player) {
        super.build(player);
        if (pricedAgain) {
            return;
        }
        pricedAgain = true;
        plugin.getSpigotScheduler().runEntityLater(player, () -> {
            if (player.isOnline() && inventory.equals(player.getOpenInventory().getTopInventory())) {
                build(player);
            }
        }, PRICE_DELAY_TICKS);
    }

    @Override
    protected String fillIn(Player player, String text) {
        double worth = plugin.getShopManager().previewSellWorth(player, boxes.toArray(ItemStack[]::new));
        return text
                .replace("{boxes}", String.valueOf(boxes.size()))
                .replace("{worth_full}", plugin.getCurrencyManager().formatMoney(worth))
                .replace("{worth}", plugin.getCurrencyManager()
                        .formatCompactAmount(CurrencyManager.CurrencyType.MONEY, worth));
    }

    @Override
    protected double sell(Player player) {
        return plugin.getShopManager().sellInventory(player, eachOnce(plugin.getWorthManager(), boxes));
    }

    /** Says yes to every one of these boxes once, so an equal box that was not asked about stays. */
    private static Predicate<ItemStack> eachOnce(WorthManager worthManager, List<ItemStack> boxes) {
        List<ItemStack> wanted = new ArrayList<>(boxes);
        return item -> wanted.remove(worthManager.stripWorthDisplay(item));
    }
}
