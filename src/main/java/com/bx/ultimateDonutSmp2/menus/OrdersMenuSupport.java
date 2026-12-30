package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.dialogs.DialogSupport;
import com.bx.ultimateDonutSmp2.dialogs.screens.OrdersDialog;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.managers.OrdersManager;
import com.bx.ultimateDonutSmp2.models.ItemKey;
import com.bx.ultimateDonutSmp2.models.Order;
import com.bx.ultimateDonutSmp2.models.OrderCollectionClaim;
import com.bx.ultimateDonutSmp2.models.OrderSort;
import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class OrdersMenuSupport {

    static final int PREV_SLOT = 45;
    static final int FILTER_SLOT = 47;
    static final int SHARD_SHOP_SLOT = 48;
    static final int INFO_SLOT = 49;
    static final int SEARCH_SLOT = 50;
    static final int MY_ORDERS_SLOT = 51;
    static final int NEXT_SLOT = 53;

    static final List<MenuGridLayout.ControlSpec> NAVIGATION_SPECS = List.of(
            new MenuGridLayout.ControlSpec("PREV", "BUTTONS.PREV", 'P', PREV_SLOT),
            new MenuGridLayout.ControlSpec("FILTER", "BUTTONS.FILTER", 'F', FILTER_SLOT),
            new MenuGridLayout.ControlSpec("SHARD_SHOP", "BUTTONS.SHARD_SHOP", 'H', SHARD_SHOP_SLOT),
            new MenuGridLayout.ControlSpec("INFO", "BUTTONS.INFO", 'O', INFO_SLOT),
            new MenuGridLayout.ControlSpec("SEARCH", "BUTTONS.SEARCH", 'S', SEARCH_SLOT),
            new MenuGridLayout.ControlSpec("MY_ORDERS", "BUTTONS.MY_ORDERS", 'M', MY_ORDERS_SLOT),
            new MenuGridLayout.ControlSpec("NEXT", "BUTTONS.NEXT", 'N', NEXT_SLOT)
    );

    private OrdersMenuSupport() {
    }

    static MenuGridLayout browseLayout(UltimateDonutSmp2 plugin) {
        return MenuGridLayout.parse(
                plugin.getConfigManager().getOrders().getConfigurationSection("GUI.MAIN"),
                NAVIGATION_SPECS
        );
    }

    static MenuGridLayout myOrdersLayout(UltimateDonutSmp2 plugin) {
        org.bukkit.configuration.file.FileConfiguration orders = plugin.getConfigManager().getOrders();
        return MenuGridLayout.parse(
                orders.getConfigurationSection("GUI.MY_ORDERS"),
                orders.getConfigurationSection("GUI.MAIN"),
                NAVIGATION_SPECS
        );
    }

    static int slot(UltimateDonutSmp2 plugin, String path, int fallback) {
        return plugin.getConfigManager().getOrders().getInt(path, fallback);
    }

    static Material material(UltimateDonutSmp2 plugin, String path, Material fallback) {
        String raw = plugin.getConfigManager().getOrders().getString(path, fallback.name());
        Material material = raw == null ? null : Material.matchMaterial(raw);
        return material == null ? fallback : material;
    }

    static boolean isExtraEnchantmentLoreEnabled(UltimateDonutSmp2 plugin) {
        if (plugin == null) {
            return true;
        }
        if (plugin.getOrdersManager() != null) {
            return plugin.getOrdersManager().isExtraEnchantmentLoreEnabled();
        }
        if (plugin.getConfigManager() != null && plugin.getConfigManager().getOrders() != null) {
            org.bukkit.configuration.file.FileConfiguration orders = plugin.getConfigManager().getOrders();
            if (orders.contains("SETTINGS.EXTRA_ENCHANTMENT_LORE")) {
                return orders.getBoolean("SETTINGS.EXTRA_ENCHANTMENT_LORE", true);
            }
            if (orders.contains("GUI.EXTRA_ENCHANTMENT_LORE")) {
                return orders.getBoolean("GUI.EXTRA_ENCHANTMENT_LORE", true);
            }
        }
        return true;
    }

    static String text(UltimateDonutSmp2 plugin, String path, String fallback, String... placeholders) {
        return plugin.getLanguageManager().text(path, null, fallback, placeholders);
    }

    static List<String> list(UltimateDonutSmp2 plugin, String path, List<String> fallback, String... placeholders) {
        return plugin.getLanguageManager().list(path, fallback, placeholders);
    }

    static ItemStack button(
            UltimateDonutSmp2 plugin,
            String configPath,
            String languagePath,
            Material fallbackMaterial,
            String fallbackName,
            List<String> fallbackLore,
            String... placeholders
    ) {
        return ItemUtils.createItem(
                material(plugin, configPath + ".MATERIAL", fallbackMaterial),
                text(plugin, languagePath + ".NAME", fallbackName, placeholders),
                list(plugin, languagePath + ".LORE", fallbackLore, placeholders)
        );
    }

    static String publicOwnerName(UltimateDonutSmp2 plugin, Order order) {
        if (order == null) {
            return "";
        }
        return plugin != null && plugin.getHideManager() != null
                ? plugin.getHideManager().publicName(order.ownerUuid(), order.ownerName())
                : (order.ownerName() != null ? order.ownerName() : "");
    }

    /** An order in the list of all orders, which is short on a new server: the price and how much is left. */
    static ItemStack createBrowseDisplay(
            UltimateDonutSmp2 plugin,
            OrdersManager manager,
            Order order,
            boolean ownedByViewer
    ) {
        if (!plugin.getConfigManager().getOrders().getBoolean("GUI.MAIN.SHORT_ENTRIES", false)) {
            return createOrderDisplay(plugin, manager, order, ownedByViewer);
        }
        String hint = ownedByViewer
                ? text(plugin, "ORDERS.GUI.ORDER_ITEM.MANAGE_HINT", "&fClick to manage it")
                : text(plugin, "ORDERS.GUI.ORDER_ITEM.DELIVER_HINT", "&fClick to deliver");
        ItemStack display = AuctionHouseMenuSupport.withLore(order.requestedItem(), list(
                plugin,
                "ORDERS.GUI.ORDER_ITEM.SHORT_LORE",
                List.of("", "&#00FC00$ &f{price} &7each", "&7{delivered}/{requested} delivered", "", "{hint}"),
                "{price}", plugin.getCurrencyManager()
                        .formatCompactAmount(CurrencyManager.CurrencyType.MONEY, order.priceEach()),
                "{delivered}", shortCount(order.deliveredQuantity()),
                "{requested}", shortCount(order.requestedQuantity()),
                "{hint}", hint
        ));
        display.setAmount(1);
        return display;
    }

    /** 2.9k for 2900. */
    private static String shortCount(int amount) {
        return NumberUtils.formatNice(amount).toLowerCase(Locale.ROOT);
    }

    static ItemStack createOrderDisplay(
            UltimateDonutSmp2 plugin,
            OrdersManager manager,
            Order order,
            boolean ownedByViewer
    ) {
        String owner = plugin != null && plugin.getHideManager() != null
                ? plugin.getHideManager().publicName(order.ownerUuid(), order.ownerName())
                : (order.ownerName() != null ? order.ownerName() : "");
        List<String> lore = list(
                plugin,
                "ORDERS.GUI.ORDER_ITEM.LORE",
                List.of(
                        "&a{requested} &frequested",
                        "",
                        "&a{price_each} &feach",
                        "&a{delivered}/{requested} &fDelivered",
                        "",
                        "&7{time} Until Order expires"
                ),
                "{item}", manager.describeItem(order.requestedItem()),
                "{owner}", owner,
                "{price_each}", plugin.getCurrencyManager().formatMoney(order.priceEach()),
                "{delivered}", String.valueOf(order.deliveredQuantity()),
                "{requested}", String.valueOf(order.requestedQuantity()),
                "{paid}", plugin.getCurrencyManager().formatMoney(order.paidAmount()),
                "{total}", plugin.getCurrencyManager().formatMoney(order.totalBudget()),
                "{remaining}", String.valueOf(order.remainingQuantity()),
                "{time}", manager.formatRemaining(order.secondsRemaining(System.currentTimeMillis())),
                "{status}", plugin.getLanguageManager().display("ORDER_STATUSES", order.status().name(), order.status().name()),
                "{order_id}", String.valueOf(order.id())
        );
        String name = text(
                plugin,
                "ORDERS.GUI.ORDER_ITEM.NAME",
                "&f{item}",
                "{owner}", owner,
                "{item}", manager.describeItem(order.requestedItem())
        );
        ItemStack display = decorateItem(plugin, order.requestedItem(), name, lore, false);
        int shown = Math.max(1, Math.min(64, order.remainingQuantity() > 0
                ? order.remainingQuantity()
                : order.requestedQuantity()));
        display.setAmount(shown);
        return display;
    }

    static ItemStack createClaimDisplay(
            UltimateDonutSmp2 plugin,
            OrdersManager manager,
            OrderCollectionClaim claim
    ) {
        if (claim.refundClaim()) {
            return ItemUtils.createItem(
                    Material.SUNFLOWER,
                    text(plugin, "ORDERS.GUI.CLAIM.REFUND_NAME", "&aEscrow refund"),
                    list(
                            plugin,
                            "ORDERS.GUI.CLAIM.REFUND_LORE",
                            List.of("&7Amount: &f{amount}", "&7Order: &f#{order_id}", "", "&eClick to collect"),
                            "{amount}", plugin.getCurrencyManager().formatMoney(claim.moneyAmount()),
                            "{order_id}", String.valueOf(claim.orderId())
                    )
            );
        }

        List<String> lore = list(
                plugin,
                "ORDERS.GUI.CLAIM.ITEM_LORE",
                List.of(
                        "&7Order: &f#{order_id}",
                        "&7Created: &f{age} ago",
                        "",
                        "&eClick to collect"
                ),
                "{order_id}", String.valueOf(claim.orderId()),
                "{age}", NumberUtils.formatTimeLong(Math.max(0L,
                        (System.currentTimeMillis() - claim.createdAt()) / 1000L))
        );
        return decorateItem(
                plugin,
                claim.item(),
                "&b" + manager.describeItem(claim.item()),
                lore,
                true
        );
    }

    static ItemStack decorateItem(
            UltimateDonutSmp2 plugin,
            ItemStack source,
            String displayName,
            List<String> extraLore,
            boolean preserveOriginalLore
    ) {
        if (source == null || source.getType().isAir()) {
            return ItemUtils.createItem(Material.BARRIER, "&cMissing item", List.of("&7Stored item data is unavailable."));
        }

        ItemStack display = source.clone();
        display.setAmount(Math.max(1, source.getAmount()));
        ItemMeta meta = display.getItemMeta();
        if (meta == null) {
            return display;
        }

        List<String> combinedLore = new ArrayList<>();
        if (isExtraEnchantmentLoreEnabled(plugin)) {
            List<String> enchantLines = ItemKey.fromStack(source).enchantLoreLines("&7- &e");
            if (!enchantLines.isEmpty()) {
                combinedLore.add(text(plugin, "ORDERS.GUI.REQUIRED_ENCHANTMENTS", "&bRequired enchantments:"));
                combinedLore.addAll(enchantLines);
                combinedLore.add("");
            }
        }
        if (preserveOriginalLore && meta.hasLore() && meta.getLore() != null) {
            for (String line : meta.getLore()) {
                combinedLore.add(ColorUtils.toLegacyString(line));
            }
        }
        combinedLore.addAll(extraLore);
        meta.setDisplayName(ColorUtils.toComponent(displayName));
        meta.setLore(ColorUtils.toComponentList(combinedLore));
        display.setItemMeta(meta);
        return display;
    }

    static ItemStack decorateItem(
            UltimateDonutSmp2 plugin,
            ItemStack source,
            String displayName,
            List<String> extraLore
    ) {
        return decorateItem(plugin, source, displayName, extraLore, true);
    }

    static void placeNavigation(
            BaseMenu menu,
            Player player,
            boolean includeSearch,
            boolean alwaysShowNext,
            int page,
            boolean hasPrev,
            boolean hasNext,
            OrderSort sort,
            String query
    ) {
        placeNavigation(menu, browseLayout(menu.plugin), player, includeSearch, alwaysShowNext, page, hasPrev, hasNext, sort, query);
    }

    static void placeNavigation(
            BaseMenu menu,
            MenuGridLayout layout,
            Player player,
            boolean includeSearch,
            boolean alwaysShowNext,
            int page,
            boolean hasPrev,
            boolean hasNext,
            OrderSort sort,
            String query
    ) {
        UltimateDonutSmp2 plugin = menu.plugin;
        MenuGridLayout active = layout != null ? layout : browseLayout(plugin);

        if (hasPrev || hasNavCommand(plugin, "PREV")) {
            active.place(menu, "PREV", button(
                    plugin, "GUI.MAIN.BUTTONS.PREV", "ORDERS.GUI.MAIN.PREV",
                    Material.ARROW, "&fPrevious page",
                    List.of("&f&oOne page back")
            ));
        }

        List<String> filterLore = new ArrayList<>(list(
                plugin, "ORDERS.GUI.MAIN.FILTER.LORE", List.of("&7Next option")
        ));
        filterLore.add("");
        OrderSort current = sort == null ? plugin.getOrdersManager().getDefaultSort() : sort;
        for (OrderSort value : plugin.getOrdersManager().getAllowedSorts()) {
            String prefix = value == current ? "&f• " : "&7• ";
            filterLore.add(prefix + plugin.getLanguageManager().display(
                    "ORDER_SORTS", value.name(), value.displayName()
            ));
        }
        active.place(menu, "FILTER", ItemUtils.createItem(
                material(plugin, "GUI.MAIN.BUTTONS.FILTER.MATERIAL", Material.HOPPER),
                text(plugin, "ORDERS.GUI.MAIN.FILTER.NAME", "&fFilter"),
                filterLore
        ));
        active.place(menu, "SHARD_SHOP", button(
                plugin, "GUI.MAIN.BUTTONS.SHARD_SHOP", "ORDERS.GUI.MAIN.SHARD_SHOP",
                Material.AMETHYST_SHARD, "&fShard Shop", List.of("&7Open it")
        ));
        active.place(menu, "INFO", button(
                plugin, "GUI.MAIN.BUTTONS.INFO", "ORDERS.GUI.MAIN.INFO",
                Material.BOOK, "&fOrders", List.of("&7Request and deliver items")
        ));
        if (includeSearch || hasNavCommand(plugin, "SEARCH")) {
            List<String> searchLore = new ArrayList<>(list(
                    plugin, "ORDERS.GUI.MAIN.SEARCH.LORE", List.of("&7Start a search")
            ));
            searchLore.addAll(ActiveSearch.lore(plugin, player, query));
            active.place(menu, "SEARCH", ItemUtils.createItem(
                    material(plugin, "GUI.MAIN.BUTTONS.SEARCH.MATERIAL", Material.OAK_SIGN),
                    text(plugin, "ORDERS.GUI.MAIN.SEARCH.NAME", "&fSearch"),
                    searchLore
            ));
        }
        active.place(menu, "MY_ORDERS", button(
                plugin, "GUI.MAIN.BUTTONS.MY_ORDERS", "ORDERS.GUI.MAIN.MY_ORDERS",
                Material.CHEST, "&fYour Orders", List.of("&7Open it")
        ));
        if (hasNext || alwaysShowNext || hasNavCommand(plugin, "NEXT")) {
            active.place(menu, "NEXT", button(
                    plugin, "GUI.MAIN.BUTTONS.NEXT", "ORDERS.GUI.MAIN.NEXT",
                    Material.ARROW, "&fNext page",
                    List.of("&f&oOne page forward")
            ));
        }
    }

    static boolean handleNavigationClick(
            BaseMenu menu,
            Player player,
            int slot,
            ClickType clickType,
            int page,
            boolean hasPrev,
            boolean hasNext,
            OrderSort sort,
            String categoryFilter,
            String query,
            boolean fromMyOrders
    ) {
        return handleNavigationClick(
                menu,
                fromMyOrders ? myOrdersLayout(menu.plugin) : browseLayout(menu.plugin),
                player, slot, clickType, page, hasPrev, hasNext, sort, categoryFilter, query, fromMyOrders
        );
    }

    static boolean handleNavigationClick(
            BaseMenu menu,
            MenuGridLayout layout,
            Player player,
            int slot,
            ClickType clickType,
            int page,
            boolean hasPrev,
            boolean hasNext,
            OrderSort sort,
            String categoryFilter,
            String query,
            boolean fromMyOrders
    ) {
        UltimateDonutSmp2 plugin = menu.plugin;
        OrdersManager manager = plugin.getOrdersManager();
        MenuGridLayout active = layout != null
                ? layout
                : (fromMyOrders ? myOrdersLayout(plugin) : browseLayout(plugin));

        if (active.matchesControl("PREV", slot)) {
            if (dispatchNavCommand(menu, plugin, player, "PREV")) {
                return true;
            }
            if (hasPrev) {
                pageTurn(player, plugin);
                openCurrent(plugin, player, page - 1, sort, categoryFilter, query, fromMyOrders);
                return true;
            }
            return false;
        }
        if (active.matchesControl("NEXT", slot)) {
            if (dispatchNavCommand(menu, plugin, player, "NEXT")) {
                return true;
            }
            if (hasNext) {
                pageTurn(player, plugin);
                openCurrent(plugin, player, page + 1, sort, categoryFilter, query, fromMyOrders);
                return true;
            }
            return false;
        }
        if (active.matchesControl("FILTER", slot)) {
            if (dispatchNavCommand(menu, plugin, player, "FILTER")) {
                return true;
            }
            click(player, plugin);
            OrderSort next = nextSort(plugin, sort);
            manager.getUiState(player.getUniqueId()).sort(next);
            openCurrent(plugin, player, 1, next, categoryFilter, query, fromMyOrders);
            return true;
        }
        if (active.matchesControl("SHARD_SHOP", slot)) {
            if (dispatchNavCommand(menu, plugin, player, "SHARD_SHOP")) {
                return true;
            }
            click(player, plugin);
            new ShardShopMenu(plugin).open(player);
            return true;
        }
        if (active.matchesControl("INFO", slot)) {
            if (dispatchNavCommand(menu, plugin, player, "INFO")) {
                return true;
            }
            click(player, plugin);
            if (fromMyOrders) {
                new OrdersBrowseMenu(plugin, 1, sort, "ALL", "").open(player);
            }
            return true;
        }
        if (active.matchesControl("SEARCH", slot)) {
            if (dispatchNavCommand(menu, plugin, player, "SEARCH")) {
                return true;
            }
            if (!fromMyOrders) {
                click(player, plugin);
                if (clickType != null && clickType.isRightClick()) {
                    new OrdersBrowseMenu(plugin, 1, sort, categoryFilter, "").open(player);
                    return true;
                }
                openSearch(plugin, player, sort, categoryFilter, query);
                return true;
            }
            return false;
        }
        if (active.matchesControl("MY_ORDERS", slot)) {
            if (dispatchNavCommand(menu, plugin, player, "MY_ORDERS")) {
                return true;
            }
            click(player, plugin);
            new OrdersMyOrdersMenu(plugin, 1, sort, query).open(player);
            return true;
        }
        return false;
    }

    private static boolean hasNavCommand(UltimateDonutSmp2 plugin, String key) {
        return MenuButtonCommand.hasCommand(
                plugin.getConfigManager().getOrders(),
                "GUI.MAIN.BUTTONS." + key + ".COMMAND"
        );
    }

    private static boolean dispatchNavCommand(BaseMenu menu, UltimateDonutSmp2 plugin, Player player, String key) {
        if (!hasNavCommand(plugin, key)) {
            return false;
        }
        click(player, plugin);
        return MenuButtonCommand.dispatchIfConfigured(
                menu,
                plugin,
                player,
                plugin.getConfigManager().getOrders(),
                "GUI.MAIN.BUTTONS." + key + ".COMMAND"
        );
    }

    static void openSearch(
            UltimateDonutSmp2 plugin,
            Player player,
            OrderSort sort,
            String categoryFilter,
            String query
    ) {
        if (BedrockPlayers.isBedrock(player)) {
            plugin.getOrdersManager().promptOrdersMenuSearch(player, sort, categoryFilter, query, false);
            return;
        }
        if (DialogSupport.isAvailable() && plugin.getDialogManager() != null) {
            OrdersDialog dialog = plugin.getDialogManager().getScreen(OrdersDialog.class);
            if (dialog != null) {
                dialog.openSearch(player, sort, categoryFilter, query);
                return;
            }
        }
        plugin.getOrdersManager().promptOrdersMenuSearch(player, sort, categoryFilter, query, false);
    }

    static void click(Player player, UltimateDonutSmp2 plugin) {
        play(player, plugin, "ORDERS.CLICK");
    }

    static void pageTurn(Player player, UltimateDonutSmp2 plugin) {
        play(player, plugin, "ORDERS.PAGE-FLIP");
    }

    static void play(Player player, UltimateDonutSmp2 plugin, String path) {
        if (player == null || plugin == null || plugin.getConfigManager() == null) {
            return;
        }
        SoundUtils.play(player, plugin.getConfigManager().getSound(path));
    }

    static OrderSort nextSort(UltimateDonutSmp2 plugin, OrderSort current) {
        List<OrderSort> sorts = plugin.getOrdersManager().getAllowedSorts();
        int index = sorts.indexOf(current);
        return index < 0 ? plugin.getOrdersManager().getDefaultSort() : sorts.get((index + 1) % sorts.size());
    }

    private static void openCurrent(
            UltimateDonutSmp2 plugin,
            Player player,
            int page,
            OrderSort sort,
            String categoryFilter,
            String query,
            boolean fromMyOrders
    ) {
        if (fromMyOrders) {
            new OrdersMyOrdersMenu(plugin, page, sort, query).open(player);
        } else {
            new OrdersBrowseMenu(plugin, page, sort, categoryFilter, query).open(player);
        }
    }
}
