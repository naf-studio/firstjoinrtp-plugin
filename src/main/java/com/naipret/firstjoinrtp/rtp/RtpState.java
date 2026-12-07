package com.naipret.firstjoinrtp.rtp;

/**
 * Lifecycle states of a player's first-join random teleportation sequence.
 */
public enum RtpState {
    /** Initial delay before dispatching teleportation. */
    PENDING,
    /** Teleport search or external command dispatched; waiting for landing. */
    AWAITING_TELEPORT,
    /** Landing completed and post-RTP actions triggered; post-teleport protection active. */
    GRACE_PERIOD,
    /** Sequence finalized and all temporary protections removed. */
    COMPLETED
}
