package com.bx.ultimateDonutSmp2.tasks;

import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IntervalTaskTest {

    private final List<String> log = new ArrayList<>();
    private long setting = 1200;

    @Test
    void aReloadStartsTheTaskAgainOnlyWithAnotherInterval() {
        IntervalTask task = new IntervalTask(() -> setting, this::start);

        task.refresh();
        task.refresh();
        setting = 100;
        task.refresh();
        task.refresh();

        assertEquals(List.of("start 1200", "cancel 1200", "start 100"), log);
    }

    private BukkitTask start(long ticks) {
        log.add("start " + ticks);
        return (BukkitTask) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{BukkitTask.class},
                (proxy, method, arguments) -> {
                    log.add(method.getName() + " " + ticks);
                    return null;
                });
    }
}
