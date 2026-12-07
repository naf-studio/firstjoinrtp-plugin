package com.naipret.firstjoinrtp.scheduler;

import org.bukkit.entity.Entity;

/**
 * Platform-independent scheduler abstraction supporting Spigot, Paper, and Folia.
 */
public interface TaskScheduler {

    /**
     * Executes a task on the global region thread.
     *
     * @param task Task to execute.
     */
    void runGlobal(Runnable task);

    /**
     * Executes a task on the global region thread after a tick delay.
     *
     * @param task Task to execute.
     * @param delayTicks Delay in server ticks.
     * @return Handle for task cancellation.
     */
    ScheduledTaskHandle runGlobalLater(Runnable task, long delayTicks);

    /**
     * Executes a task on the thread owning the specified entity.
     *
     * @param entity Target entity.
     * @param task Task to execute.
     */
    void runAtEntity(Entity entity, Runnable task);

    /**
     * Executes a task on the thread owning the specified entity after a tick delay.
     *
     * @param entity Target entity.
     * @param task Task to execute.
     * @param delayTicks Delay in server ticks.
     * @return Handle for task cancellation.
     */
    ScheduledTaskHandle runAtEntityLater(Entity entity, Runnable task, long delayTicks);

    /**
     * Cancels all pending tasks registered by this plugin.
     */
    void cancelAllTasks();
}
