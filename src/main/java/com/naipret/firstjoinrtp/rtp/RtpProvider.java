package com.naipret.firstjoinrtp.rtp;

import com.naipret.firstjoinrtp.config.PluginConfig;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Strategy interface for executing random teleportation.
 */
public interface RtpProvider {

    /**
     * Initiates random teleportation for the player in the target world.
     *
     * @param player Subject player.
     * @param targetWorld Destination world.
     * @param config Active plugin configuration.
     * @param onLanded Callback invoked when the provider completes teleportation directly.
     * @param onFailed Callback invoked with a diagnostic reason if teleportation fails.
     */
    void initiate(
            Player player,
            World targetWorld,
            PluginConfig config,
            Consumer<Location> onLanded,
            Consumer<String> onFailed);

    /**
     * Indicates whether completion is detected via {@link org.bukkit.event.player.PlayerTeleportEvent}.
     *
     * @return True for command-delegated providers; false for native direct teleport providers.
     */
    boolean expectsTeleportEvent();
}
