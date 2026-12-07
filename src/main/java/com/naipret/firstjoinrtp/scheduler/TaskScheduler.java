package com.naipret.firstjoinrtp.scheduler;

import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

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
     * Executes a task asynchronously off the server tick threads.
     *
     * @param task Task to execute.
     */
    void runAsync(Runnable task);

    /**
     * Executes a task on the region thread owning the target location.
     *
     * @param location Target world location.
     * @param task Task to execute.
     */
    void runAtLocation(Location location, Runnable task);

    /**
     * Executes a task on the region thread owning the target location after a tick delay.
     *
     * @param location Target world location.
     * @param task Task to execute.
     * @param delayTicks Delay in server ticks.
     * @return Handle for task cancellation.
     */
    ScheduledTaskHandle runAtLocationLater(Location location, Runnable task, long delayTicks);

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
     * Teleports a player to the destination location asynchronously when supported.
     *
     * @param player Player to teleport.
     * @param location Target destination.
     * @return Future resolving to true if the teleport succeeded.
     */
    CompletableFuture<Boolean> teleportAsync(Player player, Location location);

    /**
     * Cancels all pending tasks registered by this plugin.
     */
    void cancelAllTasks();
}
