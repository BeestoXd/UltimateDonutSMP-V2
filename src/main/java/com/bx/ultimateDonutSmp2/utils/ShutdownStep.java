package com.bx.ultimateDonutSmp2.utils;

import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * One part of the plugin's shutdown. An error in it is reported and never keeps the parts after it
 * from saving (#434).
 */
public final class ShutdownStep {

    private ShutdownStep() {
    }

    /**
     * @param part what is shut down, nothing happens if it is null because the plugin never got to
     *             create it
     */
    public static <T> void run(Logger logger, T part, Consumer<T> action) {
        if (part == null) {
            return;
        }
        try {
            action.accept(part);
        } catch (Exception | LinkageError error) {
            logger.log(Level.SEVERE, "Something went wrong while shutting down "
                    + (part instanceof String name ? name : part.getClass().getSimpleName())
                    + ". Everything after it is still saved.", error);
        }
    }
}
