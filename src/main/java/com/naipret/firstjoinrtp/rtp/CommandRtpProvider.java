package com.naipret.firstjoinrtp.rtp;

import com.naipret.firstjoinrtp.action.CommandSpec;
import com.naipret.firstjoinrtp.action.PlaceholderResolver;
import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Command-delegated RTP provider that dispatches an external command and awaits a teleport event.
 */
public class CommandRtpProvider implements RtpProvider {

    private final TaskScheduler scheduler;

    /**
     * Creates a command RTP provider.
     *
     * @param scheduler Platform task scheduler.
     */
    public CommandRtpProvider(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    @Override
    public void initiate(
            Player player,
            World targetWorld,
            PluginConfig config,
            Consumer<Location> onLanded,
            Consumer<String> onFailed) {
        String rawCommand = config.rtp().commandConfig().dispatchCommand();
        String resolved = PlaceholderResolver.resolveLocation(
                rawCommand, player.getName(), null, targetWorld.getName());
        CommandSpec spec = CommandSpec.parse(resolved);
        if (spec == null) {
            onFailed.accept("Configured rtp.command.dispatch-command is empty.");
            return;
        }

        if (spec.executor() == CommandSpec.Executor.CONSOLE) {
            scheduler.runGlobal(() -> {
                if (player.isOnline()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), spec.command());
                }
            });
        } else {
            scheduler.runAtEntity(player, () -> {
                if (player.isOnline()) {
                    player.performCommand(spec.command());
                }
            });
        }
    }

    @Override
    public boolean expectsTeleportEvent() {
        return true;
    }
}
