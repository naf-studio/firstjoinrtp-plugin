package com.naipret.firstjoinrtp.scheduler;

import com.tcoded.folialib.FoliaLib;
import com.tcoded.folialib.impl.PlatformScheduler;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * {@link TaskScheduler} implementation backed by FoliaLib for Spigot, Paper, and Folia compatibility.
 */
public class FoliaTaskScheduler implements TaskScheduler {

    private static final Runnable NO_OP = () -> {
    };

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
    public void runAtEntity(Entity entity, Runnable task) {
        scheduler.runAtEntity(entity, wrapped -> task.run());
    }

    @Override
    public ScheduledTaskHandle runAtEntityLater(Entity entity, Runnable task, long delayTicks) {
        long safeDelay = Math.max(1L, delayTicks);
        WrappedTask wrapped = scheduler.runAtEntityLater(entity, task, NO_OP, safeDelay);
        return wrap(wrapped);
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
        }

        @Override
        public boolean isCancelled() {
            return true;
        }
    }
}
