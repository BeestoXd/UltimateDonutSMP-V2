package com.bx.ultimateDonutSmp2.tasks;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;

/**
 * Keeps the balance under every player's name up to date. The client draws the line itself, so
 * there is no position to maintain and this only has to keep up with money changing hands.
 */
public class MoneyNametagTask implements Runnable {

    private final UltimateDonutSmp2 plugin;

    public MoneyNametagTask(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        plugin.getMoneyNametagManager().updateAll();
    }

    public static IntervalTask create(UltimateDonutSmp2 plugin) {
        plugin.getMoneyNametagManager().purgeOrphanedDisplays();
        return new IntervalTask(() -> plugin.getMoneyNametagManager().getUpdateIntervalTicks(),
                ticks -> plugin.getSpigotScheduler().runGlobalTimer(new MoneyNametagTask(plugin), ticks, ticks));
    }
}
