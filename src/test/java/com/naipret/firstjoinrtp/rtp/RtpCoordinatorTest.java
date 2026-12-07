package com.naipret.firstjoinrtp.rtp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.naipret.firstjoinrtp.action.PostRtpActionPipeline;
import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.scheduler.ScheduledTaskHandle;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import com.naipret.firstjoinrtp.storage.PlayerStateStorage;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link RtpCoordinator} lifecycle guards, teleport filtering,
 * completion persistence, and timeout cleanup.
 */
class RtpCoordinatorTest {

    @Test
    void respectsBypassSkipExistingAndAlreadyCompletedGuards() {
        PluginConfig config = buildConfig(true, 0L, 40L, true);
        PlayerStateStorage storage = mock(PlayerStateStorage.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        RtpStateMachine stateMachine = new RtpStateMachine();
        ProtectionManager protection = mock(ProtectionManager.class);
        PostRtpActionPipeline pipeline = mock(PostRtpActionPipeline.class);

        RtpCoordinator coordinator = new RtpCoordinator(
                () -> config,
                () -> storage,
                scheduler,
                stateMachine,
                protection,
                pipeline,
                new CommandRtpProvider(scheduler),
                Logger.getLogger("RtpCoordinatorTest-guards"));

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        Player bypassPlayer = mockPlayer("Bypass", true, false);
        coordinator.handlePlayerEnterWorld(bypassPlayer, world, true);
        assertTrue(stateMachine.getState(bypassPlayer.getUniqueId()).isEmpty());

        Player existingPlayer = mockPlayer("Existing", false, true);
        coordinator.handlePlayerEnterWorld(existingPlayer, world, true);
        assertTrue(stateMachine.getState(existingPlayer.getUniqueId()).isEmpty());

        Player completedPlayer = mockPlayer("Done", false, false);
        when(storage.hasCompleted(completedPlayer.getUniqueId(), "world")).thenReturn(true);
        coordinator.handlePlayerEnterWorld(completedPlayer, world, true);
        assertTrue(stateMachine.getState(completedPlayer.getUniqueId()).isEmpty());

        verify(protection, never()).applyProtections(any(), any());
    }

    @Test
    void filtersTeleportsPreventsDuplicatesAndPersistsCompletion() {
        PluginConfig config = buildConfig(false, 0L, 40L, false);
        PlayerStateStorage storage = mock(PlayerStateStorage.class);

        TaskScheduler scheduler = mock(TaskScheduler.class);
        when(scheduler.runGlobalLater(any(), anyLong())).thenReturn(mock(ScheduledTaskHandle.class));
        when(scheduler.runAtEntityLater(any(), any(), anyLong())).thenReturn(mock(ScheduledTaskHandle.class));

        RtpStateMachine stateMachine = new RtpStateMachine();
        ProtectionManager protection = mock(ProtectionManager.class);
        PostRtpActionPipeline pipeline = mock(PostRtpActionPipeline.class);

        RtpCoordinator coordinator = new RtpCoordinator(
                () -> config,
                () -> storage,
                scheduler,
                stateMachine,
                protection,
                pipeline,
                new CommandRtpProvider(scheduler),
                Logger.getLogger("RtpCoordinatorTest-command"));

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        World otherWorld = mock(World.class);
        when(otherWorld.getName()).thenReturn("world_nether");

        Player player = mockPlayer("Steve", false, false);
        coordinator.handlePlayerEnterWorld(player, world, true);
        assertEquals(Optional.of(RtpState.AWAITING_TELEPORT), stateMachine.getState(player.getUniqueId()));

        Location origin = new Location(world, 0.0, 64.0, 0.0);

        coordinator.handlePlayerTeleport(new PlayerTeleportEvent(
                player, origin, new Location(otherWorld, 500.0, 64.0, 500.0),
                PlayerTeleportEvent.TeleportCause.COMMAND));
        assertEquals(Optional.of(RtpState.AWAITING_TELEPORT), stateMachine.getState(player.getUniqueId()));

        coordinator.handlePlayerTeleport(new PlayerTeleportEvent(
                player, origin, new Location(world, 500.0, 64.0, 500.0),
                PlayerTeleportEvent.TeleportCause.ENDER_PEARL));
        assertEquals(Optional.of(RtpState.AWAITING_TELEPORT), stateMachine.getState(player.getUniqueId()));

        coordinator.handlePlayerTeleport(new PlayerTeleportEvent(
                player, origin, new Location(world, 3.0, 64.0, 4.0),
                PlayerTeleportEvent.TeleportCause.COMMAND));
        assertEquals(Optional.of(RtpState.AWAITING_TELEPORT), stateMachine.getState(player.getUniqueId()));

        Location destination = new Location(world, 250.0, 70.0, -180.0);
        coordinator.handlePlayerTeleport(new PlayerTeleportEvent(
                player, origin, destination, PlayerTeleportEvent.TeleportCause.COMMAND));
        assertEquals(Optional.of(RtpState.GRACE_PERIOD), stateMachine.getState(player.getUniqueId()));

        coordinator.handlePlayerTeleport(new PlayerTeleportEvent(
                player, destination, new Location(world, 900.0, 70.0, 900.0),
                PlayerTeleportEvent.TeleportCause.PLUGIN));

        verify(storage, times(1)).markCompleted(player.getUniqueId(), "world");
        verify(pipeline, times(1)).execute(player, destination, config);
    }

    @Test
    void timeoutCancelsSessionRestoresProtectionsAndNotifiesPlayer() {
        PluginConfig config = buildConfig(false, 0L, 40L, false);
        PlayerStateStorage storage = mock(PlayerStateStorage.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        AtomicReference<Runnable> timeoutTask = new AtomicReference<>();

        when(scheduler.runGlobalLater(any(), anyLong())).thenAnswer(inv -> {
            timeoutTask.set(inv.getArgument(0));
            return mock(ScheduledTaskHandle.class);
        });
        doAnswer(inv -> {
            ((Runnable) inv.getArgument(1)).run();
            return null;
        }).when(scheduler).runAtEntity(any(), any());

        RtpStateMachine stateMachine = new RtpStateMachine();
        ProtectionManager protection = mock(ProtectionManager.class);
        PostRtpActionPipeline pipeline = mock(PostRtpActionPipeline.class);

        RtpCoordinator coordinator = new RtpCoordinator(
                () -> config,
                () -> storage,
                scheduler,
                stateMachine,
                protection,
                pipeline,
                new CommandRtpProvider(scheduler),
                Logger.getLogger("RtpCoordinatorTest-timeout"));

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Player player = mockPlayer("Alex", false, false);

        assertTrue(coordinator.triggerManualRtp(player, world));
        assertFalse(coordinator.triggerManualRtp(player, world));

        timeoutTask.get().run();

        assertTrue(stateMachine.getState(player.getUniqueId()).isEmpty());
        verify(protection).removeProtections(player);
        verify(player).sendMessage(contains("Failed"));
        verify(pipeline, never()).execute(any(), any(), any());
    }

    @Test
    void lateTimeoutAfterLandingDoesNotCancelGracePeriod() {
        PluginConfig config = buildConfig(false, 0L, 40L, false);
        PlayerStateStorage storage = mock(PlayerStateStorage.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        AtomicReference<Runnable> timeoutTask = new AtomicReference<>();

        when(scheduler.runGlobalLater(any(), anyLong())).thenAnswer(inv -> {
            timeoutTask.set(inv.getArgument(0));
            return mock(ScheduledTaskHandle.class);
        });
        when(scheduler.runAtEntityLater(any(), any(), anyLong())).thenReturn(mock(ScheduledTaskHandle.class));

        RtpStateMachine stateMachine = new RtpStateMachine();
        ProtectionManager protection = mock(ProtectionManager.class);
        PostRtpActionPipeline pipeline = mock(PostRtpActionPipeline.class);

        RtpCoordinator coordinator = new RtpCoordinator(
                () -> config,
                () -> storage,
                scheduler,
                stateMachine,
                protection,
                pipeline,
                new CommandRtpProvider(scheduler),
                Logger.getLogger("RtpCoordinatorTest-late-timeout"));

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Player player = mockPlayer("Alex", false, false);

        assertTrue(coordinator.triggerManualRtp(player, world));
        Location origin = new Location(world, 0.0, 64.0, 0.0);
        Location destination = new Location(world, 250.0, 70.0, -180.0);
        coordinator.handlePlayerTeleport(new PlayerTeleportEvent(
                player, origin, destination, PlayerTeleportEvent.TeleportCause.COMMAND));
        assertEquals(Optional.of(RtpState.GRACE_PERIOD), stateMachine.getState(player.getUniqueId()));

        timeoutTask.get().run();

        assertEquals(Optional.of(RtpState.GRACE_PERIOD), stateMachine.getState(player.getUniqueId()));
        verify(protection, never()).removeProtections(player);
        verify(player, never()).sendMessage(contains("Failed"));
    }

    @Test
    void skipsRtpWhenRtpCommandsListIsEmpty() {
        PluginConfig disabledRtpConfig = new PluginConfig(
                "2.0.0",
                List.of("world"),
                new PluginConfig.RtpConfig(List.of()),
                new PluginConfig.RespawnConfig(List.of()),
                new PluginConfig.ProtectionConfig(true, true, true, false, 60, 40L),
                new PluginConfig.FeedbackConfig(
                        false, false, 10, 40, 10, false, false, "ENTITY_ENDERMAN_TELEPORT", 1.0f, 1.0f),
                new PluginConfig.AdvancedConfig(false, 0L, 15L, 10, Set.of(), "data.db", true),
                buildConfig(false, 0L, 40L, true).messages());
        PlayerStateStorage storage = mock(PlayerStateStorage.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        RtpStateMachine stateMachine = new RtpStateMachine();
        ProtectionManager protection = mock(ProtectionManager.class);
        PostRtpActionPipeline pipeline = mock(PostRtpActionPipeline.class);

        RtpCoordinator coordinator = new RtpCoordinator(
                () -> disabledRtpConfig,
                () -> storage,
                scheduler,
                stateMachine,
                protection,
                pipeline,
                new CommandRtpProvider(scheduler),
                Logger.getLogger("RtpCoordinatorTest-disabled"));

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Player player = mockPlayer("Alex", false, false);

        coordinator.handlePlayerEnterWorld(player, world, true);

        assertTrue(stateMachine.getState(player.getUniqueId()).isEmpty());
        verify(protection, never()).applyProtections(any(), any());
    }

    private Player mockPlayer(String name, boolean bypass, boolean playedBefore) {
        Player player = mock(Player.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn(name);
        when(player.isOnline()).thenReturn(true);
        when(player.hasPermission(RtpCoordinator.BYPASS_PERMISSION)).thenReturn(bypass);
        when(player.hasPlayedBefore()).thenReturn(playedBefore);
        return player;
    }

    private PluginConfig buildConfig(
            boolean skipExisting, long initialDelay, long graceTicks, boolean debug) {
        return new PluginConfig(
                "2.0.0",
                List.of("world"),
                new PluginConfig.RtpConfig(List.of("[CONSOLE] spreadplayers 0 0 150 1000 false %player%")),
                new PluginConfig.RespawnConfig(List.of()),
                new PluginConfig.ProtectionConfig(true, true, true, false, 60, graceTicks),
                new PluginConfig.FeedbackConfig(
                        false, false, 10, 40, 10, false, false, "ENTITY_ENDERMAN_TELEPORT", 1.0f, 1.0f),
                new PluginConfig.AdvancedConfig(
                        skipExisting,
                        initialDelay,
                        15L,
                        10,
                        Set.of(PlayerTeleportEvent.TeleportCause.COMMAND,
                                PlayerTeleportEvent.TeleportCause.PLUGIN),
                        "data.db",
                        debug),
                new PluginConfig.MessagesConfig(
                        "[FirstJoinRTP] ",
                        new PluginConfig.PlayerMessages("Success", "Failed", "Title", "Subtitle", "Bar"),
                        new PluginConfig.CommandMessages(
                                "no-perm", "usage", "not-found", "online", "world",
                                "reloaded", "header", "done", "pending", "reset-all", "reset-one",
                                "trig", "active", "ver"),
                        new PluginConfig.ConsoleMessages(
                                "mig", "start", "done", "fail", "timeout", "grace", "rel")));
    }
}
