package com.naipret.firstjoinrtp.scheduler;

/**
 * Cancellable handle for a task scheduled through {@link TaskScheduler}.
 */
public interface ScheduledTaskHandle {

    /**
     * Cancels the underlying scheduled task if it has not yet completed.
     */
    void cancel();

    /**
     * Checks whether this task has been cancelled.
     *
     * @return True if cancelled.
     */
    boolean isCancelled();
}
