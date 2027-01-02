package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.LanguageManager;
import com.bx.ultimateDonutSmp2.managers.ShopManager;
import com.bx.ultimateDonutSmp2.models.PlayerData;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.NumberUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The chest of /shardshop, with the layout of donutsmp.net.
 * Empty slots stay empty; the bottom row only shows shard balance and Ranks.
 */
public final class ShardShopMenu extends BaseMenu {

    public static final String MENU_SECTION = "SHARD-STORE";

    private final Map<Integer, ShopManager.ShopItem> slotItems = new HashMap<>();
    private int balanceSlot = 49;
    private int ranksSlot = 50;

    public ShardShopMenu(UltimateDonutSmp2 plugin) {
        super(
                plugin,
                // Only texts with a color code are translated where they get their colors. This title has none,
                // so that it looks like the title of any other chest.
                LanguageManager.translateBuiltInText(
                        plugin.getConfigManager().getShop().getString(MENU_SECTION + ".TITLE", "Shard Shop")),
                clampSize(plugin.getConfigManager().getShop().getInt(MENU_SECTION + ".SIZE", 54))
        );
    }

    public static void openShop(UltimateDonutSmp2 plugin, Player player) {
        String legacySection = resolveLegacyShardSection(plugin.getConfigManager().getShop());
        if (legacySection != null) {
            new ShopMenu(plugin, legacySection).open(player);
            return;
        }
        new ShardShopMenu(plugin).open(player);
    }

    static String resolveLegacyShardSection(FileConfiguration shop) {
        if (shop == null || !shop.getBoolean("SHOP-GUI.USE-LEGACY-SHARD-SHOP", false)) {
            return null;
        }
        String configured = shop.getString("CATEGORIES.SHARD.OPENS-PAGE", "SHARD-SHOP-PAGE");
        if (configured == null || configured.isBlank()) {
            configured = "SHARD-SHOP-PAGE";
        }
        String trimmed = configured.trim();
        return shop.isConfigurationSection(trimmed) ? trimmed : null;
    }

    @Override
    public void build(Player player) {
        clear();
        slotItems.clear();

        ConfigurationSection menu = plugin.getConfigManager().getShop().getConfigurationSection(MENU_SECTION);
        ConfigurationSection buttons = menu == null ? null : menu.getConfigurationSection("BUTTONS");
        balanceSlot = slot(buttons, "BALANCE", 49);
        ranksSlot = slot(buttons, "RANKS", 50);

        for (ShopManager.ShopItem item : plugin.getShopManager().loadMenuItems(MENU_SECTION)) {
            if (item.slot() < 0 || item.slot() >= inventory.getSize()) {
                continue;
            }
            set(item.slot(), plugin.getShopManager().createDisplay(item, item.lore()));
            slotItems.put(item.slot(), item);
        }

        set(balanceSlot, createBalanceButton(player, buttons));
        set(ranksSlot, createRanksButton(buttons));
    }

    @Override
    public void handleClick(int slot, Player player, ClickType clickType) {
        if (slot == ranksSlot) {
            click(player);
            openRanks(player);
            return;
        }
        if (slot == balanceSlot) {
            click(player);
            openShardsPage(player);
            return;
        }

        ShopManager.ShopItem item = slotItems.get(slot);
        if (item == null) {
            return;
        }

        click(player);
        if (lacksShards(player, item) && openShardsPage(player)) {
            return;
        }
        new PurchaseShopMenu(plugin, item, MENU_SECTION, 0).open(player);
    }

    /** The page that says where to get more shards. Without dialogs or a store address there is none. */
    private boolean openShardsPage(Player player) {
        return plugin.getDialogManager() != null && plugin.getDialogManager().openShards(player);
    }

    private boolean lacksShards(Player player, ShopManager.ShopItem item) {
        PlayerData data = plugin.getPlayerDataManager().get(player);
        if (data == null || item.currency() != ShopManager.Currency.SHARD) {
            return false;
        }
        int quantity = plugin.getShopManager().getPurchaseRestriction(item).minQuantity();
        return !data.hasShards(Math.round(item.pricePerUnit() * quantity));
    }

    private ItemStack createBalanceButton(Player player, ConfigurationSection buttons) {
        ConfigurationSection section = buttons == null ? null : buttons.getConfigurationSection("BALANCE");
        Material material = ItemUtils.parseMaterial(
                section == null ? "AMETHYST_SHARD" : section.getString("MATERIAL", "AMETHYST_SHARD")
        );
        String name = section == null ? "&fShard Shop" : section.getString("NAME", "&fShard Shop");
        List<String> lore = section == null
                ? List.of("&7You have <shard> &#B34BFF&l{shards}", "", "&7&oVisit our website to purchase shards")
                : section.getStringList("LORE");

        PlayerData data = plugin.getPlayerDataManager() == null ? null : plugin.getPlayerDataManager().get(player);
        long shards = data == null ? 0L : data.getShards();
        String amount = NumberUtils.formatNice(shards);
        lore = lore.stream().map(line -> line.replace("{shards}", amount)).toList();

        return ItemUtils.hideMenuNoise(ItemUtils.keepLinesWhole(ItemUtils.createItem(material, name, lore)), true);
    }

    private ItemStack createRanksButton(ConfigurationSection buttons) {
        ConfigurationSection section = buttons == null ? null : buttons.getConfigurationSection("RANKS");
        String name = section == null ? "&fRanks" : section.getString("NAME", "&fRanks");
        List<String> lore = section == null
                ? List.of("&7&oClick to view")
                : section.getStringList("LORE");
        Material material = ItemUtils.parseMaterial(
                section == null ? "PLAYER_HEAD" : section.getString("MATERIAL", "PLAYER_HEAD")
        );
        String texture = section == null ? "" : section.getString("HEAD-TEXTURE", "");

        ItemStack item;
        if (material == Material.PLAYER_HEAD && texture != null && !texture.isBlank()) {
            item = ItemUtils.createHeadFromSkinUrl(texture, name, lore);
        } else {
            // An unowned player head is Minecraft's default Steve, like on donutsmp.net.
            item = ItemUtils.createItem(material, name, lore);
        }
        return ItemUtils.hideMenuNoise(ItemUtils.keepLinesWhole(item), true);
    }

    private void openRanks(Player player) {
        if (!plugin.getConfigManager().isCommandEnabled("RANKS")) {
            player.sendMessage(ColorUtils.toComponent("&cRanks command is currently disabled."));
            return;
        }
        if (plugin.getDialogManager() != null && plugin.getDialogManager().openRanks(player)) {
            return;
        }
        RanksMenu menu = new RanksMenu(plugin);
        if (!menu.hasValidButtons()) {
            player.sendMessage(ColorUtils.toComponent("&cThe ranks menu has no usable buttons configured."));
            return;
        }
        menu.open(player);
    }

    private static int slot(ConfigurationSection buttons, String key, int fallback) {
        if (buttons == null) {
            return fallback;
        }
        return buttons.getInt(key + ".SLOT", fallback);
    }

    private static int clampSize(int configuredSize) {
        if (configuredSize < 9) {
            return 54;
        }
        if (configuredSize > 54) {
            return 54;
        }
        return configuredSize - (configuredSize % 9);
    }

    private void click(Player player) {
        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
    }

    @Override
    public boolean isSameScreen(BaseMenu other) {
        return other instanceof ShardShopMenu;
    }
}
