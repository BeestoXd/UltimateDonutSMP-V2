package com.bx.ultimateDonutSmp2.utils;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** During onDisable the server refuses every task. Nothing may get lost or break because of it (#434). */
class SchedulerWhileDisabledTest {

    private final SpigotScheduler scheduler = new SpigotScheduler(proxy(Plugin.class));
    private final List<String> done = new ArrayList<>();

    @Test
    void whatIsDueNowStillRuns() {
        assertNull(scheduler.runGlobal(() -> done.add("global")));
        assertNull(scheduler.runEntity(proxy(Player.class), () -> done.add("inventory")));
        assertNull(scheduler.runAsync(() -> done.add("database")));

        assertEquals(List.of("global", "inventory", "database"), done);
    }

    @Test
    void whatIsDueLaterIsDropped() {
        assertNull(scheduler.runGlobalLater(() -> done.add("later"), 20L));
        assertNull(scheduler.runGlobalTimer(() -> done.add("timer"), 1L, 1L));
        assertNull(scheduler.runEntityLater(proxy(Player.class), () -> done.add("entity"), 2L));

        assertEquals(List.of(), done);
    }

    @Test
    void aTaskThatFailsDoesNotStopTheOthers() {
        scheduler.runGlobal(() -> {
            throw new IllegalStateException("nobody there");
        });
        scheduler.runGlobal(() -> done.add("next"));

        assertEquals(List.of("next"), done);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type) {
        Logger silent = Logger.getAnonymousLogger();
        silent.setLevel(Level.OFF);
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) ->
                "getLogger".equals(method.getName()) ? silent
                        : method.getReturnType() == boolean.class ? false : null);
    }
}
