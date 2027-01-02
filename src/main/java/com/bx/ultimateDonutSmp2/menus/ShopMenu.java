package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.BedrockScreens;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.managers.ShopManager;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public class ShopMenu extends BaseMenu {

    private static final String CTRL_BACK = "BACK";
    private static final String CTRL_FAVORITES = "FAVORITES";
    private static final String CTRL_FIRST = "FIRST_PAGE";
    private static final String CTRL_PREV = "PREV_PAGE";
    private static final String CTRL_INFO = "PAGE_INFO";
    private static final String CTRL_NEXT = "NEXT_PAGE";
    private static final String CTRL_LAST = "LAST_PAGE";

    private final boolean mainMenu;
    private final boolean favoritesMenu;
    private final String menuSection;
    private final Map<Integer, ShopManager.ShopCategory> slotCategories = new HashMap<>();
    private final Map<Integer, ShopManager.ShopItem> slotItems = new HashMap<>();
    private final Map<Integer, ShopManager.AuctionQuote> slotQuotes = new HashMap<>();
    private MenuGridLayout activeLayout;
    private int page;
    private int totalPages = 1;
    private boolean hasPreviousPage;
    private boolean hasNextPage;

    public ShopMenu(UltimateDonutSmp2 plugin) {
        this(plugin, null, 0, false);
    }

    public ShopMenu(UltimateDonutSmp2 plugin, String menuSection) {
        this(plugin, menuSection, 0, false);
    }

    public ShopMenu(UltimateDonutSmp2 plugin, String menuSection, int page) {
        this(plugin, menuSection, page, false);
    }

    public ShopMenu(UltimateDonutSmp2 plugin, boolean favoritesMenu, int page) {
        this(plugin, null, page, favoritesMenu);
    }

    private ShopMenu(UltimateDonutSmp2 plugin, String menuSection, int page, boolean favoritesMenu) {
        super(
                plugin,
                resolveTitle(plugin, menuSection, favoritesMenu),
                resolveSize(plugin, menuSection, favoritesMenu)
        );
        this.mainMenu = menuSection == null && !favoritesMenu;
        this.favoritesMenu = favoritesMenu;
        this.menuSection = menuSection;
        this.page = Math.max(0, page);
    }

    @Override
    public void build(Player player) {
        clear();
        activeLayout = resolveLayout();
        if (activeLayout.isActive()) {
            activeLayout.applyFiller(this);
        } else {
            fill(resolveFillerMaterial());
        }
        slotCategories.clear();
        slotItems.clear();
        slotQuotes.clear();

        if (mainMenu) {
            buildMainMenu(player);
        } else {
            buildItemsMenu(player);
        }
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        if (mainMenu) {
            handleMainClick(slot, player);
            return;
        }

        if (isBackSlot(slot)) {
            click(player);
            new ShopMenu(plugin).open(player);
            return;
        }

        if (handlePageClick(slot, player)) {
            return;
        }

        ShopManager.ShopItem item = slotItems.get(slot);
        if (item == null) {
            return;
        }

        if (favoritesEnabled() && clickType.isShiftClick()) {
            boolean favorite = plugin.getShopManager().toggleFavorite(player.getUniqueId(), item);
            player.sendMessage(ColorUtils.toComponent(text(
                    favorite ? "SHOP-GUI.MESSAGES.FAVORITE-ADDED" : "SHOP-GUI.MESSAGES.FAVORITE-REMOVED",
                    favorite ? "&aAdded &f{item}&a to shop favorites." : "&eRemoved &f{item}&e from shop favorites.",
                    "{item}", itemName(item)
            )));
            click(player);
            build(player);
            return;
        }

        ShopManager.AuctionQuote quote = slotQuotes.get(slot);
        if (clickType.isRightClick() && quote != null) {
            click(player);
            new ConfirmPurchaseGui(
                    plugin,
                    quote.listing(),
                    ignored -> reopenCurrent(player)
            ).open(player);
            return;
        }

        click(player);
        if (favoritesMenu) {
            new PurchaseShopMenu(plugin, item, item.menuSection(), page, true).open(player);
        } else {
            new PurchaseShopMenu(plugin, item, menuSection, page).open(player);
        }
    }

    private void handleMainClick(int slot, Player player) {
        if (favoritesEnabled() && isFavoritesSlot(slot)) {
            click(player);
            new ShopMenu(plugin, true, 0).open(player);
            return;
        }

        if (totalPages > 1 && handlePageClick(slot, player)) {
            return;
        }

        ShopManager.ShopCategory category = slotCategories.get(slot);
        if (category == null) {
            return;
        }

        click(player);
        if (category.hasCommands()) {
            dispatchCategoryCommands(player, category.commands());
            return;
        }
        new ShopMenu(plugin, category.menuSection(), 0).open(player);
    }

    private void dispatchCategoryCommands(Player player, List<String> commands) {
        List<MenuButtonCommand.ParsedCommand> parsedCommands = new ArrayList<>();
        for (String raw : commands) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String normalized = raw
                    .replace("{username}", player.getName())
                    .replace("%username%", player.getName());
            MenuButtonCommand.ParsedCommand parsed = MenuButtonCommand.parse(normalized, player.getName());
            if (parsed != null) {
                parsedCommands.add(parsed);
            }
        }
        if (parsedCommands.isEmpty()) {
            return;
        }

        close(player);
        Runnable dispatch = () -> {
            for (MenuButtonCommand.ParsedCommand parsed : parsedCommands) {
                if (parsed.console()) {
                    plugin.getSpigotScheduler().dispatchConsoleCommand(parsed.command());
                } else if (player.isOnline()) {
                    plugin.getSpigotScheduler().dispatchPlayerCommand(player, parsed.command());
                }
            }
        };
        BedrockScreens screens = plugin.getBedrockScreens();
        if (screens != null) {
            screens.afterScreen(player, dispatch);
        } else {
            dispatch.run();
        }
    }

    private boolean handlePageClick(int slot, Player player) {
        if (isControlSlot(CTRL_FIRST, slot, getFirstPageSlot()) && hasPreviousPage) {
            playPageTurn(player);
            page = 0;
            build(player);
            return true;
        }
        if (isControlSlot(CTRL_PREV, slot, getPreviousPageSlot()) && hasPreviousPage) {
            playPageTurn(player);
            page--;
            build(player);
            return true;
        }
        if (isControlSlot(CTRL_NEXT, slot, getNextPageSlot()) && hasNextPage) {
            playPageTurn(player);
            page++;
            build(player);
            return true;
        }
        if (isControlSlot(CTRL_LAST, slot, getLastPageSlot()) && hasNextPage) {
            playPageTurn(player);
            page = totalPages - 1;
            build(player);
            return true;
        }
        return false;
    }

    private void buildMainMenu(Player player) {
        List<ShopManager.ShopCategory> categories = plugin.getShopManager().loadCategories();
        if (favoritesEnabled()) {
            buildFavoritesControl(player);
        }

        int configuredPages = Math.max(0, config().getInt("CATEGORIES.PAGES", 0));
        int maxExplicitPage = categories.stream().mapToInt(ShopManager.ShopCategory::page).max().orElse(0);
        boolean explicitPaging = configuredPages > 1 || maxExplicitPage > 0;

        if (categories.isEmpty() && !explicitPaging) {
            totalPages = 1;
            hasPreviousPage = false;
            hasNextPage = false;
            set(inventory.getSize() / 2, ItemUtils.createItem(
                    Material.BARRIER,
                    text("SHOP-GUI.EMPTY.CATEGORIES.NAME", "&cNo shop categories"),
                    textList("SHOP-GUI.EMPTY.CATEGORIES.LORE", List.of("&7No enabled categories are configured."))
            ));
            return;
        }

        if (explicitPaging) {
            totalPages = Math.max(1, Math.max(configuredPages, maxExplicitPage));
            if (page >= totalPages) {
                page = totalPages - 1;
            }
            hasPreviousPage = page > 0;
            hasNextPage = page < totalPages - 1;

            int currentPageNumber = page + 1;
            List<ShopManager.ShopCategory> pageCategories = categories.stream()
                    .filter(category -> (category.page() > 0 ? category.page() : 1) == currentPageNumber)
                    .toList();

            if (!activeLayout.isActive() && canUseConfiguredCategorySlots(pageCategories)) {
                for (ShopManager.ShopCategory category : pageCategories) {
                    renderCategory(category.slot(), category);
                }
            } else {
                int[] contentSlots = getHubContentSlots(totalPages > 1);
                for (int index = 0; index < Math.min(contentSlots.length, pageCategories.size()); index++) {
                    renderCategory(contentSlots[index], pageCategories.get(index));
                }
            }

            if (totalPages > 1) {
                buildPageButtons(categories.size());
            }
            return;
        }

        if (!activeLayout.isActive() && canUseConfiguredCategorySlotsSinglePage(categories)) {
            totalPages = 1;
            hasPreviousPage = false;
            hasNextPage = false;
            for (ShopManager.ShopCategory category : categories) {
                renderCategory(category.slot(), category);
            }
            return;
        }

        int[] contentSlots = getHubContentSlots(true);
        if (contentSlots.length == 0) {
            totalPages = 1;
            hasPreviousPage = false;
            hasNextPage = false;
            return;
        }
        int itemsPerPage = Math.max(1, Math.min(contentSlots.length, getConfiguredItemsPerPage(contentSlots.length)));
        totalPages = Math.max(1, (int) Math.ceil(categories.size() / (double) itemsPerPage));
        if (page >= totalPages) {
            page = totalPages - 1;
        }
        hasPreviousPage = page > 0;
        hasNextPage = page < totalPages - 1;

        int startIndex = page * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, categories.size());
        for (int index = startIndex; index < endIndex; index++) {
            renderCategory(contentSlots[index - startIndex], categories.get(index));
        }

        if (totalPages > 1) {
            buildPageButtons(categories.size());
        }
    }

    private void renderCategory(int slot, ShopManager.ShopCategory category) {
        set(slot, ItemUtils.createItem(
                category.material(),
                plugin.getCurrencyManager().applyStaticPlaceholders(category.displayName()),
                plugin.getCurrencyManager().applyStaticPlaceholders(category.lore())
        ));
        slotCategories.put(slot, category);
    }

    private void buildFavoritesControl(Player player) {
        String path = "SHOP-GUI.FAVORITES.BUTTON";
        int count = plugin.getShopManager().getPreference(player.getUniqueId()).favorites().size();
        ItemStack icon = ItemUtils.createItem(
                ItemUtils.parseMaterial(config().getString(path + ".MATERIAL", "NETHER_STAR")),
                replace(config().getString(path + ".NAME", "&eFavorite items"), "{count}", String.valueOf(count)),
                replace(config().getStringList(path + ".LORE"), "{count}", String.valueOf(count))
        );
        if (activeLayout.isActive()) {
            activeLayout.place(this, CTRL_FAVORITES, icon);
        } else {
            set(getFavoritesSlot(), icon);
        }
    }

    private void buildItemsMenu(Player player) {
        List<ShopManager.ShopItem> items = favoritesMenu
                ? plugin.getShopManager().loadFavoriteItems(player.getUniqueId())
                : plugin.getShopManager().loadMenuItems(menuSection);
        buildBackButton();

        int configuredPages = favoritesMenu ? 0 : Math.max(0, config().getInt(menuPath() + ".PAGES", 0));
        int maxExplicitPage = favoritesMenu ? 0 : items.stream().mapToInt(ShopManager.ShopItem::page).max().orElse(0);
        boolean explicitPaging = !favoritesMenu && (configuredPages > 1 || maxExplicitPage > 0);

        if (items.isEmpty() && !explicitPaging) {
            totalPages = 1;
            hasPreviousPage = false;
            hasNextPage = false;
            String emptyPath = favoritesMenu ? "SHOP-GUI.EMPTY.FAVORITES" : "SHOP-GUI.EMPTY.ITEMS";
            set(inventory.getSize() / 2, ItemUtils.createItem(
                    Material.BARRIER,
                    config().getString(emptyPath + ".NAME", favoritesMenu ? "&cNo favorite items" : "&cNo shop items"),
                    config().getStringList(emptyPath + ".LORE")
            ));
            return;
        }

        int[] contentSlots = getContentSlots();

        if (explicitPaging) {
            totalPages = Math.max(1, Math.max(configuredPages, maxExplicitPage));
            if (page >= totalPages) {
                page = totalPages - 1;
            }
            hasPreviousPage = page > 0;
            hasNextPage = page < totalPages - 1;

            int currentPageNumber = page + 1;
            List<ShopManager.ShopItem> pageItems = items.stream()
                    .filter(item -> (item.page() > 0 ? item.page() : 1) == currentPageNumber)
                    .toList();

            if (!activeLayout.isActive() && canUseConfiguredItemSlots(pageItems)) {
                for (ShopManager.ShopItem item : pageItems) {
                    renderItem(player, item.slot(), item);
                }
            } else if (contentSlots.length > 0) {
                for (int index = 0; index < Math.min(contentSlots.length, pageItems.size()); index++) {
                    renderItem(player, contentSlots[index], pageItems.get(index));
                }
            }

            buildPageButtons(items.size());
            return;
        }

        if (contentSlots.length == 0) {
            totalPages = 1;
            hasPreviousPage = false;
            hasNextPage = false;
            buildPageButtons(items.size());
            return;
        }

        int itemsPerPage = Math.max(1, Math.min(contentSlots.length, getConfiguredItemsPerPage(contentSlots.length)));
        totalPages = Math.max(1, (int) Math.ceil(items.size() / (double) itemsPerPage));
        if (page >= totalPages) {
            page = totalPages - 1;
        }

        hasPreviousPage = page > 0;
        hasNextPage = page < totalPages - 1;

        if (!favoritesMenu && !activeLayout.isActive() && totalPages == 1 && canUseConfiguredItemSlots(items)) {
            for (ShopManager.ShopItem item : items) {
                renderItem(player, item.slot(), item);
            }
        } else {
            int startIndex = page * itemsPerPage;
            int endIndex = Math.min(startIndex + itemsPerPage, items.size());
            for (int index = startIndex; index < endIndex; index++) {
                renderItem(player, contentSlots[index - startIndex], items.get(index));
            }
        }

        buildPageButtons(items.size());
    }

    private void renderItem(Player player, int slot, ShopManager.ShopItem item) {
        ShopManager.AuctionQuote quote = plugin.getShopManager().findBestAuctionQuote(player, item);
        set(slot, createShopItem(player, item, quote));
        slotItems.put(slot, item);
        if (quote != null) {
            slotQuotes.put(slot, quote);
        }
    }

    private ItemStack createShopItem(
            Player player,
            ShopManager.ShopItem item,
            ShopManager.AuctionQuote quote
    ) {
        List<String> lore = item.lore().stream()
                .map(line -> replaceShopItemCurrencyPlaceholders(line, item))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));

        boolean favoritesEnabled = favoritesEnabled();
        boolean favorite = favoritesEnabled
                && plugin.getShopManager().isFavorite(player.getUniqueId(), item);
        boolean auctionApplicable = plugin.getShopManager().isAuctionPriceApplicable(item);
        List<String> sharedLore = buildSharedItemLore(
                config().getStringList("SHOP-GUI.ITEM.LORE"),
                favoritesEnabled,
                auctionApplicable,
                line -> replaceShopGuiPlaceholders(line, item, quote, favorite)
        );
        if (!sharedLore.isEmpty()) {
            if (!lore.isEmpty()) {
                lore.add("");
            }
            lore.addAll(sharedLore);
        }

        String displayName = plugin.getCurrencyManager().applyStaticPlaceholders(item.displayName());
        List<String> displayLore = plugin.getCurrencyManager().applyStaticPlaceholders(lore);

        ConfigurationSection itemSection = plugin.getShopManager().findItemSection(item);
        ItemStack custom = plugin.getShopManager().createCustomItem(item);
        if (custom != null) {
            ItemUtils.applyConfiguredPotion(custom, itemSection);
            return ItemUtils.withDisplay(custom, displayName, displayLore);
        }

        ItemStack displayStack = ItemUtils.createItem(item.material(), displayName, displayLore);
        if (item.enchantments() != null && !item.enchantments().isEmpty()) {
            ItemUtils.addEnchantments(displayStack, item.enchantments());
        }
        if (item.glint() != null) {
            ItemUtils.setGlint(displayStack, item.glint());
        }
        ItemUtils.applyConfiguredPotion(displayStack, itemSection);
        return displayStack;
    }

    static List<String> buildSharedItemLore(
            List<String> template,
            boolean favoritesEnabled,
            boolean auctionPriceApplicable,
            Function<String, String> replacer
    ) {
        if (template == null || template.isEmpty()) {
            return List.of();
        }
        List<String> result = new ArrayList<>(template.size());
        boolean omittedConditional = false;
        for (String line : template) {
            if (line == null) {
                continue;
            }
            boolean hasFavoritePlaceholder = line.contains("{favorite_line}") || line.contains("{favorite_action}");
            boolean hasAuctionPlaceholder = line.contains("{auction_line}") || line.contains("{auction_action}");
            if ((!favoritesEnabled && hasFavoritePlaceholder)
                    || (!auctionPriceApplicable && hasAuctionPlaceholder)) {
                omittedConditional = true;
                continue;
            }
            String resolved = replacer.apply(line);
            if ((hasFavoritePlaceholder || hasAuctionPlaceholder) && (resolved == null || resolved.isEmpty())) {
                omittedConditional = true;
                continue;
            }
            result.add(resolved == null ? "" : resolved);
        }
        if (omittedConditional) {
            while (!result.isEmpty() && result.get(result.size() - 1).isEmpty()) {
                result.remove(result.size() - 1);
            }
        }
        return result;
    }

    private String replaceShopGuiPlaceholders(
            String line,
            ShopManager.ShopItem item,
            ShopManager.AuctionQuote quote,
            boolean favorite
    ) {
        CurrencyManager.CurrencyType currencyType = currencyType(item);
        double shopPrice = item.currency() == ShopManager.Currency.SHARD
                ? Math.round(item.pricePerUnit())
                : item.pricePerUnit();
        String auctionLine = quote == null
                ? config().getString("SHOP-GUI.ITEM.NO-AUCTION", "&8Best auction: unavailable")
                : replace(
                        config().getString(
                                "SHOP-GUI.ITEM.AUCTION",
                                "&7Best auction: {auction_price} &8({auction_amount} items)"
                        ),
                        "{auction_price}", plugin.getCurrencyManager().formatMoney(quote.listing().price()),
                        "{auction_unit_price}", plugin.getCurrencyManager().formatMoney(quote.unitPrice()),
                        "{auction_amount}", String.valueOf(quote.listing().item().getAmount())
                );
        String favoriteLine = config().getString(
                favorite ? "SHOP-GUI.ITEM.FAVORITE-ON" : "SHOP-GUI.ITEM.FAVORITE-OFF",
                favorite ? "&e★ Favorite" : "&7☆ Not favorited"
        );
        String favoriteAction = favoritesEnabled()
                ? config().getString("SHOP-GUI.ITEM.FAVORITE-ACTION", "&eShift-click to toggle favorite")
                : "";
        String auctionAction = config().getString(
                quote == null ? "SHOP-GUI.ITEM.NO-AUCTION-ACTION" : "SHOP-GUI.ITEM.AUCTION-ACTION",
                quote == null ? "" : "&bRight-click to buy the best auction"
        );
        return replace(
                line,
                "{shop_price}", plugin.getCurrencyManager().format(currencyType, shopPrice),
                "{shop_unit_price}", plugin.getCurrencyManager().format(currencyType, shopPrice),
                "{auction_line}", auctionLine,
                "{auction_action}", auctionAction,
                "{favorite_line}", favoriteLine,
                "{favorite_action}", favoriteAction,
                "{item}", itemName(item)
        );
    }

    private CurrencyManager.CurrencyType currencyType(ShopManager.ShopItem item) {
        return item.currency() == ShopManager.Currency.SHARD
                ? CurrencyManager.CurrencyType.SHARDS
                : CurrencyManager.CurrencyType.MONEY;
    }

    private String replaceShopItemCurrencyPlaceholders(String line, ShopManager.ShopItem item) {
        CurrencyManager.CurrencyType currencyType = currencyType(item);
        double price = item.currency() == ShopManager.Currency.SHARD
                ? Math.round(item.pricePerUnit())
                : item.pricePerUnit();
        String formattedPrice = plugin.getCurrencyManager().format(currencyType, price);
        String rawPrice = plugin.getCurrencyManager().formatAmount(currencyType, price);
        String result = plugin.getCurrencyManager().applyStaticPlaceholders(line)
                .replace("{price_formatted}", formattedPrice)
                .replace("%price_formatted%", formattedPrice)
                .replace("${price_formatted}", formattedPrice)
                .replace("${price}", formattedPrice)
                .replace("{price}", rawPrice)
                .replace("%price%", rawPrice);

        String normalizedLine = ColorUtils.normalizeLabel(line);
        if ((normalizedLine.contains("buy price:") || normalizedLine.contains("harga beli:")) && !line.contains("{price")) {
            int colonIndex = line.indexOf(':');
            if (colonIndex >= 0) {
                return line.substring(0, colonIndex + 1) + " " + formattedPrice;
            }
        }
        return result;
    }

    private void buildBackButton() {
        ConfigurationSection backButton = config().getConfigurationSection(menuPath() + ".RETURN-BUTTON");
        if (backButton == null) {
            backButton = config().getConfigurationSection("RETURN-BUTTON");
        }
        if (backButton == null) {
            return;
        }
        ItemStack icon = ItemUtils.createItem(
                ItemUtils.parseMaterial(backButton.getString("MATERIAL", "RED_STAINED_GLASS_PANE")),
                backButton.getString("DISPLAY-NAME", backButton.getString("NAME", "&cBack")),
                backButton.getStringList("LORE")
        );
        if (activeLayout.isActive()) {
            activeLayout.place(this, CTRL_BACK, icon);
        } else {
            set(getBackSlot(), icon);
        }
    }

    private void buildPageButtons(int totalItems) {
        FileConfiguration menus = plugin.getConfigManager().getMenus();
        Material arrowMaterial = ItemUtils.parseMaterial(menus.getString("GLOBAL.PAGING.MATERIAL", "ARROW"));

        if (hasPreviousPage) {
            ItemStack first = ItemUtils.createItem(
                    arrowMaterial,
                    menus.getString("GLOBAL.PAGING.START-BUTTON", "&aFirst page"),
                    menus.getStringList("GLOBAL.PAGING.START-LORE")
            );
            ItemStack previous = ItemUtils.createItem(
                    arrowMaterial,
                    menus.getString("GLOBAL.PAGING.RETURN-BUTTON", "&aBack"),
                    menus.getStringList("GLOBAL.PAGING.RETURN-LORE")
            );
            placeControl(CTRL_FIRST, getFirstPageSlot(), first);
            placeControl(CTRL_PREV, getPreviousPageSlot(), previous);
        }

        ItemStack info = ItemUtils.createItem(
                Material.BOOK,
                text("SHOP-GUI.PAGE.NAME", "&ePage {page}&7/&e{pages}",
                        "{page}", String.valueOf(page + 1),
                        "{pages}", String.valueOf(totalPages)),
                List.of(text("SHOP-GUI.PAGE.ITEMS", "&fItems: &7{items}",
                        "{items}", String.valueOf(totalItems)))
        );
        placeControl(CTRL_INFO, getPageInfoSlot(), info);

        if (hasNextPage) {
            ItemStack next = ItemUtils.createItem(
                    arrowMaterial,
                    menus.getString("GLOBAL.PAGING.FORWARD-BUTTON", "&aNext"),
                    menus.getStringList("GLOBAL.PAGING.FORWARD-LORE")
            );
            ItemStack last = ItemUtils.createItem(
                    arrowMaterial,
                    menus.getString("GLOBAL.PAGING.END-BUTTON", "&aLast page"),
                    menus.getStringList("GLOBAL.PAGING.END-LORE")
            );
            placeControl(CTRL_NEXT, getNextPageSlot(), next);
            placeControl(CTRL_LAST, getLastPageSlot(), last);
        }
    }

    private void placeControl(String controlKey, int fallbackSlot, ItemStack item) {
        if (activeLayout != null && activeLayout.isActive()) {
            activeLayout.place(this, controlKey, item);
        } else {
            set(fallbackSlot, item);
        }
    }

    private boolean canUseConfiguredCategorySlotsSinglePage(List<ShopManager.ShopCategory> categories) {
        if (categories.isEmpty()) {
            return false;
        }
        int favSlot = favoritesEnabled() ? getFavoritesSlot() : -1;
        Set<Integer> used = new HashSet<>();
        for (ShopManager.ShopCategory category : categories) {
            int slot = category.slot();
            if (slot < 0 || slot >= inventory.getSize() || slot == favSlot || !used.add(slot)) {
                return false;
            }
        }
        return true;
    }

    private boolean canUseConfiguredCategorySlots(List<ShopManager.ShopCategory> categories) {
        if (categories.isEmpty()) {
            return true;
        }
        Set<Integer> reserved = new HashSet<>();
        if (favoritesEnabled() && getFavoritesSlot() >= 0) {
            reserved.add(getFavoritesSlot());
        }
        if (totalPages > 1) {
            addActivePageNavSlots(reserved);
        }
        Set<Integer> used = new HashSet<>();
        for (ShopManager.ShopCategory category : categories) {
            int slot = category.slot();
            if (slot < 0 || slot >= inventory.getSize() || reserved.contains(slot) || !used.add(slot)) {
                return false;
            }
        }
        return true;
    }

    private boolean canUseConfiguredItemSlots(List<ShopManager.ShopItem> items) {
        if (items.isEmpty()) {
            return true;
        }
        Set<Integer> reserved = new HashSet<>();
        if (getBackSlot() >= 0) {
            reserved.add(getBackSlot());
        }
        addActivePageNavSlots(reserved);

        Set<Integer> usedSlots = new HashSet<>();
        for (ShopManager.ShopItem item : items) {
            int slot = item.slot();
            if (slot < 0 || slot >= inventory.getSize() || reserved.contains(slot) || !usedSlots.add(slot)) {
                return false;
            }
        }
        return true;
    }

    private void addActivePageNavSlots(Set<Integer> reserved) {
        if (getPageInfoSlot() >= 0) {
            reserved.add(getPageInfoSlot());
        }
        if (hasPreviousPage) {
            if (getFirstPageSlot() >= 0) {
                reserved.add(getFirstPageSlot());
            }
            if (getPreviousPageSlot() >= 0) {
                reserved.add(getPreviousPageSlot());
            }
        }
        if (hasNextPage) {
            if (getNextPageSlot() >= 0) {
                reserved.add(getNextPageSlot());
            }
            if (getLastPageSlot() >= 0) {
                reserved.add(getLastPageSlot());
            }
        }
    }

    private int getConfiguredItemsPerPage(int contentSlotCount) {
        return config().getInt(menuPath() + ".ITEMS-PER-PAGE", contentSlotCount);
    }

    private int[] getHubContentSlots(boolean reservePaging) {
        if (activeLayout != null && activeLayout.isActive()) {
            return activeLayout.contentSlots().stream().mapToInt(Integer::intValue).toArray();
        }
        List<Integer> slots = new ArrayList<>();
        Set<Integer> reserved = new HashSet<>();
        if (favoritesEnabled() && getFavoritesSlot() >= 0) {
            reserved.add(getFavoritesSlot());
        }
        if (reservePaging) {
            reserved.add(getFirstPageSlot());
            reserved.add(getPreviousPageSlot());
            reserved.add(getPageInfoSlot());
            reserved.add(getNextPageSlot());
            reserved.add(getLastPageSlot());
        }
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (!reserved.contains(slot)) {
                slots.add(slot);
            }
        }
        return slots.stream().mapToInt(Integer::intValue).toArray();
    }

    private int[] getContentSlots() {
        if (activeLayout != null && activeLayout.isActive()) {
            return activeLayout.contentSlots().stream().mapToInt(Integer::intValue).toArray();
        }
        List<Integer> slots = new ArrayList<>();
        Set<Integer> reserved = new HashSet<>();
        reserved.add(getBackSlot());
        reserved.add(getFirstPageSlot());
        reserved.add(getPreviousPageSlot());
        reserved.add(getPageInfoSlot());
        reserved.add(getNextPageSlot());
        reserved.add(getLastPageSlot());
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (!reserved.contains(slot)) {
                slots.add(slot);
            }
        }
        return slots.stream().mapToInt(Integer::intValue).toArray();
    }

    private MenuGridLayout resolveLayout() {
        ConfigurationSection section = currentSection();
        int size = inventory != null ? inventory.getSize() : 27;
        List<MenuGridLayout.ControlSpec> controls = mainMenu
                ? hubLayoutControls(size)
                : categoryLayoutControls(size);
        return MenuGridLayout.parse(section, controls);
    }

    private List<MenuGridLayout.ControlSpec> hubLayoutControls(int size) {
        return List.of(
                new MenuGridLayout.ControlSpec(CTRL_FAVORITES, "BUTTONS.FAVORITES", 'V', getFavoritesSlot()),
                new MenuGridLayout.ControlSpec(CTRL_FIRST, "BUTTONS.FIRST-PAGE", 'F', size - 8),
                new MenuGridLayout.ControlSpec(CTRL_PREV, "BUTTONS.PREVIOUS-PAGE", 'P', size - 7),
                new MenuGridLayout.ControlSpec(CTRL_INFO, "BUTTONS.PAGE-INFO", 'C', size - 5),
                new MenuGridLayout.ControlSpec(CTRL_NEXT, "BUTTONS.NEXT-PAGE", 'N', size - 3),
                new MenuGridLayout.ControlSpec(CTRL_LAST, "BUTTONS.LAST-PAGE", 'L', size - 2)
        );
    }

    private List<MenuGridLayout.ControlSpec> categoryLayoutControls(int size) {
        return List.of(
                new MenuGridLayout.ControlSpec(CTRL_BACK, "RETURN-BUTTON", 'B', size - 9),
                new MenuGridLayout.ControlSpec(CTRL_FIRST, "BUTTONS.FIRST-PAGE", 'F', size - 8),
                new MenuGridLayout.ControlSpec(CTRL_PREV, "BUTTONS.PREVIOUS-PAGE", 'P', size - 7),
                new MenuGridLayout.ControlSpec(CTRL_INFO, "BUTTONS.PAGE-INFO", 'C', size - 5),
                new MenuGridLayout.ControlSpec(CTRL_NEXT, "BUTTONS.NEXT-PAGE", 'N', size - 3),
                new MenuGridLayout.ControlSpec(CTRL_LAST, "BUTTONS.LAST-PAGE", 'L', size - 2)
        );
    }

    private ConfigurationSection currentSection() {
        if (plugin == null || plugin.getConfigManager() == null || config() == null) {
            return null;
        }
        return config().getConfigurationSection(menuPath());
    }

    private Material resolveFillerMaterial() {
        ConfigurationSection section = currentSection();
        String configured = section == null ? null : section.getString("FILLER-MATERIAL");
        if ((configured == null || configured.isBlank()) && !mainMenu) {
            configured = config().getString("CATEGORIES.FILLER-MATERIAL");
        }
        if (configured == null || configured.isBlank()) {
            configured = config().getString("SHOP-GUI.FILLER-MATERIAL");
        }
        if (configured != null && !configured.isBlank()) {
            return ItemUtils.parseMaterial(configured, Material.GRAY_STAINED_GLASS_PANE);
        }
        return getPlaceholderMaterial("SHOP-MENU", Material.GRAY_STAINED_GLASS_PANE);
    }

    private String menuPath() {
        if (favoritesMenu) {
            return "SHOP-GUI.FAVORITES.MENU";
        }
        return mainMenu ? "CATEGORIES" : menuSection;
    }

    private boolean isBackSlot(int slot) {
        return isControlSlot(CTRL_BACK, slot, getBackSlot());
    }

    private boolean isFavoritesSlot(int slot) {
        return isControlSlot(CTRL_FAVORITES, slot, getFavoritesSlot());
    }

    private boolean isControlSlot(String controlKey, int slot, int fallbackSlot) {
        if (activeLayout != null && activeLayout.isActive()) {
            return activeLayout.matchesControl(controlKey, slot);
        }
        return fallbackSlot >= 0 && slot == fallbackSlot;
    }

    private int getFavoritesSlot() {
        return config().getInt("SHOP-GUI.FAVORITES.BUTTON.SLOT", 26);
    }

    private int getBackSlot() {
        return config().getInt(menuPath() + ".RETURN-BUTTON-SLOT", inventory.getSize() - 9);
    }

    private int getFirstPageSlot() {
        return config().getInt(menuPath() + ".FIRST-PAGE-SLOT", inventory.getSize() - 8);
    }

    private int getPreviousPageSlot() {
        return config().getInt(menuPath() + ".PREVIOUS-PAGE-SLOT", inventory.getSize() - 7);
    }

    private int getPageInfoSlot() {
        return config().getInt(menuPath() + ".PAGE-INFO-SLOT", inventory.getSize() - 5);
    }

    private int getNextPageSlot() {
        return config().getInt(menuPath() + ".NEXT-PAGE-SLOT", inventory.getSize() - 3);
    }

    private int getLastPageSlot() {
        return config().getInt(menuPath() + ".LAST-PAGE-SLOT", inventory.getSize() - 2);
    }

    private void reopenCurrent(Player player) {
        if (favoritesMenu) {
            new ShopMenu(plugin, true, page).open(player);
        } else {
            new ShopMenu(plugin, menuSection, page).open(player);
        }
    }

    private void click(Player player) {
        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
    }

    private String itemName(ShopManager.ShopItem item) {
        String display = ColorUtils.strip(item.displayName());
        return display == null || display.isBlank()
                ? plugin.getWorthManager().prettifyMaterial(item.material())
                : display;
    }

    private FileConfiguration config() {
        return plugin.getConfigManager().getShop();
    }

    private boolean favoritesEnabled() {
        return plugin.getShopManager().areFavoritesEnabled();
    }

    private String text(String path, String fallback, String... replacements) {
        String value = config().getString(path, fallback);
        return replace(value, replacements);
    }

    private List<String> textList(String path, List<String> fallback, String... replacements) {
        List<String> value = config().isList(path) ? config().getStringList(path) : fallback;
        return replace(value, replacements);
    }

    private String replace(String value, String... replacements) {
        String resolved = value == null ? "" : value;
        for (int index = 0; index + 1 < replacements.length; index += 2) {
            resolved = resolved.replace(replacements[index], replacements[index + 1]);
        }
        return resolved;
    }

    private List<String> replace(List<String> values, String... replacements) {
        List<String> resolved = new ArrayList<>();
        for (String value : values) {
            resolved.add(replace(value, replacements));
        }
        return resolved;
    }

    private static String resolveTitle(UltimateDonutSmp2 plugin, String menuSection, boolean favoritesMenu) {
        if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getShop() == null) {
            return favoritesMenu ? "&8Favorite shop items" : "&8Shop";
        }
        FileConfiguration config = plugin.getConfigManager().getShop();
        if (favoritesMenu) {
            return config.getString("SHOP-GUI.FAVORITES.MENU.TITLE", "&8Favorite shop items");
        }
        if (menuSection == null) {
            String hubTitle = config.getString("CATEGORIES.HUB-TITLE");
            if (hubTitle != null) {
                return hubTitle;
            }
            return config.getString("CATEGORIES.TITLE", "&8Shop");
        }
        return config.getString(menuSection + ".TITLE", "&8Shop");
    }

    static int resolveSize(FileConfiguration config, String menuSection, boolean favoritesMenu) {
        if (config == null) {
            return favoritesMenu ? 54 : 27;
        }
        String sectionPath = favoritesMenu
                ? "SHOP-GUI.FAVORITES.MENU"
                : menuSection == null ? "CATEGORIES" : menuSection;
        ConfigurationSection section = config.getConfigurationSection(sectionPath);
        int configured;
        if (favoritesMenu) {
            configured = config.getInt("SHOP-GUI.FAVORITES.MENU.SIZE", 54);
        } else if (menuSection == null) {
            configured = config.contains("CATEGORIES.HUB-SIZE")
                    ? config.getInt("CATEGORIES.HUB-SIZE", 27)
                    : config.getInt("CATEGORIES.SIZE", 27);
        } else {
            configured = config.getInt(menuSection + ".SIZE", 27);
        }
        int layoutSize = MenuGridLayout.resolveSize(section, normalizeSize(configured));
        return normalizeSize(layoutSize);
    }

    private static int resolveSize(UltimateDonutSmp2 plugin, String menuSection, boolean favoritesMenu) {
        if (plugin == null || plugin.getConfigManager() == null || plugin.getConfigManager().getShop() == null) {
            return favoritesMenu ? 54 : 27;
        }
        return resolveSize(plugin.getConfigManager().getShop(), menuSection, favoritesMenu);
    }

    private static int normalizeSize(int configuredSize) {
        if (configuredSize < 9) {
            return 27;
        }
        if (configuredSize > 54) {
            return 54;
        }
        return configuredSize - (configuredSize % 9);
    }

    @Override
    public boolean isSameScreen(BaseMenu other) {
        if (!(other instanceof ShopMenu otherShop)) {
            return false;
        }
        if (this.mainMenu != otherShop.mainMenu) {
            return false;
        }
        if (this.favoritesMenu != otherShop.favoritesMenu) {
            return false;
        }
        return java.util.Objects.equals(this.menuSection, otherShop.menuSection);
    }
}
