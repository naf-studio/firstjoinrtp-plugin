package com.naipret.firstjoinrtp.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.config.RtpMode;
import com.naipret.firstjoinrtp.config.StorageType;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link CommandSpec}, {@link PlaceholderResolver}, and {@link PostRtpActionPipeline}.
 */
class PostRtpActionPipelineTest {

    @Test
    void parsesCommandPrefixesAndStripsLeadingSlashes() {
        assertNull(CommandSpec.parse(null));
        assertNull(CommandSpec.parse("   "));
        assertNull(CommandSpec.parse("[CONSOLE] /"));

        CommandSpec console = CommandSpec.parse("[CONSOLE] /spawnpoint %player% %x% %y% %z%");
        assertEquals(CommandSpec.Executor.CONSOLE, console.executor());
        assertEquals("spawnpoint %player% %x% %y% %z%", console.command());

        CommandSpec player = CommandSpec.parse("[player] /sethome base");
        assertEquals(CommandSpec.Executor.PLAYER, player.executor());
        assertEquals("sethome base", player.command());

        CommandSpec implicit = CommandSpec.parse("say hello");
        assertEquals(CommandSpec.Executor.CONSOLE, implicit.executor());
        assertEquals("say hello", implicit.command());
    }

    @Test
    void resolvesAllLocationPlaceholders() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("survival");
        Location loc = new Location(world, 123.7, 64.0, -45.2, 90.4f, -15.6f);

        String resolved = PlaceholderResolver.resolveLocation(
                "%player% %world% %x% %y% %z% %yaw% %pitch%", "Alex", loc, "fallback");

        assertEquals("Alex survival 123 64 -46 90 -16", resolved);
    }

    @Test
    void executesNativeSpawnpointOrderedCommandsAndFeedback() {
        TaskScheduler scheduler = mock(TaskScheduler.class);
        doAnswer(inv -> {
            ((Runnable) inv.getArgument(1)).run();
            return null;
        }).when(scheduler).runAtEntity(any(), any());

        List<CommandSpec> dispatched = new ArrayList<>();
        PostRtpActionPipeline pipeline = new PostRtpActionPipeline(
                scheduler,
                (player, spec) -> dispatched.add(spec),
                Logger.getLogger("PostRtpActionPipelineTest"));

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Player player = mock(Player.class);
        when(player.getName()).thenReturn("Steve");
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(world);
        Location loc = new Location(world, 100.5, 65.0, -200.5, 0.0f, 0.0f);

        PluginConfig config = buildConfig(List.of(
                "[CONSOLE] spawnpoint %player% %x% %y% %z%",
                "[PLAYER] me arrived in %world%"));

        pipeline.execute(player, loc, config);

        verify(player).setRespawnLocation(loc, true);
        assertEquals(2, dispatched.size());
        assertEquals(new CommandSpec(CommandSpec.Executor.CONSOLE, "spawnpoint Steve 100 65 -201"), dispatched.get(0));
        assertEquals(new CommandSpec(CommandSpec.Executor.PLAYER, "me arrived in world"), dispatched.get(1));
        verify(player).sendMessage(PlaceholderResolver.colorize("[Prefix] Teleported 100 65 -201"));
        verify(player).sendTitle("Welcome", "world", 5, 20, 5);
        verify(player).playSound(loc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
    }

    @Test
    void playsNamespacedSoundKeyDirectlyWithoutEnumLookup() {
        TaskScheduler scheduler = mock(TaskScheduler.class);
        doAnswer(inv -> {
            ((Runnable) inv.getArgument(1)).run();
            return null;
        }).when(scheduler).runAtEntity(any(), any());

        PostRtpActionPipeline pipeline = new PostRtpActionPipeline(
                scheduler,
                (player, spec) -> {
                },
                Logger.getLogger("PostRtpActionPipelineTest-sound"));

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        Player player = mock(Player.class);
        when(player.getName()).thenReturn("Alex");
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(world);
        Location loc = new Location(world, 10.5, 70.0, 20.5, 0.0f, 0.0f);

        PluginConfig config = buildConfig(List.of(), "minecraft:entity.enderman.teleport");
        pipeline.execute(player, loc, config);

        verify(player).playSound(loc, "minecraft:entity.enderman.teleport", 1.0f, 1.0f);
    }

    private PluginConfig buildConfig(List<String> commands) {
        return buildConfig(commands, "ENTITY_ENDERMAN_TELEPORT");
    }

    private PluginConfig buildConfig(List<String> commands, String soundName) {
        return new PluginConfig(
                "2.0.0",
                new PluginConfig.GeneralConfig(List.of("world"), false, false),
                new PluginConfig.StorageConfig(StorageType.PDC, "data.db"),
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
                        commands,
                        new PluginConfig.FeedbackConfig(
                                true, true, 5, 20, 5, false, true, soundName, 1.0f, 1.0f)),
                new PluginConfig.MessagesConfig(
                        "[Prefix] ",
                        new PluginConfig.PlayerMessages(
                                "Teleported %x% %y% %z%", "Failed", "Welcome", "%world%", "Bar"),
                        new PluginConfig.CommandMessages(
                                "no-perm", "usage", "not-found", "online", "world", "offline", "reloaded",
                                "header", "done", "pending", "reset-all", "reset-one", "trig", "active", "ver"),
                        new PluginConfig.ConsoleMessages("mig", "start", "done", "fail", "timeout", "grace", "rel")));
    }
}
