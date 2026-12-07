package com.naipret.firstjoinrtp.scheduler;

import com.tcoded.folialib.FoliaLib;
import com.tcoded.folialib.impl.PlatformScheduler;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * {@link TaskScheduler} implementation backed by FoliaLib for Spigot, Paper, and Folia compatibility.
 */
public class FoliaTaskScheduler implements TaskScheduler {

    private final PlatformScheduler scheduler;

    /**
     * Creates a scheduler wrapping FoliaLib for the given plugin.
     *
     * @param plugin Parent plugin instance.
     */
    public FoliaTaskScheduler(JavaPlugin plugin) {
        this.scheduler = new FoliaLib(plugin).getScheduler();
    }

    @Override
    public void runGlobal(Runnable task) {
        scheduler.runNextTick(wrapped -> task.run());
    }

    @Override
    public ScheduledTaskHandle runGlobalLater(Runnable task, long delayTicks) {
        long safeDelay = Math.max(1L, delayTicks);
        WrappedTask wrapped = scheduler.runLater(task, safeDelay);
        return wrap(wrapped);
    }

    @Override
    public void runAsync(Runnable task) {
        scheduler.runAsync(wrapped -> task.run());
    }

    @Override
    public void runAtLocation(Location location, Runnable task) {
        scheduler.runAtLocation(location, wrapped -> task.run());
    }

    @Override
    public ScheduledTaskHandle runAtLocationLater(Location location, Runnable task, long delayTicks) {
        long safeDelay = Math.max(1L, delayTicks);
        WrappedTask wrapped = scheduler.runAtLocationLater(location, task, safeDelay);
        return wrap(wrapped);
    }

    @Override
    public void runAtEntity(Entity entity, Runnable task) {
        scheduler.runAtEntity(entity, wrapped -> task.run());
    }

    @Override
    public ScheduledTaskHandle runAtEntityLater(Entity entity, Runnable task, long delayTicks) {
        long safeDelay = Math.max(1L, delayTicks);
        WrappedTask wrapped = scheduler.runAtEntityLater(entity, task, () -> {
            // Entity retired before task execution; no action required.
        }, safeDelay);
        return wrap(wrapped);
    }

    @Override
    public CompletableFuture<Boolean> teleportAsync(Player player, Location location) {
        return scheduler.teleportAsync(player, location);
    }

    @Override
    public void cancelAllTasks() {
        scheduler.cancelAllTasks();
    }

    private static ScheduledTaskHandle wrap(WrappedTask wrapped) {
        if (wrapped == null) {
            return new NoOpTaskHandle();
        }
        return new WrappedTaskHandle(wrapped);
    }

    private static final class WrappedTaskHandle implements ScheduledTaskHandle {
        private final WrappedTask wrapped;

        private WrappedTaskHandle(WrappedTask wrapped) {
            this.wrapped = wrapped;
        }

        @Override
        public void cancel() {
            wrapped.cancel();
        }

        @Override
        public boolean isCancelled() {
            return wrapped.isCancelled();
        }
    }

    private static final class NoOpTaskHandle implements ScheduledTaskHandle {
        @Override
        public void cancel() {
            // No underlying task to cancel.
        }

        @Override
        public boolean isCancelled() {
            return true;
        }
    }
}
