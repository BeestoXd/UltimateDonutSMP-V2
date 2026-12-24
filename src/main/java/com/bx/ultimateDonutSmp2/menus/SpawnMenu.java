package com.bx.ultimateDonutSmp2.menus;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;
import com.bx.ultimateDonutSmp2.managers.SpawnManager;

public class SpawnMenu extends TeleportAreaMenu {

    public SpawnMenu(UltimateDonutSmp2 plugin) {
        super(
                plugin,
                plugin.getConfigManager().getMenus().getString("SPAWN-PICKER-MENU.TITLE", "&8Pick a Spawn Area"),
                plugin.getConfigManager().getMenus().getInt("SPAWN-PICKER-MENU.SIZE", 54)
        );
    }

    @Override
    protected SpawnManager.AreaType getAreaType() {
        return SpawnManager.AreaType.SPAWN;
    }

    @Override
    protected String getMenuPath() {
        return "SPAWN-PICKER-MENU";
    }

    @Override
    protected String getTeleportType() {
        return "SPAWN";
    }

    @Override
    protected String getEmptyTitle() {
        return "&cNo spawn area is set up yet";
    }

    @Override
    protected String getEmptyLore() {
        return "&7There are no valid cuboid-based spawn areas yet.";
    }
}
