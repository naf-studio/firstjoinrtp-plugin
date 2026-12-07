package com.naipret.firstjoinrtp.rtp;

import com.naipret.firstjoinrtp.config.PluginConfig;
import java.util.function.Consumer;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Strategy interface for initiating random teleportation.
 */
public interface RtpProvider {

    /**
     * Initiates random teleportation for the player in the target world.
     *
     * @param player Subject player.
     * @param targetWorld Destination world.
     * @param config Active plugin configuration.
     * @param onFailed Callback invoked with a diagnostic reason if initiation fails.
     */
    void initiate(
            Player player,
            World targetWorld,
            PluginConfig config,
            Consumer<String> onFailed);
}
