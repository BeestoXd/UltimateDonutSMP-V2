package com.bx.ultimateDonutSmp2.utils;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShutdownStepTest {

    @Test
    void anErrorInOnePartDoesNotStopTheNext() {
        List<String> done = new ArrayList<>();
        List<LogRecord> reported = new ArrayList<>();
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                reported.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });

        ShutdownStep.run(logger, "hide", part -> {
            throw new IllegalStateException("Plugin attempted to register task while disabled");
        });
        ShutdownStep.run(logger, "orders", part -> {
            throw new NoClassDefFoundError("net/example/Missing");
        });
        ShutdownStep.run(logger, null, part -> done.add("a part that was never created"));
        ShutdownStep.run(logger, "players", done::add);

        assertEquals(List.of("players"), done);
        assertEquals(2, reported.size());
        assertTrue(reported.get(0).getMessage().contains("hide"));
    }
}
