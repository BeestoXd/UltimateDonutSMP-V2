package com.bx.ultimateDonutSmp2.dialogs;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.menus.BaseMenu;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A screen of dialog.yml as a chest. The texts come from there, the icons from menus.yml (#448). */
final class ChestDialogMenu extends BaseMenu {

    private static final String PATH = "DIALOG-CHEST";
    private static final int PER_ROW = 7;
    private static final int PER_PAGE = 4 * PER_ROW;
    private static final int INFO_SLOT = 4;
    /** Where up to seven buttons go, so a row looks centred. */
    private static final int[][] SINGLE_ROW = {
            {}, {13}, {11, 15}, {11, 13, 15}, {10, 12, 14, 16}, {11, 12, 13, 14, 15},
            {10, 11, 12, 14, 15, 16}, {10, 11, 12, 13, 14, 15, 16}
    };

    private final ChestScreen screen;
    private final int page;
    private final Map<Integer, ChestScreen.Button> buttonsBySlot = new HashMap<>();
    private int previousSlot = -1;
    private int nextSlot = -1;

    ChestDialogMenu(UltimateDonutSmp2 plugin, ChestScreen screen, int page) {
        super(plugin, screen.title(), sizeFor(screen.buttons().size() - page * PER_PAGE));
        this.screen = screen;
        this.page = page;
    }

    /** One row above the buttons for the description and one below for going back. */
    static int sizeFor(int buttons) {
        int rows = Math.max(1, (Math.min(PER_PAGE, buttons) + PER_ROW - 1) / PER_ROW);
        return (rows + 2) * 9;
    }

    static int slotOf(int index, int buttonsOnPage) {
        return buttonsOnPage <= PER_ROW
                ? SINGLE_ROW[buttonsOnPage][index]
                : 10 + index / PER_ROW * 9 + index % PER_ROW;
    }

    @Override
    public void build(Player player) {
        clear();
        buttonsBySlot.clear();
        fill(PATH, Material.GRAY_STAINED_GLASS_PANE);

        if (screen.item() != null || !screen.texts().isEmpty()) {
            ItemStack info = screen.item() != null
                    ? screen.item().clone()
                    : new ItemStack(material("INFO-MATERIAL", Material.BOOK));
            set(INFO_SLOT, named(info, screen.title(), screen.texts()));
        }

        int first = page * PER_PAGE;
        int onPage = Math.min(PER_PAGE, screen.buttons().size() - first);
        for (int index = 0; index < onPage; index++) {
            place(slotOf(index, onPage), screen.buttons().get(first + index));
        }

        int size = inventory.getSize();
        if (screen.exit() != null) {
            int slot = size - 5;
            set(slot, named(new ItemStack(material("BACK-MATERIAL", Material.ARROW)),
                    screen.exit().name(), screen.exit().lore()));
            buttonsBySlot.put(slot, screen.exit());
        }
        FileConfiguration menus = plugin.getConfigManager().getMenus();
        Material arrow = ItemUtils.parseMaterial(menus.getString("GLOBAL.PAGING.MATERIAL", "ARROW"));
        if (page > 0) {
            previousSlot = size - 9;
            set(previousSlot, ItemUtils.createItem(arrow == null ? Material.ARROW : arrow,
                    menus.getString("GLOBAL.PAGING.RETURN-BUTTON", "&aBack"),
                    menus.getStringList("GLOBAL.PAGING.RETURN-LORE")));
        }
        if (first + PER_PAGE < screen.buttons().size()) {
            nextSlot = size - 1;
            set(nextSlot, ItemUtils.createItem(arrow == null ? Material.ARROW : arrow,
                    menus.getString("GLOBAL.PAGING.FORWARD-BUTTON", "&aNext"),
                    menus.getStringList("GLOBAL.PAGING.FORWARD-LORE")));
        }
    }

    private void place(int slot, ChestScreen.Button button) {
        ItemStack icon = button.icon() != null ? button.icon().clone() : iconFor(button);
        set(slot, named(icon, button.name(), button.lore()));
        buttonsBySlot.put(slot, button);
    }

    @Override
    public void handleClick(int slot, Player player) {
        if (slot == previousSlot || slot == nextSlot) {
            playPageTurn(player);
            new ChestDialogMenu(plugin, screen, slot == nextSlot ? page + 1 : page - 1).open(player);
            return;
        }
        ChestScreen.Button button = buttonsBySlot.get(slot);
        if (button != null && !button.isInert()) {
            playButtonClick(player);
            plugin.getChestDialogs().press(player, screen, button);
        }
    }

    /** An older copy of a screen can show homes or friends that are gone by now. */
    @Override
    public boolean isEscBackTarget() {
        return false;
    }

    private ItemStack iconFor(ChestScreen.Button button) {
        if (button.isInert()) {
            return new ItemStack(material("LOCKED-MATERIAL", Material.RED_STAINED_GLASS_PANE));
        }
        ConfigurationSection icons = plugin.getConfigManager().getMenus().getConfigurationSection(PATH + ".ICONS");
        String key = iconKey(icons == null ? List.of() : icons.getKeys(false),
                button.iconName() != null ? button.iconName()
                        : button.action() != null ? button.action() : button.command());
        Material material = key == null ? null : ItemUtils.parseMaterial(icons.getString(key));
        return new ItemStack(material == null ? material("OTHER-MATERIAL", Material.PAPER) : material);
    }

    /** The longest key the action starts with, so {@code teleport_home} covers {@code teleport_home_2}. */
    static String iconKey(Iterable<String> keys, String action) {
        String best = null;
        for (String key : keys) {
            if ((action.equals(key) || action.startsWith(key + "_")) && (best == null || key.length() > best.length())) {
                best = key;
            }
        }
        return best;
    }

    private static ItemStack named(ItemStack item, String name, List<String> lore) {
        ItemStack text = ItemUtils.createItem(Material.PAPER, name, lore.stream()
                .map(line -> line.startsWith("&") || line.startsWith("\u00a7") ? line : "&7" + line)
                .toList());
        ItemMeta from = text.getItemMeta();
        ItemMeta to = item.getItemMeta();
        if (from != null && to != null) {
            to.setDisplayName(from.getDisplayName());
            to.setLore(from.getLore() == null ? new ArrayList<>() : from.getLore());
            item.setItemMeta(to);
        }
        return item;
    }

    private Material material(String key, Material fallback) {
        Material material = ItemUtils.parseMaterial(
                plugin.getConfigManager().getMenus().getString(PATH + "." + key, fallback.name()));
        return material == null ? fallback : material;
    }
}
