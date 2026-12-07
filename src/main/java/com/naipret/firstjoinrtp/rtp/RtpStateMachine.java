package com.naipret.firstjoinrtp.rtp;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Deterministic state machine managing player transitions across
 * {@link RtpState#PENDING}, {@link RtpState#AWAITING_TELEPORT},
 * {@link RtpState#GRACE_PERIOD}, and {@link RtpState#COMPLETED}.
 */
public class RtpStateMachine {

    private final ConcurrentHashMap<UUID, PlayerRtpSession> sessions = new ConcurrentHashMap<>();

    /**
     * Starts a new session in {@link RtpState#PENDING} if no active session exists for the player.
     *
     * @param playerId Player UUID.
     * @param targetWorldName Target world name.
     * @return New session if created, or empty if the player already has an active session.
     */
    public Optional<PlayerRtpSession> beginSession(UUID playerId, String targetWorldName) {
        PlayerRtpSession created = new PlayerRtpSession(targetWorldName);
        PlayerRtpSession existing = sessions.putIfAbsent(playerId, created);
        if (existing != null) {
            return Optional.empty();
        }
        return Optional.of(created);
    }

    /**
     * Atomically transitions a player's session from {@code expected} to {@code next}.
     *
     * @param playerId Player UUID.
     * @param expected Required current state.
     * @param next Target state.
     * @return True if the transition succeeded.
     */
    public boolean transition(UUID playerId, RtpState expected, RtpState next) {
        PlayerRtpSession session = sessions.get(playerId);
        if (session == null) {
            return false;
        }
        synchronized (session) {
            if (session.getState() != expected) {
                return false;
            }
            session.setState(next);
            return true;
        }
    }

    /**
     * Retrieves the active session for a player if present.
     *
     * @param playerId Player UUID.
     * @return Active session or empty.
     */
    public Optional<PlayerRtpSession> getSession(UUID playerId) {
        return Optional.ofNullable(sessions.get(playerId));
    }

    /**
     * Returns the current state of the player if a session is active.
     *
     * @param playerId Player UUID.
     * @return Current state or empty.
     */
    public Optional<RtpState> getState(UUID playerId) {
        PlayerRtpSession session = sessions.get(playerId);
        return session != null ? Optional.of(session.getState()) : Optional.empty();
    }

    /**
     * Checks whether the player currently has an active session under protection.
     *
     * @param playerId Player UUID.
     * @return True if in PENDING, AWAITING_TELEPORT, or GRACE_PERIOD.
     */
    public boolean isProtected(UUID playerId) {
        PlayerRtpSession session = sessions.get(playerId);
        if (session == null) {
            return false;
        }
        RtpState state = session.getState();
        return state == RtpState.PENDING
                || state == RtpState.AWAITING_TELEPORT
                || state == RtpState.GRACE_PERIOD;
    }

    /**
     * Checks whether the player is currently awaiting a teleport landing.
     *
     * @param playerId Player UUID.
     * @return True if in {@link RtpState#AWAITING_TELEPORT}.
     */
    public boolean isAwaitingTeleport(UUID playerId) {
        PlayerRtpSession session = sessions.get(playerId);
        return session != null && session.getState() == RtpState.AWAITING_TELEPORT;
    }

    /**
     * Marks a session as {@link RtpState#COMPLETED}, cancels tracked tasks, and removes it.
     *
     * @param playerId Player UUID.
     * @return True if an active session was finalized.
     */
    public boolean completeAndRemove(UUID playerId) {
        PlayerRtpSession session = sessions.remove(playerId);
        if (session == null) {
            return false;
        }
        synchronized (session) {
            session.setState(RtpState.COMPLETED);
            session.cancelTasks();
        }
        return true;
    }

    /**
     * Cancels and removes an active session without marking completion.
     *
     * @param playerId Player UUID.
     * @return True if an active session was removed.
     */
    public boolean cancelSession(UUID playerId) {
        PlayerRtpSession session = sessions.remove(playerId);
        if (session == null) {
            return false;
        }
        synchronized (session) {
            session.cancelTasks();
        }
        return true;
    }

    /**
     * Atomically cancels and removes an active session only if its current state matches {@code expected}.
     *
     * @param playerId Player UUID.
     * @param expected Required current state for cancellation.
     * @return True if a matching active session was cancelled and removed.
     */
    public boolean cancelIfState(UUID playerId, RtpState expected) {
        PlayerRtpSession session = sessions.get(playerId);
        if (session == null) {
            return false;
        }
        synchronized (session) {
            if (session.getState() != expected) {
                return false;
            }
            if (!sessions.remove(playerId, session)) {
                return false;
            }
            session.cancelTasks();
            return true;
        }
    }

    /**
     * Cancels all tracked tasks and removes all active sessions.
     */
    public void clearAll() {
        for (PlayerRtpSession session : sessions.values()) {
            synchronized (session) {
                session.cancelTasks();
            }
        }
        sessions.clear();
    }
}
