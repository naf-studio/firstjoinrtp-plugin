package com.naipret.firstjoinrtp.rtp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.naipret.firstjoinrtp.scheduler.ScheduledTaskHandle;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link RtpStateMachine} lifecycle transitions and duplicate protection.
 */
class RtpStateMachineTest {

    @Test
    void enforcesDeterministicTransitionsAndPreventsDuplicates() {
        RtpStateMachine machine = new RtpStateMachine();
        UUID playerId = UUID.randomUUID();

        Optional<PlayerRtpSession> started = machine.beginSession(playerId, "world");
        assertTrue(started.isPresent());
        assertEquals(RtpState.PENDING, started.get().getState());
        assertTrue(machine.isProtected(playerId));
        assertFalse(machine.isAwaitingTeleport(playerId));

        assertTrue(machine.beginSession(playerId, "world").isEmpty());

        assertFalse(machine.transition(playerId, RtpState.AWAITING_TELEPORT, RtpState.GRACE_PERIOD));
        assertTrue(machine.transition(playerId, RtpState.PENDING, RtpState.AWAITING_TELEPORT));
        assertTrue(machine.isAwaitingTeleport(playerId));

        assertTrue(machine.transition(playerId, RtpState.AWAITING_TELEPORT, RtpState.GRACE_PERIOD));
        assertFalse(machine.isAwaitingTeleport(playerId));
        assertTrue(machine.isProtected(playerId));

        assertFalse(machine.transition(playerId, RtpState.AWAITING_TELEPORT, RtpState.GRACE_PERIOD));

        assertTrue(machine.completeAndRemove(playerId));
        assertFalse(machine.isProtected(playerId));
        assertTrue(machine.getState(playerId).isEmpty());
    }

    @Test
    void cancelsTrackedTasksOnCancelAndClearAll() {
        RtpStateMachine machine = new RtpStateMachine();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        ScheduledTaskHandle handle1 = mock(ScheduledTaskHandle.class);
        when(handle1.isCancelled()).thenReturn(false);
        ScheduledTaskHandle handle2 = mock(ScheduledTaskHandle.class);
        when(handle2.isCancelled()).thenReturn(false);

        machine.beginSession(first, "world").orElseThrow().trackTask(handle1);
        machine.beginSession(second, "world").orElseThrow().trackTask(handle2);

        assertTrue(machine.cancelSession(first));
        verify(handle1).cancel();
        assertFalse(machine.isProtected(first));

        machine.clearAll();
        verify(handle2).cancel();
        assertTrue(machine.getState(second).isEmpty());
    }

    @Test
    void cancelIfStateOnlyCancelsMatchingState() {
        RtpStateMachine machine = new RtpStateMachine();
        UUID playerId = UUID.randomUUID();
        ScheduledTaskHandle handle = mock(ScheduledTaskHandle.class);
        when(handle.isCancelled()).thenReturn(false);

        machine.beginSession(playerId, "world").orElseThrow().trackTask(handle);
        assertTrue(machine.transition(playerId, RtpState.PENDING, RtpState.AWAITING_TELEPORT));
        assertTrue(machine.transition(playerId, RtpState.AWAITING_TELEPORT, RtpState.GRACE_PERIOD));

        assertFalse(machine.cancelIfState(playerId, RtpState.AWAITING_TELEPORT));
        assertEquals(Optional.of(RtpState.GRACE_PERIOD), machine.getState(playerId));

        assertTrue(machine.cancelIfState(playerId, RtpState.GRACE_PERIOD));
        verify(handle).cancel();
        assertTrue(machine.getState(playerId).isEmpty());
    }
}
