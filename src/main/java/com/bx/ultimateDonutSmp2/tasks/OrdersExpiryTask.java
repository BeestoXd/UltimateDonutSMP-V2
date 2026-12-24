package com.bx.ultimateDonutSmp2.tasks;

import com.bx.ultimateDonutSmp2.UltimateDonutSmp2;

public class OrdersExpiryTask implements Runnable {

    private final UltimateDonutSmp2 plugin;

    private OrdersExpiryTask(UltimateDonutSmp2 plugin) {
        this.plugin = plugin;
    }

    public static IntervalTask create(UltimateDonutSmp2 plugin) {
        return new IntervalTask(
                () -> Math.max(20L, plugin.getConfigManager().getOrders().getLong("SETTINGS.EXPIRE_CHECK_SECONDS", 30L) * 20L),
                ticks -> plugin.getSpigotScheduler().runGlobalTimer(new OrdersExpiryTask(plugin), ticks, ticks));
    }

    @Override
    public void run() {
        if (plugin.getOrdersManager() != null && plugin.getOrdersManager().isEnabled()) {
            plugin.getOrdersManager().expireOrders();
        }
    }
}
