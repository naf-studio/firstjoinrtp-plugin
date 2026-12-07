package com.naipret.firstjoinrtp.rtp;

import com.naipret.firstjoinrtp.scheduler.ScheduledTaskHandle;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mutable session tracking one player's active RTP state and associated scheduled tasks.
 */
public class PlayerRtpSession {

    private final UUID playerId;
    private final String targetWorldName;
    private volatile RtpState state;
    private final List<ScheduledTaskHandle> tasks = new CopyOnWriteArrayList<>();

    /**
     * Creates a new session in {@link RtpState#PENDING}.
     *
     * @param playerId Subject player UUID.
     * @param targetWorldName Target world name.
     */
    public PlayerRtpSession(UUID playerId, String targetWorldName) {
        this.playerId = playerId;
        this.targetWorldName = targetWorldName;
        this.state = RtpState.PENDING;
    }

    /**
     * Returns the player UUID.
     *
     * @return Player UUID.
     */
    public UUID getPlayerId() {
        return playerId;
    }

    /**
     * Returns the target world name.
     *
     * @return Target world name.
     */
    public String getTargetWorldName() {
        return targetWorldName;
    }

    /**
     * Returns the current lifecycle state.
     *
     * @return Current {@link RtpState}.
     */
    public RtpState getState() {
        return state;
    }

    /**
     * Updates the lifecycle state.
     *
     * @param next New {@link RtpState}.
     */
    void setState(RtpState next) {
        this.state = next;
    }

    /**
     * Registers a scheduled task handle so it can be cancelled on transition or cleanup.
     *
     * @param handle Task handle to track.
     */
    public void trackTask(ScheduledTaskHandle handle) {
        if (handle != null) {
            tasks.add(handle);
        }
    }

    /**
     * Cancels all tracked tasks and clears the task list.
     */
    public void cancelTasks() {
        for (ScheduledTaskHandle handle : tasks) {
            if (!handle.isCancelled()) {
                handle.cancel();
            }
        }
        tasks.clear();
    }
}
