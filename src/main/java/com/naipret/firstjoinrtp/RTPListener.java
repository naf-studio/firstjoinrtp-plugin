package com.naipret.firstjoinrtp;

import com.naipret.firstjoinrtp.rtp.RtpCoordinator;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Bukkit event listener delegating player lifecycle and protection events to {@link RtpCoordinator}.
 */
public class RTPListener implements Listener {

    private final RtpCoordinator coordinator;

    /**
     * Constructs the event listener.
     *
     * @param coordinator Active RTP coordinator.
     */
    public RTPListener(RtpCoordinator coordinator) {
        this.coordinator = coordinator;
    }

    /**
     * Handles player joins to hide active RTP players and trigger first-join RTP if in a target world.
     *
     * @param event Player join event.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        coordinator.handlePlayerEnterWorld(player, player.getWorld(), true);
    }

    /**
     * Handles world transitions to trigger first-join RTP when entering a configured target world.
     *
     * @param event Player changed world event.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerChangeWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        coordinator.handlePlayerEnterWorld(player, player.getWorld(), false);
    }

    /**
     * Forwards teleport events to the coordinator for command-mode completion tracking.
     *
     * @param event Player teleport event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        coordinator.handlePlayerTeleport(event);
    }

    /**
     * Cancels incoming damage for players protected during RTP or post-teleport grace periods.
     *
     * @param event Entity damage event.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player
                && coordinator.shouldCancelDamage(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    /**
     * Cancels mob targeting for players protected during RTP or post-teleport grace periods.
     *
     * @param event Entity target event.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityTarget(EntityTargetLivingEntityEvent event) {
        if (event.getTarget() instanceof Player player
                && coordinator.shouldCancelMobTarget(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    /**
     * Cleans up active RTP session tracking when a player disconnects.
     *
     * @param event Player quit event.
     */
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        coordinator.handlePlayerQuit(event.getPlayer());
    }
}
