package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.BedrockChatPrompt;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.managers.OrdersManager;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.PlayerSettingUtils;
import com.bx.ultimateDonutSmp2.utils.SignInputUtil;
import com.bx.ultimateDonutSmp2.utils.TaxUtils;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class OrdersNewMenu extends BaseMenu {

    public OrdersNewMenu(UltimateDonutSmp2 plugin) {
        super(plugin, plugin.getOrdersManager().getNewOrderTitle(), plugin.getOrdersManager().getNewOrderSize());
    }

    @Override
    public void build(Player player) {
        clear();
        fill("ORDERS-NEW-MENU", Material.GRAY_STAINED_GLASS_PANE);

        OrdersManager manager = plugin.getOrdersManager();
        OrdersManager.NewOrderSession session = manager.getOrCreateNewOrderSession(player.getUniqueId());

        // Slot 10: Cancel
        set(10, ItemUtils.createItem(
                Material.RED_STAINED_GLASS_PANE,
                "&cCancel",
                List.of("&7Click to cancel an item and return")
        ));

        // Slot 12: Item
        ItemStack itemDisplay;
        if (session.getChosenItem() == null) {
            itemDisplay = ItemUtils.createItem(
                    Material.BARRIER,
                    "&bPick an item",
                    List.of("&7Click to select the item you want to order.")
            );
        } else {
            itemDisplay = OrdersMenuSupport.decorateItem(
                    plugin,
                    session.getChosenItem(),
                    manager.describeItem(session.getChosenItem()),
                    List.of(
                            "",
                            LanguageManager.filledIn("&7Category: &f{1}", manager.prettifyCategory(session.getCategoryKey())),
                            "",
                            "&ePick another item"
                    )
            );
        }
        set(12, itemDisplay);

        // Slot 13: Amount
        int amount = session.getAmount();
        ItemStack amountDisplay = ItemUtils.createItem(
                Material.PAPER,
                "&bOrder quantity",
                List.of(
                        LanguageManager.filledIn("&7Current quantity: &e{1}", (amount <= 0 ? LanguageManager.translateBuiltInText("Not set") : amount)),
                        "",
                        "&eClick to set quantity"
                )
        );
        if (amount > 0) {
            amountDisplay.setAmount(Math.max(1, Math.min(64, amount)));
        }
        set(13, amountDisplay);

        // Slot 14: Price
        double priceEach = session.getPriceEach();
        ItemStack priceDisplay = ItemUtils.createItem(
                Material.SUNFLOWER,
                "&bPrice each",
                List.of(
                        LanguageManager.filledIn(
                                "&7Current price: &e{1}",
                                (priceEach <= 0D ? LanguageManager.translateBuiltInText("Not set") : plugin.getCurrencyManager().formatMoney(priceEach))),
                        "",
                        "&eClick to s..."
                )
        );
        // Let's refine description
        List<String> priceLore = new ArrayList<>();
        priceLore.add(LanguageManager.filledIn(
                "&7Current price: &e{1}",
                (priceEach <= 0D ? LanguageManager.translateBuiltInText("Not set") : plugin.getCurrencyManager().formatMoney(priceEach))));
        priceLore.add("");
        priceLore.add("&eClick to set price");
        priceDisplay = ItemUtils.createItem(Material.SUNFLOWER, "&bPrice each", priceLore);
        set(14, priceDisplay);

        // Slot 16: Confirm
        double totalBudget = manager.roundCurrency(amount * priceEach);
        double creationFee = plugin.getConfigManager().getOrders().getDouble("PRICING.ORDER_CREATION_FEE", 0D);
        double tax = TaxUtils.of(totalBudget, manager.getTaxPercent());
        double requiredTotal = totalBudget + tax + creationFee;
        boolean canConfirm = session.getChosenItem() != null && amount > 0 && priceEach > 0D;

        List<String> confirmLore = new ArrayList<>();
        if (!canConfirm) {
            confirmLore.add("&cPlease set item, quantity, and price first.");
        } else {
            confirmLore.add(LanguageManager.filledIn(
                    "&7Total budget: &e{1}",
                    plugin.getCurrencyManager().formatMoney(totalBudget)));
            if (tax > 0D) {
                confirmLore.add(LanguageManager.filledIn(
                        "&7Tax ({1}%): &e{2}",
                        TaxUtils.formatPercent(manager.getTaxPercent()), plugin.getCurrencyManager().formatMoney(tax)));
            }
            confirmLore.add(LanguageManager.filledIn(
                    "&7Creation fee: &e{1}",
                    plugin.getCurrencyManager().formatMoney(creationFee)));
            confirmLore.add(LanguageManager.filledIn(
                    "&7Required total: &e{1}",
                    plugin.getCurrencyManager().formatMoney(requiredTotal)));
            confirmLore.add("");
            confirmLore.add(LanguageManager.filledIn(
                    "&7Current balance: {1}",
                    plugin.getCurrencyManager().formatMoney(plugin.getEconomyManager().getBalance(player))));
            confirmLore.add("");
            confirmLore.add("&aClick to confirm &7(locks budget in escrow)");
        }

        ItemStack confirmDisplay = ItemUtils.createItem(
                canConfirm ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE,
                "&aConfirm order",
                confirmLore
        );
        set(16, confirmDisplay);
    }

    @Override
    public void handleClick(int slot, Player player) {
        OrdersManager manager = plugin.getOrdersManager();
        OrdersManager.NewOrderSession session = manager.getOrCreateNewOrderSession(player.getUniqueId());

        if (slot == 10) {
            OrdersMenuSupport.click(player, plugin);
            manager.clearPendingCreation(player.getUniqueId());
            new OrdersBrowseMenu(plugin, 1, manager.getDefaultSort(), "ALL").open(player);
            return;
        }

        if (slot == 12) {
            OrdersMenuSupport.click(player, plugin);
            manager.openNewOrderItemSelection(player);
            return;
        }

        if (slot == 13) {
            OrdersMenuSupport.click(player, plugin);
            ConfigurationSection config = manager.getSignConfig("AMOUNT_SIGN");
            String itemLabel = session.getChosenItem() == null
                    ? "this order"
                    : manager.describeItem(session.getChosenItem());
            askOrSign(player, BedrockChatPrompt.Kind.AMOUNT, plugin.getConfigManager().getMessageOrDefault(
                    "ORDERS.PROMPT_QUANTITY",
                    "&7Enter the order quantity for &f{item}&7 in chat. type &ccancel&7 to abort.",
                    "{item}", itemLabel
            ), session.getAmount(), config, text -> {
                if (text != null && !text.isBlank()) {
                    OrdersManager.NumberInput quantity = manager.readQuantity(text);
                    if (quantity.problem() == null) {
                        session.setAmount((int) quantity.value());
                    } else {
                        player.sendMessage(ColorUtils.toComponent(quantity.problem()));
                        OrdersMenuSupport.play(player, plugin, "ORDERS.FAIL");
                    }
                }
                new OrdersNewMenu(plugin).open(player);
            });
            return;
        }

        if (slot == 14) {
            OrdersMenuSupport.click(player, plugin);
            ConfigurationSection config = manager.getSignConfig("PRICE_SIGN");
            String itemLabel = session.getChosenItem() == null
                    ? "this order"
                    : manager.describeItem(session.getChosenItem());
            askOrSign(player, BedrockChatPrompt.Kind.PRICE_EACH, plugin.getConfigManager().getMessageOrDefault(
                    "ORDERS.PROMPT_PRICE",
                    "&7Enter the price each for &f{item}&7 in chat. type &ccancel&7 to abort.",
                    "{item}", itemLabel
            ), session.getPriceEach(), config, text -> {
                if (text != null && !text.isBlank()) {
                    OrdersManager.NumberInput price = manager.readPriceEach(text);
                    if (price.problem() == null) {
                        session.setPriceEach(price.value());
                    } else {
                        player.sendMessage(ColorUtils.toComponent(price.problem()));
                        OrdersMenuSupport.play(player, plugin, "ORDERS.FAIL");
                    }
                }
                new OrdersNewMenu(plugin).open(player);
            });
            return;
        }

        if (slot == 16) {
            boolean canConfirm = session.getChosenItem() != null && session.getAmount() > 0 && session.getPriceEach() > 0D;
            if (!canConfirm) {
                OrdersMenuSupport.play(player, plugin, "ORDERS.FAIL");
                return;
            }

            if (!manager.beginAction(player.getUniqueId())) {
                player.sendMessage(ColorUtils.toComponent("&cOrders is still processing your previous action."));
                return;
            }

            try {
                if (manager.isOnClickCooldown(player.getUniqueId())) {
                    player.sendMessage(ColorUtils.toComponent("&cSlow down for a moment."));
                    return;
                }
                manager.updateClickCooldown(player.getUniqueId());

                OrdersManager.CreateOrderResult result = manager.createOrder(player);
                if (!result.success()) {
                    player.sendMessage(ColorUtils.toComponent(manager.createFailureMessage(result)));
                    OrdersMenuSupport.play(player, plugin, "ORDERS.FAIL");
                    return;
                }

                PlayerSettingUtils.sendActionBar(
                        plugin,
                        player,
                        plugin.getConfigManager().getMessageOrDefault(
                                "ORDERS.CREATED",
                                "&7You ordered &a{quantity} {item}",
                                "{order_id}", String.valueOf(result.order().id()),
                                "{quantity}", String.valueOf(result.order().requestedQuantity()),
                                "{item}", manager.describeItem(result.order().requestedItem())
                        )
                );
                OrdersMenuSupport.play(player, plugin, "ORDERS.CREATE");
                new OrdersMyOrdersMenu(plugin, 1, manager.getDefaultSort()).open(player);
            } finally {
                manager.endAction(player.getUniqueId());
            }
        }
    }

    private void askOrSign(
            Player player,
            BedrockChatPrompt.Kind kind,
            String message,
            double current,
            ConfigurationSection config,
            Consumer<String> callback
    ) {
        String value = current > 0D ? NumberUtils.plain(current) : "";
        if (BedrockChatPrompt.askIfBedrock(plugin, player, kind, message, value, callback)) {
            return;
        }
        SignInputUtil.openFromConfig(plugin, player, config, callback);
    }
}
