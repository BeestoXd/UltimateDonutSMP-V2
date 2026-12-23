package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.Order;
import com.bx.ultimateDonutSmp2.models.OrderBatchClaimResult;
import com.bx.ultimateDonutSmp2.models.OrderCatalogEntry;
import com.bx.ultimateDonutSmp2.models.OrderCollectionClaim;
import com.bx.ultimateDonutSmp2.models.OrderUiState;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.SpigotScheduler;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.ModalForm;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.geysermc.floodgate.api.FloodgateApi;

import java.util.List;
import java.util.Locale;

public final class OrdersBedrockManager {

    private final UltimateDonutSmp2 plugin;

    public OrdersBedrockManager(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public boolean isBedrockPlayer(Player player) {
        if (player == null || !enabled()) {
            return false;
        }
        try {
            return FloodgateApi.getInstance().isFloodgatePlayer(player.getUniqueId());
        } catch (Throwable throwable) {
            return false;
        }
    }

    public boolean openMain(Player player) {
        return openMain(player, "");
    }

    public boolean openMain(Player player, String query) {
        return openMain(player, query, "");
    }

    /** A form covers the chat, so the result of what the player just did stands above the list. */
    private boolean openMain(Player player, String query, String notice) {
        if (!isBedrockPlayer(player)) {
            return false;
        }
        OrdersManager manager = plugin.getOrdersManager();
        OrderUiState state = manager.getUiState(player.getUniqueId());
        String normalizedQuery = query == null ? "" : query.trim();
        List<Order> orders = manager.getActiveOrders(state.sort(), state.filter()).stream()
                .filter(order -> matches(order, normalizedQuery))
                .limit(maxResults())
                .toList();

        SimpleForm.Builder form = SimpleForm.builder()
                .title(text("ORDERS.BEDROCK.MAIN.TITLE", "Orders"))
                .content(notice + (normalizedQuery.isBlank()
                        ? text("ORDERS.BEDROCK.MAIN.CONTENT", "Browse open orders.")
                        : text("ORDERS.BEDROCK.MAIN.SEARCHING", "Search: {query}", "{query}", normalizedQuery)))
                .button(text("ORDERS.BEDROCK.BUTTON.SEARCH", "Search"))
                .button(text("ORDERS.BEDROCK.BUTTON.NEW", "New Order"))
                .button(text("ORDERS.BEDROCK.BUTTON.MY", "My Orders"))
                .button(text("ORDERS.BEDROCK.BUTTON.COLLECT", "Collect"));
        for (Order order : orders) {
            form.button(orderButton(order));
        }
        form.validResultHandler(response -> schedule(player, () -> {
            int button = response.clickedButtonId();
            if (button == 0) {
                openSearch(player, normalizedQuery);
            } else if (button == 1) {
                openItemSelection(player, "");
            } else if (button == 2) {
                openMyOrders(player);
            } else if (button == 3) {
                openCollect(player);
            } else {
                int orderIndex = button - 4;
                if (orderIndex >= 0 && orderIndex < orders.size()) {
                    openOrder(player, orders.get(orderIndex));
                }
            }
        }));
        return send(player, form.build());
    }

    public boolean openMyOrders(Player player) {
        return openMyOrders(player, "");
    }

    private boolean openMyOrders(Player player, String notice) {
        if (!isBedrockPlayer(player)) {
            return false;
        }
        OrderUiState state = plugin.getOrdersManager().getUiState(player.getUniqueId());
        List<Order> orders = plugin.getOrdersManager()
                .getOrdersForOwner(player.getUniqueId(), state.sort()).stream()
                .limit(maxResults())
                .toList();
        SimpleForm.Builder form = SimpleForm.builder()
                .title(text("ORDERS.BEDROCK.MY.TITLE", "My orders"))
                .content(notice + text("ORDERS.BEDROCK.MY.CONTENT", "Select an order to manage it."))
                .button(text("ORDERS.BEDROCK.BUTTON.BACK", "Back"))
                .button(text("ORDERS.BEDROCK.BUTTON.NEW", "New Order"));
        for (Order order : orders) {
            form.button(orderButton(order));
        }
        form.validResultHandler(response -> schedule(player, () -> {
            int button = response.clickedButtonId();
            if (button == 0) {
                openMain(player);
            } else if (button == 1) {
                openItemSelection(player, "");
            } else {
                int index = button - 2;
                if (index >= 0 && index < orders.size()) {
                    openOwnerActions(player, orders.get(index));
                }
            }
        }));
        return send(player, form.build());
    }

    public boolean openCollect(Player player) {
        if (!isBedrockPlayer(player)) {
            return false;
        }
        List<OrderCollectionClaim> claims = plugin.getOrdersManager()
                .getUnclaimedClaims(player.getUniqueId()).stream()
                .limit(maxResults())
                .toList();
        SimpleForm.Builder form = SimpleForm.builder()
                .title(text("ORDERS.BEDROCK.COLLECT.TITLE", "Collect"))
                .content(text("ORDERS.BEDROCK.COLLECT.CONTENT", "Pending claims: {count}",
                        "{count}", String.valueOf(claims.size())))
                .button(text("ORDERS.BEDROCK.BUTTON.BACK", "Back"))
                .button(text("ORDERS.BEDROCK.BUTTON.COLLECT_ALL", "Collect All"))
                .button(text("ORDERS.BEDROCK.BUTTON.DROP_ITEMS", "Drop Item Claims"));
        for (OrderCollectionClaim claim : claims) {
            form.button(claim.refundClaim()
                    ? text("ORDERS.BEDROCK.CLAIM.REFUND", "Refund #{order}: {amount}",
                    "{order}", String.valueOf(claim.orderId()),
                    "{amount}", plugin.getCurrencyManager().formatMoney(claim.moneyAmount()))
                    : text("ORDERS.BEDROCK.CLAIM.ITEM", "Order #{order}: {item}",
                    "{order}", String.valueOf(claim.orderId()),
                    "{item}", plugin.getOrdersManager().describeItem(claim.item())));
        }
        form.validResultHandler(response -> schedule(player, () -> {
            int button = response.clickedButtonId();
            if (button == 0) {
                openMain(player);
            } else if (button == 1) {
                var result = plugin.getOrdersManager().claimBatch(player, 0L, false);
                playCollectResult(player, result, false);
                openCollect(player);
            } else if (button == 2) {
                var result = plugin.getOrdersManager().claimBatch(player, 0L, true);
                playCollectResult(player, result, true);
                openCollect(player);
            } else {
                int index = button - 3;
                if (index >= 0 && index < claims.size()) {
                    var claim = claims.get(index);
                    var result = plugin.getOrdersManager().claim(player, claim.id());
                    plugin.getOrdersManager().playSound(player, result.success()
                            ? (claim.refundClaim() ? "ORDERS.REFUND" : "ORDERS.COLLECT")
                            : "ORDERS.FAIL");
                    openCollect(player);
                }
            }
        }));
        return send(player, form.build());
    }

    private void openSearch(Player player, String currentQuery) {
        CustomForm.Builder form = CustomForm.builder()
                .title(text("ORDERS.BEDROCK.SEARCH.TITLE", "Search orders"))
                .input(text("ORDERS.BEDROCK.SEARCH.INPUT", "Item, owner, or category"), "", currentQuery);
        form.validResultHandler(response ->
                schedule(player, () -> {
                    plugin.getOrdersManager().playSound(player, "ORDERS.SEARCH");
                    openMain(player, response.asInput(0));
                }));
        form.closedResultHandler(() -> schedule(player, () -> openMain(player, currentQuery)));
        send(player, form.build());
    }

    private void openItemSelection(Player player, String query) {
        List<OrderCatalogEntry> entries = plugin.getOrdersManager()
                .searchCatalogEntries(query).stream()
                .limit(maxResults())
                .toList();
        SimpleForm.Builder form = SimpleForm.builder()
                .title(text("ORDERS.BEDROCK.ITEMS.TITLE", "select item"))
                .content(query.isBlank()
                        ? text("ORDERS.BEDROCK.ITEMS.CONTENT", "Choose the item to order.")
                        : text("ORDERS.BEDROCK.MAIN.SEARCHING", "Search: {query}", "{query}", query))
                .button(text("ORDERS.BEDROCK.BUTTON.BACK", "Back"))
                .button(text("ORDERS.BEDROCK.BUTTON.SEARCH", "Search Items"));
        for (OrderCatalogEntry entry : entries) {
            form.button(entry.displayName() + "\n" + plugin.getOrdersManager().prettifyCategory(entry.categoryKey()));
        }
        form.validResultHandler(response -> schedule(player, () -> {
            int button = response.clickedButtonId();
            if (button == 0) {
                openMain(player);
            } else if (button == 1) {
                openItemSearch(player, query);
            } else {
                int index = button - 2;
                if (index >= 0 && index < entries.size()) {
                    openNewOrder(player, entries.get(index), "", "", "");
                }
            }
        }));
        send(player, form.build());
    }

    private void openItemSearch(Player player, String currentQuery) {
        CustomForm.Builder form = CustomForm.builder()
                .title(text("ORDERS.BEDROCK.ITEM_SEARCH.TITLE", "Search items"))
                .input(text("ORDERS.BEDROCK.SEARCH.INPUT", "Item or category"), "", currentQuery);
        form.validResultHandler(response ->
                schedule(player, () -> openItemSelection(player, response.asInput(0))));
        form.closedResultHandler(() -> schedule(player, () -> openItemSelection(player, currentQuery)));
        send(player, form.build());
    }

    private void openNewOrder(
            Player player,
            OrderCatalogEntry entry,
            String typedAmount,
            String typedPrice,
            String notice
    ) {
        CustomForm.Builder form = CustomForm.builder()
                .title(text("ORDERS.BEDROCK.NEW.TITLE", "New order"))
                .input(notice + entry.displayName() + "\n" + text("ORDERS.BEDROCK.NEW.AMOUNT", "Amount"), "64", typedAmount)
                .input(text("ORDERS.BEDROCK.NEW.PRICE", "Price each"), "5k", typedPrice);
        form.validResultHandler(response -> {
            String amount = typed(response, 0);
            String price = typed(response, 1);
            schedule(player, () -> createOrder(player, entry, amount, price));
        });
        form.closedResultHandler(() -> schedule(player, () -> openItemSelection(player, "")));
        send(player, form.build());
    }

    private void createOrder(Player player, OrderCatalogEntry entry, String typedAmount, String typedPrice) {
        OrdersManager manager = plugin.getOrdersManager();
        OrdersManager.NumberInput amount = manager.readQuantity(typedAmount);
        OrdersManager.NumberInput price = manager.readPriceEach(typedPrice);
        String problem = amount.problem() != null ? amount.problem() : price.problem();
        if (problem == null) {
            OrdersManager.NewOrderSession session = manager.getOrCreateNewOrderSession(player.getUniqueId());
            session.setChosenItem(entry.createPreviewItem());
            session.setCategoryKey(entry.categoryKey());
            session.setAmount((int) amount.value());
            session.setPriceEach(price.value());
            OrdersManager.CreateOrderResult result = manager.createOrder(player);
            if (result.success()) {
                manager.playSound(player, "ORDERS.CREATE");
                openMyOrders(player, done(text("ORDERS.BEDROCK.NEW.SUCCESS", "Order created.")));
                return;
            }
            problem = manager.createFailureMessage(result);
        }
        manager.playSound(player, "ORDERS.FAIL");
        openNewOrder(player, entry, typedAmount, typedPrice, problem(problem));
    }

    private void openOrder(Player player, Order order) {
        if (order.ownerUuid().equals(player.getUniqueId())) {
            openOwnerActions(player, order);
        } else {
            openDelivery(player, order, "", "");
        }
    }

    private void openDelivery(Player player, Order order, String typedAmount, String notice) {
        CustomForm.Builder form = CustomForm.builder()
                .title(text("ORDERS.BEDROCK.DELIVERY.TITLE", "Deliver items"))
                .input(notice + orderButton(order) + "\n" + text("ORDERS.BEDROCK.DELIVERY.AMOUNT", "Amount (max {max})",
                        "{max}", String.valueOf(order.remainingQuantity())), "64", typedAmount);
        form.validResultHandler(response -> {
            String amount = typed(response, 0);
            schedule(player, () -> deliver(player, order, amount));
        });
        form.closedResultHandler(() -> schedule(player, () -> openMain(player)));
        send(player, form.build());
    }

    private void deliver(Player player, Order order, String typedAmount) {
        OrdersManager manager = plugin.getOrdersManager();
        OrdersManager.NumberInput amount = manager.readQuantity(typedAmount);
        String problem = amount.problem();
        if (problem == null) {
            OrdersManager.DeliverOrderResult result =
                    manager.deliverFromInventory(player, order.id(), (int) amount.value());
            if (result.success()) {
                manager.playSound(player, "ORDERS.DELIVER");
                openMain(player, "", done(text(
                        "ORDERS.BEDROCK.DELIVERY.SUCCESS",
                        "Delivered {amount} items for {payout}.",
                        "{amount}", String.valueOf(result.deliveredQuantity()),
                        "{payout}", plugin.getCurrencyManager().formatMoney(result.payout())
                )));
                return;
            }
            problem = manager.deliveryFailureMessage(result);
        }
        manager.playSound(player, "ORDERS.FAIL");
        openDelivery(player, order, typedAmount, problem(problem));
    }

    private void openOwnerActions(Player player, Order order) {
        if (order == null) {
            openMyOrders(player);
            return;
        }
        SimpleForm.Builder form = SimpleForm.builder()
                .title(text("ORDERS.BEDROCK.ORDER.TITLE", "Order #{id}",
                        "{id}", String.valueOf(order.id())))
                .content(orderButton(order))
                .button(text("ORDERS.BEDROCK.BUTTON.BACK", "Back"))
                .button(text("ORDERS.BEDROCK.BUTTON.COLLECT_ORDER", "Collect This Order"))
                .button(text("ORDERS.BEDROCK.BUTTON.DROP_ORDER", "Drop This Order"))
                .button(text("ORDERS.BEDROCK.BUTTON.CANCEL_ORDER", "Cancel Order"));
        form.validResultHandler(response -> schedule(player, () -> {
            if (response.clickedButtonId() == 0) {
                openMyOrders(player);
            } else if (response.clickedButtonId() == 1) {
                playCollectResult(player, plugin.getOrdersManager().claimBatch(player, order.id(), false), false);
                openAfterCollect(player, order.id());
            } else if (response.clickedButtonId() == 2) {
                playCollectResult(player, plugin.getOrdersManager().claimBatch(player, order.id(), true), true);
                openAfterCollect(player, order.id());
            } else if (response.clickedButtonId() == 3) {
                openCancelConfirmation(player, order);
            }
        }));
        send(player, form.build());
    }

    private void openAfterCollect(Player player, long orderId) {
        if (plugin.getOrdersManager().hasUnclaimedItemClaims(player.getUniqueId(), orderId)) {
            openOwnerActions(player, plugin.getOrdersManager().getOrder(orderId));
            return;
        }
        openMyOrders(player);
    }

    private void openCancelConfirmation(Player player, Order order) {
        ModalForm.Builder form = ModalForm.builder()
                .title(text("ORDERS.BEDROCK.CANCEL.TITLE", "Cancel order"))
                .content(text("ORDERS.BEDROCK.CANCEL.CONTENT",
                        "Cancel order #{id}? Remaining money will be refunded.",
                        "{id}", String.valueOf(order.id())))
                .button1(text("ORDERS.BEDROCK.BUTTON.CONFIRM", "Confirm"))
                .button2(text("ORDERS.BEDROCK.BUTTON.BACK", "Back"));
        form.validResultHandler(response -> schedule(player, () -> {
            if (response.clickedFirst()) {
                boolean cancelled = plugin.getOrdersManager().cancelOrder(player, order.id()).success();
                plugin.getOrdersManager().playSound(player, cancelled ? "ORDERS.CANCEL" : "ORDERS.FAIL");
                openMyOrders(player, cancelled
                        ? done(text("ORDERS.BEDROCK.CANCEL.SUCCESS", "Order cancelled."))
                        : problem(text("ORDERS.BEDROCK.CANCEL.FAILED", "Order could not be cancelled.")));
            } else {
                openOwnerActions(player, order);
            }
        }));
        send(player, form.build());
    }

    private String publicOwnerName(Order order) {
        if (order == null) {
            return "";
        }
        return plugin.getHideManager() != null
                ? plugin.getHideManager().publicName(order.ownerUuid(), order.ownerName())
                : (order.ownerName() != null ? order.ownerName() : "");
    }

    private boolean matches(Order order, String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String search = query.toLowerCase(Locale.ROOT);
        return publicOwnerName(order).toLowerCase(Locale.ROOT).contains(search)
                || order.categoryKey().toLowerCase(Locale.ROOT).contains(search)
                || plugin.getOrdersManager().describeItem(order.requestedItem())
                .toLowerCase(Locale.ROOT).contains(search);
    }

    private String orderButton(Order order) {
        return text("ORDERS.BEDROCK.ORDER.BUTTON",
                "#{id} {item} x{remaining}\n{price} each - {owner}",
                "{id}", String.valueOf(order.id()),
                "{item}", plugin.getOrdersManager().describeItem(order.requestedItem()),
                "{remaining}", String.valueOf(order.remainingQuantity()),
                "{price}", plugin.getCurrencyManager().formatMoney(order.priceEach()),
                "{owner}", publicOwnerName(order));
    }

    private boolean send(Player player, Form form) {
        try {
            return FloodgateApi.getInstance().sendForm(player.getUniqueId(), form);
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Could not send Orders Bedrock form to " + player.getName()
                    + ": " + throwable.getMessage());
            return false;
        }
    }

    /** Runs the answer to a form, unless the player isn't allowed to use /orders any more. */
    private void schedule(Player player, Runnable runnable) {
        plugin.getSpigotScheduler().runEntity(player, () -> {
            if (player.isOnline() && SpigotScheduler.mayRunCommand(player, "orders")) {
                runnable.run();
            }
        });
    }

    private String done(String message) {
        return "§a" + plain(message) + "§r\n\n";
    }

    private String problem(String message) {
        return "§c" + plain(message) + "§r\n\n";
    }

    private static String typed(CustomFormResponse response, int index) {
        String typed = response.asInput(index);
        return typed == null ? "" : typed.trim();
    }

    private void playCollectResult(Player player, OrderBatchClaimResult result, boolean dropItems) {
        if (result == null || (result.itemClaims() <= 0 && result.refundClaims() <= 0)) {
            plugin.getOrdersManager().playSound(player, "ORDERS.FAIL");
            return;
        }
        if (dropItems && result.itemClaims() > 0) {
            plugin.getOrdersManager().playSound(player, "ORDERS.DROP");
            return;
        }
        if (result.itemClaims() <= 0 && result.refundClaims() > 0) {
            plugin.getOrdersManager().playSound(player, "ORDERS.REFUND");
            return;
        }
        plugin.getOrdersManager().playSound(player, "ORDERS.COLLECT");
    }

    private String text(String path, String fallback, String... placeholders) {
        return plain(plugin.getLanguageManager().text(path, null, fallback, placeholders));
    }

    private String plain(String value) {
        return ColorUtils.strip(value);
    }

    private int maxResults() {
        return Math.max(5, Math.min(50,
                plugin.getConfigManager().getOrders().getInt("BEDROCK.MAX_RESULTS", 20)));
    }

    private boolean enabled() {
        return plugin.getConfigManager().getOrders().getBoolean("BEDROCK.ENABLED", true)
                && plugin.getServer().getPluginManager().isPluginEnabled("floodgate");
    }
}
