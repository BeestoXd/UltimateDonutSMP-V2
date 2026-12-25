package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.managers.WorthManager;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.bx.ultimateDonutSmp2.models.SellCategory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class WorthMenu extends BaseMenu {

    public enum SortMode {
        CATEGORY(
                "Category order",
                Material.BOOK,
                null
        ),
        PRICE_HIGH_TO_LOW(
                "Price high to low",
                Material.GOLD_INGOT,
                Comparator.comparingDouble(WorthManager.WorthBrowserEntry::unitWorth)
                        .reversed()
                        .thenComparing(entry -> entry.material().name())
        ),
        PRICE_LOW_TO_HIGH(
                "Price low to high",
                Material.IRON_INGOT,
                Comparator.comparingDouble(WorthManager.WorthBrowserEntry::unitWorth)
                        .thenComparing(entry -> entry.material().name())
        ),
        NAME_A_TO_Z(
                "Name a to z",
                Material.NAME_TAG,
                Comparator.comparing(entry -> entry.material().name())
        );

        private final String displayName;
        private final Material icon;
        private final Comparator<WorthManager.WorthBrowserEntry> comparator;

        SortMode(String displayName, Material icon, Comparator<WorthManager.WorthBrowserEntry> comparator) {
            this.displayName = displayName;
            this.icon = icon;
            this.comparator = comparator;
        }

        public String displayName() {
            return displayName;
        }

        public Material icon() {
            return icon;
        }

        public List<WorthManager.WorthBrowserEntry> sort(List<WorthManager.WorthBrowserEntry> entries) {
            List<WorthManager.WorthBrowserEntry> sorted = new ArrayList<>(entries);
            if (comparator != null) {
                sorted.sort(comparator);
            }
            return sorted;
        }

        /** The one after this one, or before it with a negative step. */
        SortMode step(List<SortMode> offered, int step) {
            int index = offered.indexOf(this);
            return index < 0 ? offered.get(0) : offered.get(Math.floorMod(index + step, offered.size()));
        }

        public static SortMode fromConfig(String raw) {
            if (raw == null || raw.isBlank()) {
                return CATEGORY;
            }

            String normalized = raw.trim().toUpperCase(Locale.US)
                    .replace(' ', '_')
                    .replace('-', '_');
            for (SortMode mode : values()) {
                if (mode.name().equals(normalized)) {
                    return mode;
                }
            }
            return CATEGORY;
        }
    }

    private final int page;
    private final int itemsPerPage;
    private final SortMode sortMode;
    private final SellCategory categoryFilter;
    /** A category of filter.yml, null for every item. */
    private final String filter;
    private final BaseMenu parentMenu;

    public WorthMenu(UltimateDonutSmp2 plugin, int page) {
        this(plugin, page, defaultSort(plugin));
    }

    private static SortMode defaultSort(UltimateDonutSmp2 plugin) {
        return SortMode.fromConfig(
                plugin.getConfigManager().getWorth().getString("BROWSER.DEFAULT-SORT", "CATEGORY"));
    }

    public WorthMenu(UltimateDonutSmp2 plugin, int page, SortMode sortMode) {
        this(plugin, page, sortMode, null, null);
    }

    public static String getMenuTitle(UltimateDonutSmp2 plugin) {
        if (plugin != null && plugin.getConfigManager() != null && plugin.getConfigManager().getMenus() != null) {
            String menuTitle = plugin.getConfigManager().getMenus().getString("PRICE-LIST-MENU.TITLE");
            if (menuTitle != null && !menuTitle.isBlank()) {
                return menuTitle;
            }
        }
        if (plugin != null && plugin.getWorthManager() != null) {
            return plugin.getWorthManager().getBrowserTitle();
        }
        return "&8What Items Are Worth";
    }

    private FileConfiguration getMenus() {
        return plugin != null && plugin.getConfigManager() != null ? plugin.getConfigManager().getMenus() : null;
    }

    public WorthMenu(UltimateDonutSmp2 plugin, int page, SortMode sortMode, SellCategory categoryFilter, BaseMenu parentMenu) {
        this(plugin, page, sortMode, categoryFilter, null, parentMenu);
    }

    private WorthMenu(
            UltimateDonutSmp2 plugin,
            int page,
            SortMode sortMode,
            SellCategory categoryFilter,
            String filter,
            BaseMenu parentMenu
    ) {
        super(plugin,
                categoryFilter != null
                        ? ColorUtils.toComponent("&8" + categoryFilter.name().replace('_', ' ') + " ITEMS")
                        : getMenuTitle(plugin).replace("{page}", String.valueOf(Math.max(1, page))),
                plugin.getWorthManager().getBrowserSize());
        this.page = Math.max(1, page);
        this.itemsPerPage = plugin.getWorthManager().getBrowserItemsPerPage();
        this.sortMode = sortMode == null ? SortMode.CATEGORY : sortMode;
        this.categoryFilter = categoryFilter;
        this.filter = filter;
        this.parentMenu = parentMenu;
    }

    private WorthMenu with(int page, SortMode sortMode, String filter) {
        return new WorthMenu(plugin, page, sortMode, categoryFilter, filter, parentMenu);
    }

    @Override
    public void build(Player player) {
        clear();
        Material filler = getPlaceholderMaterial("PRICE-LIST-MENU", Material.GRAY_STAINED_GLASS_PANE);
        fill(filler);

        List<WorthManager.WorthBrowserEntry> entries = getSortedEntries();
        int startIndex = (page - 1) * itemsPerPage;
        int endIndex = Math.min(entries.size(), startIndex + itemsPerPage);

        for (int inventorySlot = 0; inventorySlot < itemsPerPage; inventorySlot++) {
            int entryIndex = startIndex + inventorySlot;
            if (entryIndex >= endIndex || inventorySlot >= inventory.getSize() - 9) {
                break;
            }

            set(inventorySlot, createEntry(entries.get(entryIndex)));
        }

        if (!ItemUtils.isAir(filler)) {
            ItemStack dark = ItemUtils.createPlaceholder(Material.BLACK_STAINED_GLASS_PANE);
            set(inventory.getSize() - 9, dark);
            place(Control.PREVIOUS, dark);
            place(Control.NEXT, dark);
        }
        buildControls(entries.size());
    }

    private ItemStack createEntry(WorthManager.WorthBrowserEntry entry) {
        FileConfiguration worth = plugin.getConfigManager().getWorth();
        int stackSize = Math.max(1, entry.material().getMaxStackSize());
        if (worth.getBoolean("BROWSER.SHORT-ENTRIES", false)) {
            // Without a name of our own, the game shows its name in the language and color it has for it.
            ItemStack item = new ItemStack(entry.material());
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setLore(ColorUtils.toComponentList(List.of(replaceItemPlaceholders(
                        worth.getString("BROWSER.ITEM.SHORT-LORE", "&#00FC00$ &f{unit_price_short}"),
                        entry, stackSize))));
                item.setItemMeta(meta);
            }
            return item;
        }
        return ItemUtils.createItem(
                entry.material(),
                replaceItemPlaceholders(worth.getString("BROWSER.ITEM.NAME", "&b{item}"), entry, stackSize),
                worth.getStringList("BROWSER.ITEM.LORE").stream()
                        .map(line -> replaceItemPlaceholders(line, entry, stackSize))
                        .toList()
        );
    }

    private void buildControls(int entries) {
        FileConfiguration menus = getMenus();
        if (page > 1) {
            place(Control.PREVIOUS, button(menus, "PREVIOUS-PAGE-BUTTON", Material.ARROW, "&fPrevious page",
                    List.of("&7Go to page &f{page}"), List.of(), page - 1));
        }
        if (page < getTotalPages(entries)) {
            place(Control.NEXT, button(menus, "NEXT-PAGE-BUTTON", Material.ARROW, "&fNext page",
                    List.of("&7Go to page &f{page}"), List.of(), page + 1));
        }
        place(Control.SORT, button(menus, "ORDER-BUTTON", Material.CAULDRON, "&fSort", List.of("{choices}"),
                offeredSorts().stream().map(mode -> choice(sortName(mode), mode == sortMode)).toList(), page));
        place(Control.FILTER, button(menus, "FILTER-BUTTON", Material.HOPPER, "&fFilter", List.of("{choices}"),
                filters().stream().map(name -> choice(name == null
                        ? menus.getString("PRICE-LIST-MENU.FILTER-BUTTON.EVERYTHING", "Everything")
                        : LanguageManager.translateBuiltInText(name), Objects.equals(name, filter))).toList(), page));
        place(Control.RELOAD, button(menus, "RELOAD-BUTTON", Material.ANVIL, "&fItem Prices",
                List.of("&7Load the list again"), List.of(), page));
        place(Control.INFO, ItemUtils.createItem(
                Material.BOOK,
                "&bWorth browser",
                List.of(
                        LanguageManager.filledIn("&7Page: &f{1}&7/&f{2}", page, getTotalPages(entries)),
                        LanguageManager.filledIn("&7Entries: &f{1}", entries)
                )
        ));
        place(Control.CLOSE, parentMenu != null
                ? ItemUtils.createItem(Material.BARRIER, "&cBack", List.of("&7Go back to previous menu"))
                : ItemUtils.createItem(Material.BARRIER, "&cClose", List.of("&7Close this menu")));
    }

    private void place(Control control, ItemStack item) {
        int slot = slotOf(control);
        if (slot >= 0) {
            set(slot, item);
        }
    }

    /** @param choices what {choices} in the lore stands for, one line each */
    private static ItemStack button(
            FileConfiguration menus,
            String key,
            Material fallback,
            String title,
            List<String> lore,
            List<String> choices,
            int page
    ) {
        String path = "PRICE-LIST-MENU." + key;
        Material material = ItemUtils.parseMaterial(menus.getString(path + ".MATERIAL", fallback.name()));
        List<String> lines = new ArrayList<>();
        for (String line : ItemUtils.readLore(menus, path + ".LORE", lore)) {
            if (line.contains("{choices}")) {
                lines.addAll(choices);
            } else {
                lines.add(line.replace("{page}", String.valueOf(page)));
            }
        }
        return ItemUtils.createItem(material == null ? fallback : material,
                menus.getString(path + ".TITLE", title).replace("{page}", String.valueOf(page)), lines);
    }

    private static String choice(String name, boolean active) {
        return (active ? "&#00FC88• " : "&f• ") + name;
    }

    private String sortName(SortMode mode) {
        return getMenus().getString("PRICE-LIST-MENU.ORDER-BUTTON.NAMES." + mode.name(), mode.displayName());
    }

    private List<SortMode> offeredSorts() {
        List<SortMode> offered = new ArrayList<>();
        for (String name : plugin.getConfigManager().getWorth().getStringList("BROWSER.SORTS")) {
            SortMode mode = SortMode.fromConfig(name);
            if (!offered.contains(mode)) {
                offered.add(mode);
            }
        }
        if (offered.isEmpty()) {
            return List.of(SortMode.values());
        }
        SortMode first = defaultSort(plugin);
        if (!offered.contains(first)) {
            offered.add(first);
        }
        return offered;
    }

    /** The categories of filter.yml, after null for every item. */
    private List<String> filters() {
        List<String> filters = new ArrayList<>();
        filters.add(null);
        filters.addAll(plugin.getFilterManager().categoryNames());
        return filters;
    }

    /** The buttons in the bottom row, with their place in it before BROWSER.CONTROLS was there. */
    enum Control {
        PREVIOUS(1), INFO(3), SORT(4), FILTER(-1), RELOAD(-1), NEXT(7), CLOSE(8);

        private final int formerPlace;

        Control(int formerPlace) {
            this.formerPlace = formerPlace;
        }
    }

    /** @return the slot of a button, -1 if the menu goes without it */
    private int slotOf(Control control) {
        int place = plugin.getConfigManager().getWorth()
                .getInt("BROWSER.CONTROLS." + control.name(), control.formerPlace);
        return place < 0 || place > 8 ? -1 : inventory.getSize() - 9 + place;
    }

    private Control controlAt(int slot) {
        for (Control control : Control.values()) {
            if (slotOf(control) == slot) {
                return control;
            }
        }
        return null;
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        List<WorthManager.WorthBrowserEntry> entries = getSortedEntries();
        Control control = slot < 0 ? null : controlAt(slot);
        if (control != null) {
            press(control, player, clickType.isRightClick() ? -1 : 1, entries.size());
            return;
        }

        if (slot < 0 || slot >= itemsPerPage) {
            return;
        }

        int entryIndex = ((page - 1) * itemsPerPage) + slot;
        if (entryIndex >= entries.size()) {
            return;
        }

        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
        WorthManager.WorthBrowserEntry entry = entries.get(entryIndex);
        FileConfiguration menus = getMenus();
        String format = menus != null ? menus.getString("PRICE-LIST-MENU.FORMAT", "&7Worth: &a${price}") : "&7Worth: &a${price}";
        String formattedPrice = NumberUtils.format(entry.unitWorth());
        String formattedMessage = format
                .replace("${price}", "$" + formattedPrice)
                .replace("{price}", formattedPrice)
                .replace("{item}", plugin.getWorthManager().prettifyMaterial(entry.material()))
                .replace("{category}", formatCategory(entry.categoryKey()))
                .replace("{unit_price}", formattedPrice)
                .replace("{unit_price_compact}", plugin.getCurrencyManager().formatMoneyCompact(entry.unitWorth()))
                .replace("{unit_price_formatted}", plugin.getCurrencyManager().formatMoney(entry.unitWorth()));
        player.sendMessage(ColorUtils.toComponent(formattedMessage, player));
    }

    private void press(Control control, Player player, int step, int entries) {
        WorthMenu next = switch (control) {
            case PREVIOUS -> page > 1 ? with(page - 1, sortMode, filter) : null;
            case NEXT -> page < getTotalPages(entries) ? with(page + 1, sortMode, filter) : null;
            case SORT -> with(1, sortMode.step(offeredSorts(), step), filter);
            case FILTER -> {
                List<String> filters = filters();
                yield with(1, sortMode, filters.get(Math.floorMod(filters.indexOf(filter) + step, filters.size())));
            }
            case RELOAD -> with(page, sortMode, filter);
            case INFO, CLOSE -> null;
        };
        if (next != null) {
            SoundUtils.play(player, plugin.getConfigManager().getSound(
                    control == Control.PREVIOUS || control == Control.NEXT ? "MENUS.PAGE-FLIP" : "MENUS.CLICK"));
            next.open(player);
        } else if (control == Control.CLOSE) {
            SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
            if (parentMenu != null) {
                parentMenu.open(player);
            } else {
                player.closeInventory();
            }
        }
    }

    private List<WorthManager.WorthBrowserEntry> getSortedEntries() {
        List<WorthManager.WorthBrowserEntry> entries = plugin.getWorthManager().getBrowserEntries();
        if (categoryFilter != null) {
            entries = entries.stream()
                    .filter(entry -> isEntryInCategory(entry, categoryFilter))
                    .toList();
        }
        if (filter != null) {
            Set<Material> materials = plugin.getFilterManager().resolve(filter);
            entries = entries.stream().filter(entry -> materials.contains(entry.material())).toList();
        }
        return sortMode.sort(entries);
    }

    private boolean isEntryInCategory(WorthManager.WorthBrowserEntry entry, SellCategory category) {
        if (entry.categoryKey() != null && entry.categoryKey().equalsIgnoreCase(category.getWorthSectionKey())) {
            return true;
        }
        SellCategory entryCategory = SellCategory.fromConfigKey(entry.categoryKey()).orElse(null);
        if (entryCategory == category) {
            return true;
        }
        return plugin.getShopManager().getSellCategory(new ItemStack(entry.material())) == category;
    }

    private int getTotalPages(int totalEntries) {
        return Math.max(1, (int) Math.ceil(totalEntries / (double) itemsPerPage));
    }

    private String formatCategory(String categoryKey) {
        if (categoryKey == null || categoryKey.isBlank()) {
            return "General";
        }

        String[] tokens = categoryKey.toLowerCase(Locale.US).split("_");
        StringBuilder builder = new StringBuilder();
        for (String token : tokens) {
            if (token.isEmpty()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(token.charAt(0))).append(token.substring(1));
        }
        return builder.toString();
    }

    private String replaceItemPlaceholders(
            String text,
            WorthManager.WorthBrowserEntry entry,
            int stackSize
    ) {
        double stackPrice = calculateStackPrice(entry.unitWorth(), stackSize);
        return (text == null ? "" : text)
                .replace("{item}", plugin.getWorthManager().prettifyMaterial(entry.material()))
                .replace("{category}", formatCategory(entry.categoryKey()))
                .replace("{unit_price}", NumberUtils.format(entry.unitWorth()))
                .replace("{unit_price_formatted}", plugin.getCurrencyManager().formatMoney(entry.unitWorth()))
                .replace("{unit_price_compact}", plugin.getCurrencyManager().formatMoneyCompact(entry.unitWorth()))
                .replace("{unit_price_short}", plugin.getCurrencyManager()
                        .formatCompactAmount(CurrencyManager.CurrencyType.MONEY, entry.unitWorth()))
                .replace("{stack_size}", String.valueOf(stackSize))
                .replace("{stack_price}", NumberUtils.format(stackPrice))
                .replace("{stack_price_formatted}", plugin.getCurrencyManager().formatMoney(stackPrice))
                .replace("{stack_price_compact}", plugin.getCurrencyManager().formatMoneyCompact(stackPrice));
    }

    public static double calculateStackPrice(double unitPrice, int stackSize) {
        return Math.max(0D, unitPrice) * Math.max(1, stackSize);
    }
}
