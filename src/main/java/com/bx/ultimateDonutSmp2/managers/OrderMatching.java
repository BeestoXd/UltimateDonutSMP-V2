package com.bx.ultimateDonutSmp2.managers;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.models.AuctionListing;
import com.bx.ultimateDonutSmp2.models.DeliveryRequest;
import com.bx.ultimateDonutSmp2.models.Order;
import com.bx.ultimateDonutSmp2.models.OrderSort;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ShulkerBoxSupport;
import com.bx.ultimateDonutSmp2.utils.Viewer;
import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.Repairable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.ToDoubleFunction;

/**
 * Brings items and orders together without anybody having to look the order up: what a player sells
 * goes to the order that pays most, a listing goes to orders that pay more than its price, and a new
 * order buys the listings that are cheap enough. Each of the three has its switch under AUTO_MATCH in
 * orders.yml.
 */
public final class OrderMatching {

    /** How old the orders behind a price preview may get. The sale itself always asks the database. */
    private static final long PREVIEW_AGE_MILLIS = 3_000L;
    private static final double EPSILON = 0.000001D;

    private final UltimateDonutSmp2 plugin;
    private final OrdersManager orders;
    private final AtomicBoolean previewLoading = new AtomicBoolean();
    private volatile List<Order> previewOrders = List.of();
    private volatile long previewLoadedAt;

    OrderMatching(UltimateDonutSmp2 plugin, OrdersManager orders) {
        this.plugin = plugin;
        this.orders = orders;
    }

    public boolean sellsToOrders() {
        return isOn("SELL");
    }

    public boolean listsToOrders() {
        return isOn("AUCTION_LISTING");
    }

    public boolean newOrdersBuyListings() {
        return isOn("NEW_ORDER");
    }

    private boolean isOn(String key) {
        return orders.isEnabled() && plugin.getConfigManager().getOrders().getBoolean("AUTO_MATCH." + key, false);
    }

    /** Items for one order, taken from one or more stacks. */
    public record Delivery(long orderId, double priceEach, List<ItemStack> items) {

        public int amount() {
            return items.stream().mapToInt(ItemStack::getAmount).sum();
        }

        public double payout() {
            return Math.round(amount() * priceEach * 100D) / 100D;
        }
    }

    /** @param left what no order wants, slot by slot like the stacks that were asked about */
    public record Plan(List<Delivery> deliveries, ItemStack[] left) {

        public boolean isEmpty() {
            return deliveries.isEmpty();
        }

        public double payout() {
            return deliveries.stream().mapToDouble(Delivery::payout).sum();
        }
    }

    /** @param refused items an order did not take after all, for example because it was filled meanwhile */
    public record Outcome(double paid, int amount, List<ItemStack> refused) {
    }

    /** Which orders take which of these stacks, as things stand now. Changes nothing. */
    public Plan planSale(
            Player seller,
            ItemStack[] stacks,
            boolean openShulkers,
            ToDoubleFunction<ItemStack> serverPriceEach
    ) {
        return plan(seller.getUniqueId(), stacks, openShulkers, serverPriceEach,
                orders.getActiveOrders(OrderSort.MOST_MONEY_PER_ITEM, "ALL"));
    }

    /** The same from orders that are a few seconds old at most, for a price that is shown while clicking. */
    public Plan previewSale(
            Player seller,
            ItemStack[] stacks,
            boolean openShulkers,
            ToDoubleFunction<ItemStack> serverPriceEach
    ) {
        refreshPreview();
        return plan(seller.getUniqueId(), stacks, openShulkers, serverPriceEach, previewOrders);
    }

    /** Loads the orders for the next preview in the background, if the last ones are too old. */
    public void refreshPreview() {
        if (System.currentTimeMillis() - previewLoadedAt < PREVIEW_AGE_MILLIS
                || !previewLoading.compareAndSet(false, true)) {
            return;
        }
        plugin.getSpigotScheduler().runAsync(() -> {
            try {
                previewOrders = orders.getActiveOrders(OrderSort.MOST_MONEY_PER_ITEM, "ALL");
                previewLoadedAt = System.currentTimeMillis();
            } finally {
                previewLoading.set(false);
            }
        });
    }

    /**
     * The orders that take all of this stack for more than the given price each. An empty plan if they
     * only want part of it, because a listing is sold as a whole.
     */
    Plan planWholeStack(Player seller, ItemStack stack, double priceEach) {
        Plan plan = planSale(seller, new ItemStack[]{stack}, false, item -> priceEach);
        return plan.left()[0] == null ? plan : new Plan(List.of(), new ItemStack[]{stack});
    }

    /** Hands the items over, order by order. */
    public Outcome deliver(Player seller, Plan plan) {
        double paid = 0D;
        int amount = 0;
        List<ItemStack> refused = new ArrayList<>();
        for (Delivery delivery : plan.deliveries()) {
            OrdersManager.DeliverOrderResult result = orders.deliverOrder(seller, new DeliveryRequest(
                    delivery.orderId(), delivery.items(), delivery.amount(), delivery.priceEach()));
            if (result.success()) {
                paid += result.payout();
                amount += result.deliveredQuantity();
            } else {
                refused.addAll(delivery.items());
            }
        }
        return new Outcome(paid, amount, refused);
    }

    /**
     * Lets an order buy what the auction house has for its price or less, the cheapest first. A listing
     * is only bought as a whole, so it must not be more than the order still wants.
     */
    void buyListings(Player owner, Order order) {
        AuctionHouseManager auctions = plugin.getAuctionHouseManager();
        if (order == null || !newOrdersBuyListings() || auctions == null || !auctions.isEnabled()) {
            return;
        }
        List<AuctionListing> matching = auctions
                .getActiveListings(AuctionHouseManager.AuctionSort.PRICE_LOWEST).stream()
                .filter(listing -> !listing.sellerUuid().equals(owner.getUniqueId()))
                .filter(listing -> priceEach(listing) <= order.priceEach() + EPSILON)
                .filter(listing -> isExactly(order.requestedItem(), orders.withoutWorthLines(listing.item())))
                .sorted(Comparator.comparingDouble(OrderMatching::priceEach))
                .toList();
        List<AuctionListing> bought = new ArrayList<>();
        CompletableFuture<Integer> wanted = CompletableFuture.completedFuture(order.remainingQuantity());
        for (AuctionListing listing : matching) {
            int amount = listing.item().getAmount();
            wanted = wanted.thenCompose(left -> amount > left
                    ? CompletableFuture.completedFuture(left)
                    : auctions.sellToOrder(owner, listing, sold -> orders.storeListing(owner, order.id(), sold))
                            .thenApply(success -> {
                                if (!success) {
                                    return left;
                                }
                                bought.add(listing);
                                return left - amount;
                            }));
        }
        wanted.thenAccept(left -> {
            if (!bought.isEmpty()) {
                plugin.getSpigotScheduler().runEntity(owner, () -> tellAboutListings(owner, order, bought));
            }
        });
    }

    private static double priceEach(AuctionListing listing) {
        return listing.price() / Math.max(1, listing.item().getAmount());
    }

    private void tellAboutListings(Player owner, Order order, List<AuctionListing> bought) {
        int amount = bought.stream().mapToInt(listing -> listing.item().getAmount()).sum();
        double price = bought.stream().mapToDouble(AuctionListing::price).sum();
        Viewer.run(owner, () -> owner.sendMessage(ColorUtils.toComponent(plugin.getConfigManager().getMessageOrDefault(
                "ORDERS.BOUGHT_FROM_AUCTION",
                "&7Your order found &f{amount} {item} &7in the auction house for &f{price}&7.",
                "{amount}", String.valueOf(amount),
                "{item}", orders.describeItem(order.requestedItem()),
                "{price}", plugin.getCurrencyManager().formatMoney(price)))));
    }

    private Plan plan(
            UUID seller,
            ItemStack[] stacks,
            boolean openShulkers,
            ToDoubleFunction<ItemStack> serverPriceEach,
            List<Order> open
    ) {
        Draft draft = new Draft(seller, open);
        ItemStack[] left = new ItemStack[stacks.length];
        for (int slot = 0; slot < stacks.length; slot++) {
            ItemStack stack = stacks[slot];
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            left[slot] = openShulkers && ShulkerBoxSupport.isShulkerBox(stack)
                    ? draft.offerContents(stack, serverPriceEach)
                    : draft.offer(stack, serverPriceEach);
        }
        return new Plan(draft.deliveries(), left);
    }

    /** The open orders while a plan is being made, and what each of them gets. */
    private final class Draft {

        private final Map<Material, List<Order>> byMaterial = new HashMap<>();
        private final Map<Long, Offer> offers = new HashMap<>();
        private final Map<Long, List<Delivery>> deliveries = new LinkedHashMap<>();

        private Draft(UUID seller, List<Order> open) {
            long now = System.currentTimeMillis();
            open.stream()
                    .filter(order -> order.active() && order.expiresAt() > now && order.remainingQuantity() > 0)
                    .filter(order -> !order.ownerUuid().equals(seller))
                    .sorted(Comparator.comparingDouble(Order::priceEach).reversed()
                            .thenComparingLong(Order::createdAt)
                            .thenComparingLong(Order::id))
                    .forEach(order -> {
                        byMaterial.computeIfAbsent(order.requestedItem().getType(), type -> new ArrayList<>())
                                .add(order);
                        offers.put(order.id(), new Offer(order.id(), order.priceEach(), order.remainingQuantity()));
                    });
        }

        /** @return what is left of the stack, null if all of it goes to orders */
        private ItemStack offer(ItemStack stack, ToDoubleFunction<ItemStack> serverPriceEach) {
            List<Order> wanting = byMaterial.getOrDefault(stack.getType(), List.of());
            if (wanting.isEmpty()) {
                return stack.clone();
            }
            ItemStack plain = orders.withoutWorthLines(stack);
            if (plain == null || !orders.maySendToOrder(plain)) {
                return stack.clone();
            }
            double serverPrice = serverPriceEach.applyAsDouble(plain);
            if (serverPrice <= 0D) {
                return stack.clone();
            }
            List<Offer> matching = wanting.stream()
                    .filter(order -> isExactly(order.requestedItem(), plain))
                    .map(order -> offers.get(order.id()))
                    .toList();
            if (matching.isEmpty()) {
                return stack.clone();
            }
            int left = stack.getAmount();
            for (Share share : split(matching, stack.getAmount(), serverPrice)) {
                add(share, plain);
                left -= share.amount();
            }
            if (left <= 0) {
                return null;
            }
            ItemStack rest = stack.clone();
            rest.setAmount(left);
            return rest;
        }

        /** Offers what is inside a shulker box and leaves the box with the rest. */
        private ItemStack offerContents(ItemStack box, ToDoubleFunction<ItemStack> serverPriceEach) {
            if (box.getAmount() != 1
                    || !(box.getItemMeta() instanceof BlockStateMeta meta)
                    || !(meta.getBlockState() instanceof ShulkerBox state)) {
                return box.clone();
            }
            ItemStack[] contents = state.getInventory().getContents();
            boolean changed = false;
            for (int slot = 0; slot < contents.length; slot++) {
                ItemStack content = contents[slot];
                if (content == null || content.getType().isAir()) {
                    continue;
                }
                contents[slot] = offer(content, serverPriceEach);
                changed |= contents[slot] == null || contents[slot].getAmount() != content.getAmount();
            }
            if (!changed) {
                return box.clone();
            }
            state.getInventory().setContents(contents);
            meta.setBlockState(state);
            ItemStack rest = box.clone();
            rest.setItemMeta(meta);
            return rest;
        }

        private void add(Share share, ItemStack plain) {
            List<Delivery> toOrder = deliveries.computeIfAbsent(share.orderId(), id -> new ArrayList<>());
            int limit = orders.getMaxDeliverPerTransaction();
            int left = share.amount();
            while (left > 0) {
                Delivery last = toOrder.isEmpty() ? null : toOrder.get(toOrder.size() - 1);
                if (last == null || last.amount() >= limit) {
                    last = new Delivery(share.orderId(), share.priceEach(), new ArrayList<>());
                    toOrder.add(last);
                }
                ItemStack part = plain.clone();
                part.setAmount(Math.min(left, limit - last.amount()));
                last.items().add(part);
                left -= part.getAmount();
            }
        }

        private List<Delivery> deliveries() {
            return deliveries.values().stream().flatMap(List::stream).toList();
        }
    }

    /**
     * Whether an item is exactly what an order asks for. Unlike for a player who picks the order
     * themselves, a name or an extra enchantment counts as another item here.
     */
    static boolean isExactly(ItemStack wanted, ItemStack offered) {
        return wanted.getType() == offered.getType()
                && withoutRepairCost(wanted).isSimilar(withoutRepairCost(offered));
    }

    private static ItemStack withoutRepairCost(ItemStack item) {
        if (!item.hasItemMeta() || !(item.getItemMeta() instanceof Repairable meta) || !meta.hasRepairCost()) {
            return item;
        }
        ItemStack copy = item.clone();
        ItemMeta copied = copy.getItemMeta();
        ((Repairable) copied).setRepairCost(0);
        copy.setItemMeta(copied);
        return copy;
    }

    /** What an order still wants while a plan is being made. */
    static final class Offer {
        private final long orderId;
        private final double priceEach;
        private int wanted;

        Offer(long orderId, double priceEach, int wanted) {
            this.orderId = orderId;
            this.priceEach = priceEach;
            this.wanted = wanted;
        }
    }

    /** Part of a stack that goes to one order. */
    record Share(long orderId, double priceEach, int amount) {
    }

    /**
     * Splits an amount over the offers that pay more than the given price for one item and takes it off
     * what they want.
     *
     * @param offers the best paying one first
     */
    static List<Share> split(List<Offer> offers, int amount, double moreThan) {
        List<Share> shares = new ArrayList<>();
        int left = amount;
        for (Offer offer : offers) {
            if (left <= 0 || offer.priceEach <= moreThan + EPSILON) {
                break;
            }
            int taken = Math.min(left, offer.wanted);
            if (taken > 0) {
                offer.wanted -= taken;
                left -= taken;
                shares.add(new Share(offer.orderId, offer.priceEach, taken));
            }
        }
        return shares;
    }
}
