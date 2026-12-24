package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.SpawnManager;

public class AfkMenu extends TeleportAreaMenu {

    public AfkMenu(UltimateDonutSmp2 plugin) {
        super(
                plugin,
                plugin.getConfigManager().getMenus().getString("AFK-PICKER-MENU.TITLE", "&8Pick an AFK Area"),
                plugin.getConfigManager().getMenus().getInt("AFK-PICKER-MENU.SIZE", 54)
        );
    }

    @Override
    protected SpawnManager.AreaType getAreaType() {
        return SpawnManager.AreaType.AFK;
    }

    @Override
    protected String getMenuPath() {
        return "AFK-PICKER-MENU";
    }

    @Override
    protected String getTeleportType() {
        return "AFK";
    }

    @Override
    protected String getEmptyTitle() {
        return "&cNo AFK area is set up yet";
    }

    @Override
    protected String getEmptyLore() {
        return "&7There are no valid cuboid-based AFK areas yet.";
    }
}
