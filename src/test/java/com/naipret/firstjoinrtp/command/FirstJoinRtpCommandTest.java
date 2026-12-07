package com.naipret.firstjoinrtp.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.config.RtpMode;
import com.naipret.firstjoinrtp.config.StorageType;
import com.naipret.firstjoinrtp.rtp.RtpCoordinator;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import com.naipret.firstjoinrtp.storage.PlayerStateStorage;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link FirstJoinRtpCommand} permissions, subcommand dispatch, and tab completion.
 */
class FirstJoinRtpCommandTest {

    @Test
    void enforcesPermissionsAndExecutesReloadAndVersion() {
        AtomicBoolean reloaded = new AtomicBoolean(false);
        PluginConfig config = sampleConfig();
        PlayerStateStorage storage = mock(PlayerStateStorage.class);
        RtpCoordinator coordinator = mock(RtpCoordinator.class);
        FirstJoinRtpCommand handler = new FirstJoinRtpCommand(
                "2.0.0",
                () -> config,
                () -> storage,
                coordinator,
                mock(TaskScheduler.class),
                () -> reloaded.set(true),
                Logger.getLogger("FirstJoinRtpCommandTest"));

        Command cmd = mock(Command.class);
        CommandSender denied = mock(CommandSender.class);
        when(denied.hasPermission(FirstJoinRtpCommand.PERM_RELOAD)).thenReturn(false);

        assertTrue(handler.onCommand(denied, cmd, "firstjoinrtp", new String[]{"reload"}));
        verify(denied).sendMessage(contains("No permission"));
        assertEquals(false, reloaded.get());

        CommandSender admin = mock(CommandSender.class);
        when(admin.getName()).thenReturn("CONSOLE");
        when(admin.hasPermission(FirstJoinRtpCommand.PERM_RELOAD)).thenReturn(true);
        when(admin.hasPermission(FirstJoinRtpCommand.PERM_VERSION)).thenReturn(true);

        assertTrue(handler.onCommand(admin, cmd, "firstjoinrtp", new String[]{"reload"}));
        assertTrue(reloaded.get());
        verify(admin).sendMessage(contains("Reloaded"));

        assertTrue(handler.onCommand(admin, cmd, "firstjoinrtp", new String[]{"version"}));
        verify(admin).sendMessage(contains("v2.0.0"));
        verify(admin).sendMessage(contains("NATIVE"));
        verify(admin).sendMessage(contains("SQLITE"));
    }

    @Test
    void filtersFirstArgTabCompletionByPermission() {
        PluginConfig config = sampleConfig();
        FirstJoinRtpCommand handler = new FirstJoinRtpCommand(
                "2.0.0",
                () -> config,
                () -> mock(PlayerStateStorage.class),
                mock(RtpCoordinator.class),
                mock(TaskScheduler.class),
                () -> {
                },
                Logger.getLogger("FirstJoinRtpCommandTest-tab"));

        Command cmd = mock(Command.class);
        CommandSender sender = mock(CommandSender.class);
        when(sender.hasPermission(FirstJoinRtpCommand.PERM_RELOAD)).thenReturn(true);
        when(sender.hasPermission(FirstJoinRtpCommand.PERM_RESET)).thenReturn(true);
        when(sender.hasPermission(FirstJoinRtpCommand.PERM_VERSION)).thenReturn(false);

        List<String> completions = handler.onTabComplete(sender, cmd, "firstjoinrtp", new String[]{"re"});
        assertEquals(List.of("reload", "reset"), completions);
    }

    private PluginConfig sampleConfig() {
        return new PluginConfig(
                "2.0.0",
                new PluginConfig.GeneralConfig(List.of("world"), false, false),
                new PluginConfig.StorageConfig(StorageType.SQLITE, "data.db"),
                new PluginConfig.RtpConfig(
                        RtpMode.NATIVE,
                        10L,
                        15L,
                        10,
                        new PluginConfig.NativeRtpConfig(0, 0, 100, 500, 10, true, -60, 256, Set.of(), Set.of()),
                        new PluginConfig.CommandRtpConfig("[CONSOLE] spreadplayers 0 0 150 1000 false %player%",
                                Set.of())),
                new PluginConfig.ProtectionConfig(true, true, true, false, 60, 40L),
                new PluginConfig.PostRtpConfig(
                        true,
                        List.of(),
                        new PluginConfig.FeedbackConfig(
                                true, false, 10, 40, 10, false, false, "ENTITY_ENDERMAN_TELEPORT", 1.0f, 1.0f)),
                new PluginConfig.MessagesConfig(
                        "[FirstJoinRTP] ",
                        new PluginConfig.PlayerMessages("ok", "fail", "t", "s", "a"),
                        new PluginConfig.CommandMessages(
                                "No permission", "Usage: /%label%", "not-found", "online", "world", "offline",
                                "Reloaded", "header", "done", "pending", "reset-all", "reset-one", "trig", "active",
                                "FirstJoinRTP v%version% | Mode: %mode% | Storage: %storage%"),
                        new PluginConfig.ConsoleMessages("mig", "start", "done", "fail", "timeout", "grace",
                                "Reloaded by %player%")));
    }
}
