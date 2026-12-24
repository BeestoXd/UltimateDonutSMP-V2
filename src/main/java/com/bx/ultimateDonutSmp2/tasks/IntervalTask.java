package com.bx.ultimateDonutSmp2.tasks;

import org.bukkit.scheduler.BukkitTask;

import java.util.function.LongFunction;
import java.util.function.LongSupplier;

/** A repeating task whose interval is a setting. After a reload it goes on with the new one. */
public final class IntervalTask {

    private final LongSupplier interval;
    private final LongFunction<BukkitTask> start;
    private BukkitTask task;
    private long current;

    /**
     * @param interval reads the setting, in ticks
     * @param start    starts the task with an interval in ticks
     */
    IntervalTask(LongSupplier interval, LongFunction<BukkitTask> start) {
        this.interval = interval;
        this.start = start;
    }

    /** Starts the task. One that runs already is only started again when its interval changed. */
    public void refresh() {
        long wanted = interval.getAsLong();
        if (task != null) {
            if (wanted == current) {
                return;
            }
            task.cancel();
        }
        current = wanted;
        task = start.apply(wanted);
    }
}
