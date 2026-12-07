package com.naipret.firstjoinrtp.rtp;

import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Applies and restores temporary player visibility and blindness protections during RTP.
 */
public class ProtectionManager {

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Set<UUID> hiddenPlayers = ConcurrentHashMap.newKeySet();
    private final Set<UUID> blindedPlayers = ConcurrentHashMap.newKeySet();

    /**
     * Creates a protection manager.
     *
     * @param plugin Owning plugin instance.
     * @param scheduler Platform task scheduler.
     */
    public ProtectionManager(Plugin plugin, TaskScheduler scheduler) {
        this.plugin = plugin;
        this.scheduler = scheduler;
    }

    /**
     * Applies configured visibility hiding and blindness effects to the player.
     *
     * @param player Subject player.
     * @param config Active plugin configuration.
     */
    public void applyProtections(Player player, PluginConfig config) {
        PluginConfig.ProtectionConfig protection = config.protection();
        UUID uuid = player.getUniqueId();

        if (protection.hidePlayer()) {
            hiddenPlayers.add(uuid);
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (!other.equals(player)) {
                    scheduler.runAtEntity(other, () -> {
                        if (other.isOnline() && player.isOnline()) {
                            other.hidePlayer(plugin, player);
                        }
                    });
                }
            }
        }

        if (protection.applyBlindness()) {
            blindedPlayers.add(uuid);
            scheduler.runAtEntity(player, () -> {
                if (player.isOnline()) {
                    player.addPotionEffect(new PotionEffect(
                            PotionEffectType.BLINDNESS,
                            protection.blindnessDurationTicks(),
                            0,
                            false,
                            false,
                            false));
                }
            });
        }
    }

    /**
     * Hides all currently hidden RTP players from a newly joined viewer.
     *
     * @param joiningPlayer Player who just joined.
     */
    public void hideActivePlayersFrom(Player joiningPlayer) {
        if (hiddenPlayers.isEmpty()) {
            return;
        }
        scheduler.runAtEntity(joiningPlayer, () -> {
            if (!joiningPlayer.isOnline()) {
                return;
            }
            for (UUID activeId : hiddenPlayers) {
                if (activeId.equals(joiningPlayer.getUniqueId())) {
                    continue;
                }
                Player active = Bukkit.getPlayer(activeId);
                if (active != null && active.isOnline()) {
                    joiningPlayer.hidePlayer(plugin, active);
                }
            }
        });
    }

    /**
     * Restores visibility and removes temporary blindness for a player.
     *
     * @param player Subject player.
     */
    public void removeProtections(Player player) {
        UUID uuid = player.getUniqueId();
        boolean wasHidden = hiddenPlayers.remove(uuid);
        boolean wasBlinded = blindedPlayers.remove(uuid);

        if (wasHidden && player.isOnline()) {
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (!other.equals(player)) {
                    scheduler.runAtEntity(other, () -> {
                        if (other.isOnline() && player.isOnline()) {
                            other.showPlayer(plugin, player);
                        }
                    });
                }
            }
        }

        if (wasBlinded && player.isOnline()) {
            scheduler.runAtEntity(player, () -> {
                if (player.isOnline()) {
                    player.removePotionEffect(PotionEffectType.BLINDNESS);
                }
            });
        }
    }

    /**
     * Clears tracking state for a disconnecting player.
     *
     * @param playerId Disconnecting player UUID.
     */
    public void clearTracking(UUID playerId) {
        hiddenPlayers.remove(playerId);
        blindedPlayers.remove(playerId);
    }

    /**
     * Restores all hidden and blinded players immediately during plugin shutdown.
     */
    public void cleanupAll() {
        for (UUID uuid : Set.copyOf(hiddenPlayers)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                for (Player other : Bukkit.getOnlinePlayers()) {
                    if (!other.equals(player)) {
                        other.showPlayer(plugin, player);
                    }
                }
            }
        }
        for (UUID uuid : Set.copyOf(blindedPlayers)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                player.removePotionEffect(PotionEffectType.BLINDNESS);
            }
        }
        hiddenPlayers.clear();
        blindedPlayers.clear();
    }
}
