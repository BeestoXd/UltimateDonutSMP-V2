package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.CurrencyManager;
import com.bx.ultimateDonutSmp2.managers.ShopManager;
import com.bx.ultimateDonutSmp2.models.SellCategory;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SellProgressMenu extends BaseMenu {

    private static final int SIZE = 54;
    private static final int TYPE_BUTTON_SLOT = 4;
    private static final int BACK_BUTTON_SLOT = 49;
    private static final int PREVIOUS_BUTTON_SLOT = 48;
    private static final int NEXT_BUTTON_SLOT = 50;
    private static final List<Integer> PROGRESS_SLOTS = List.of(
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33
    );

    private final SellCategory category;

    public SellProgressMenu(UltimateDonutSmp2 plugin, SellCategory category) {
        super(plugin, plugin.getConfigManager().getMenus().getString(
                "SELL-PROGRESS-MENU.TITLE." + category.getConfigKey(),
                "&8Sell progress"
        ), SIZE);
        this.category = category;
    }

    @Override
    public void build(Player player) {
        clear();
        fill("SELL-PROGRESS-MENU", Material.GRAY_STAINED_GLASS_PANE);

        FileConfiguration menus = plugin.getConfigManager().getMenus();
        buildTypeButton(menus);
        buildProgressButtons(player, menus);
        buildBackButton(menus);
        buildCategoryButtons(menus);
    }

    @Override
    public void handleClick(int slot, Player player) {
        if (slot == TYPE_BUTTON_SLOT) {
            SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
            new WorthMenu(plugin, 1, WorthMenu.SortMode.CATEGORY, category, this).open(player);
            return;
        }

        if (slot == PREVIOUS_BUTTON_SLOT || slot == NEXT_BUTTON_SLOT) {
            SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
            new SellProgressMenu(plugin, neighbour(slot == NEXT_BUTTON_SLOT ? 1 : -1)).open(player);
            return;
        }

        if (slot != BACK_BUTTON_SLOT) {
            return;
        }

        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
        new SellMenu(plugin).open(player);
    }

    private void buildTypeButton(FileConfiguration menus) {
        String path = "SELL-PROGRESS-MENU.TYPE-ICON";
        Material material = ItemUtils.parseMaterial(
                menus.getString(path + ".MATERIAL." + category.getConfigKey(), "STONE")
        );
        String title = menus.getString(path + ".TITLE." + category.getConfigKey(), "&f" + category.name());
        List<String> lore = menus.getStringList(path + ".LORE." + category.getConfigKey());
        if (lore.isEmpty() || lore.stream().noneMatch(line -> line.toLowerCase(Locale.US).contains("click") || line.contains("►"))) {
            List<String> updatedLore = new java.util.ArrayList<>(lore);
            updatedLore.add("");
            updatedLore.add("&e► Click to view items in this category");
            lore = updatedLore;
        }
        set(TYPE_BUTTON_SLOT, ItemUtils.createItem(material, title, lore));
    }

    private void buildProgressButtons(Player player, FileConfiguration menus) {
        Map<SellCategory, Double> progress = plugin.getShopManager().getSellProgress(player.getUniqueId());
        ShopManager.SellProgressInfo info = plugin.getShopManager().getSellProgressInfo(progress, category);
        List<Long> levels = menus.getLongList("SELL-PROGRESS-MENU.LEVEL");

        for (int index = 0; index < Math.min(levels.size(), PROGRESS_SLOTS.size()); index++) {
            int slot = PROGRESS_SLOTS.get(index);
            long targetGoal = levels.get(index);

            if (index < info.completedLevels()) {
                String title = menus.getString("SELL-PROGRESS-MENU.FINISHED-TIER-BUTTON.TITLE", "&aCompleted");
                Material material = ItemUtils.parseMaterial(
                        menus.getString("SELL-PROGRESS-MENU.FINISHED-TIER-BUTTON.MATERIAL", "LIME_STAINED_GLASS_PANE")
                );
                List<String> lore = applyProgressPlaceholders(
                        menus.getStringList("SELL-PROGRESS-MENU.FINISHED-TIER-BUTTON.LORE"),
                        getTierMultiplier(index),
                        100,
                        targetGoal,
                        targetGoal,
                        buildCompletedBar(menus)
                );
                set(slot, ItemUtils.createItem(material, title, lore));
                continue;
            }

            if (index == info.completedLevels() && !info.maxed()) {
                String title = menus.getString("SELL-PROGRESS-MENU.CURRENT-TIER-BUTTON.TITLE", "&eWorking");
                Material material = ItemUtils.parseMaterial(
                        menus.getString("SELL-PROGRESS-MENU.CURRENT-TIER-BUTTON.MATERIAL", "YELLOW_STAINED_GLASS_PANE")
                );
                List<String> lore = applyProgressPlaceholders(
                        menus.getStringList("SELL-PROGRESS-MENU.CURRENT-TIER-BUTTON.LORE"),
                        info.nextMultiplierDisplay(),
                        info.percentage(),
                        info.earned(),
                        info.nextGoal(),
                        info.progressBar()
                );
                set(slot, ItemUtils.createItem(material, title, lore));
            }
        }
    }

    private void buildBackButton(FileConfiguration menus) {
        Material material = ItemUtils.parseMaterial(
                menus.getString("SELL-PROGRESS-MENU.RETURN-BUTTON.MATERIAL",
                menus.getString("GLOBAL.PAGING.MATERIAL", "BARRIER"))
        );
        String title = menus.getString("GLOBAL.PAGING.RETURN-BUTTON", "&cBack");
        List<String> lore = menus.getStringList("GLOBAL.PAGING.RETURN-LORE");
        set(BACK_BUTTON_SLOT, ItemUtils.createItem(material, title, lore));
    }

    /** Category before (-1) or after (+1) this one, wrapping around. */
    private SellCategory neighbour(int step) {
        SellCategory[] all = SellCategory.values();
        return all[Math.floorMod(category.ordinal() + step, all.length)];
    }

    private void buildCategoryButtons(FileConfiguration menus) {
        setCategoryButton(menus, PREVIOUS_BUTTON_SLOT, "PREVIOUS-BUTTON", "&e◄ Previous Category", neighbour(-1));
        setCategoryButton(menus, NEXT_BUTTON_SLOT, "FORWARD-BUTTON", "&eNext Category ►", neighbour(1));
    }

    private void setCategoryButton(FileConfiguration menus, int slot, String key, String defaultTitle, SellCategory target) {
        String path = "SELL-PROGRESS-MENU." + key;
        Material material = ItemUtils.parseMaterial(menus.getString(path + ".MATERIAL", "ARROW"));
        String title = menus.getString(path + ".TITLE", defaultTitle);
        String targetName = menus.getString(
                "SELL-PROGRESS-MENU.TYPE-ICON.TITLE." + target.getConfigKey(), target.name());
        List<String> lore = menus.getStringList(path + ".LORE").stream()
                .map(line -> line.replace("{category}", targetName))
                .toList();
        if (lore.isEmpty()) {
            lore = List.of("&7Go to: " + targetName);
        }
        set(slot, ItemUtils.createItem(material, title, lore));
    }

    private List<String> applyProgressPlaceholders(
            List<String> lore,
            String nextMultiplier,
            int percentage,
            double currentEarned,
            double nextGoal,
            String progressBar
    ) {
        return lore.stream()
                .map(line -> line
                        .replace("{next_multiplier}", nextMultiplier)
                        .replace("{porcentage}", String.valueOf(percentage))
                        .replace("{current_earned}", plugin.getCurrencyManager().formatCompactAmount(CurrencyManager.CurrencyType.MONEY, currentEarned))
                        .replace("{next_goal}", plugin.getCurrencyManager().formatCompactAmount(CurrencyManager.CurrencyType.MONEY, nextGoal))
                        .replace("{porcentage_level}", progressBar))
                .toList();
    }

    private String getTierMultiplier(int index) {
        return String.format(Locale.US, "%.1fx", 1.0 + ((index + 1) * 0.1));
    }

    private String buildCompletedBar(FileConfiguration menus) {
        String symbol = menus.getString("SELL-PROGRESS-MENU.BAR", "\u25A0");
        return "&#6BF18D" + symbol.repeat(10);
    }
}
