package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.utils.ColorUtils;
import com.bx.ultimateDonutSmp2.utils.ItemUtils;
import com.bx.ultimateDonutSmp2.utils.SoundUtils;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.List;

public class MediaMenu extends BaseMenu {

    private static final String MENU_PATH = "MEDIA-RANK-MENU";
    private static final String BUTTON_PATH = MENU_PATH + ".REQUIREMENTS-BUTTON";

    private int mediaButtonSlot = 13;

    public MediaMenu(UltimateDonutSmp2 plugin) {
        super(plugin, configuredTitle(plugin), configuredSize(plugin));
    }

    @Override
    public void build(Player player) {
        clear();
        fill("MEDIA-RANK-MENU", Material.BLACK_STAINED_GLASS_PANE);

        FileConfiguration menus = plugin.getConfigManager().getMenus();
        mediaButtonSlot = configuredSlot(plugin, inventory.getSize());

        String displayName = menus.getString(BUTTON_PATH + ".DISPLAY-NAME", "&eApply for the Media Rank");
        List<String> lore = menus.getStringList(BUTTON_PATH + ".LORE");

        if (lore.isEmpty()) {
            lore = List.of(
                    "&eYou qualify with one of these:",
                    "&e• &f20 viewers on average while you are live",
                    "&e• &fA YouTube video that 3,000 people watched",
                    "&e• &fA TikTok that reached 20,000 people",
                    "&e• &fA Short with 30,000 plays",
                    "",
                    "&eGood to know:",
                    "&8• &7The server address has to be visible",
                    "&8• &7Only videos from this season count",
                    "&8• &7Open a ticket on our Discord to apply",
                    "&8• &7You keep the rank for 60 days"
            );
        }

        set(mediaButtonSlot, ItemUtils.createItem(
                configuredMaterial(plugin),
                displayName,
                lore
        ));
    }

    @Override
    public void handleClick(int slot, Player player) {
        if (slot != mediaButtonSlot) {
            return;
        }

        SoundUtils.play(player, plugin.getConfigManager().getSound("MENUS.CLICK"));
        player.sendMessage(ColorUtils.toComponent("&eCreate a ticket in Discord to apply for media rank."));
        player.sendMessage(ColorUtils.toComponent("&7You only need to meet &fone&7 of the listed requirements."));
    }

    private static String configuredTitle(UltimateDonutSmp2 plugin) {
        return plugin.getConfigManager().getMenus().getString(MENU_PATH + ".TITLE", "&8Media rank");
    }

    private static int configuredSize(UltimateDonutSmp2 plugin) {
        int rawSize = plugin.getConfigManager().getMenus().getInt(MENU_PATH + ".SIZE", 27);
        if (rawSize >= 9 && rawSize <= 54 && rawSize % 9 == 0) {
            return rawSize;
        }

        plugin.getLogger().warning("invalid " + MENU_PATH + ".SIZE value '" + rawSize
                + "'. Falling back to 27.");
        return 27;
    }

    private static int configuredSlot(UltimateDonutSmp2 plugin, int inventorySize) {
        int slot = plugin.getConfigManager().getMenus().getInt(BUTTON_PATH + ".SLOT", 13);
        if (slot >= 0 && slot < inventorySize) {
            return slot;
        }

        int fallback = Math.min(13, inventorySize - 1);
        plugin.getLogger().warning("invalid " + BUTTON_PATH + ".SLOT value '" + slot
                + "'. Falling back to slot " + fallback + ".");
        return fallback;
    }

    private static Material configuredMaterial(UltimateDonutSmp2 plugin) {
        String rawMaterial = plugin.getConfigManager().getMenus()
                .getString(BUTTON_PATH + ".MATERIAL", "PINK_DYE");
        Material material = rawMaterial == null ? null : Material.matchMaterial(rawMaterial.trim().toUpperCase());
        if (material != null) {
            return material;
        }

        plugin.getLogger().warning("invalid " + BUTTON_PATH + ".MATERIAL value '" + rawMaterial
                + "'. Falling back to pink_dye.");
        return Material.PINK_DYE;
    }
}
