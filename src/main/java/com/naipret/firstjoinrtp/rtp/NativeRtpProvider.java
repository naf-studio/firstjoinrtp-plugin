package com.naipret.firstjoinrtp.rtp;

import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;

/**
 * Folia-safe native asynchronous RTP provider.
 * Probes candidate columns on their owning region threads and teleports via {@link TaskScheduler#teleportAsync}.
 */
public class NativeRtpProvider implements RtpProvider {

    private final TaskScheduler scheduler;
    private final RtpStateMachine stateMachine;

    /**
     * Creates a native RTP provider.
     *
     * @param scheduler Platform task scheduler.
     * @param stateMachine Active RTP state machine.
     */
    public NativeRtpProvider(TaskScheduler scheduler, RtpStateMachine stateMachine) {
        this.scheduler = scheduler;
        this.stateMachine = stateMachine;
    }

    @Override
    public void initiate(
            Player player,
            World targetWorld,
            PluginConfig config,
            Consumer<Location> onLanded,
            Consumer<String> onFailed) {
        PluginConfig.NativeRtpConfig nativeConfig = config.rtp().nativeConfig();
        WorldBorder border = targetWorld.getWorldBorder();
        Location borderCenter = border.getCenter();
        double borderHalfSize = border.getSize() / 2.0;

        attemptSearch(
                player,
                targetWorld,
                nativeConfig,
                borderCenter.getX(),
                borderCenter.getZ(),
                borderHalfSize,
                1,
                onLanded,
                onFailed);
    }

    @Override
    public boolean expectsTeleportEvent() {
        return false;
    }

    private void attemptSearch(
            Player player,
            World targetWorld,
            PluginConfig.NativeRtpConfig nativeConfig,
            double borderCenterX,
            double borderCenterZ,
            double borderHalfSize,
            int attempt,
            Consumer<Location> onLanded,
            Consumer<String> onFailed) {
        if (!player.isOnline() || !stateMachine.isAwaitingTeleport(player.getUniqueId())) {
            return;
        }
        if (attempt > nativeConfig.maxAttempts()) {
            onFailed.accept("No safe location found after " + nativeConfig.maxAttempts() + " attempts.");
            return;
        }

        SafeLocationFinder.CoordinateCandidate candidate = SafeLocationFinder.sampleCandidate(
                nativeConfig,
                borderCenterX,
                borderCenterZ,
                borderHalfSize,
                ThreadLocalRandom.current());

        Location probeLocation = new Location(targetWorld, candidate.x(), 64.0, candidate.z());
        scheduler.runAtLocation(probeLocation, () -> {
            if (!player.isOnline() || !stateMachine.isAwaitingTeleport(player.getUniqueId())) {
                return;
            }
            Location safe = SafeLocationFinder.findSafeLocationInLoadedColumn(
                    targetWorld, candidate.x(), candidate.z(), nativeConfig);
            if (safe == null) {
                attemptSearch(
                        player,
                        targetWorld,
                        nativeConfig,
                        borderCenterX,
                        borderCenterZ,
                        borderHalfSize,
                        attempt + 1,
                        onLanded,
                        onFailed);
                return;
            }

            scheduler.teleportAsync(player, safe).thenAccept(success -> {
                if (Boolean.TRUE.equals(success)) {
                    onLanded.accept(safe);
                } else {
                    attemptSearch(
                            player,
                            targetWorld,
                            nativeConfig,
                            borderCenterX,
                            borderCenterZ,
                            borderHalfSize,
                            attempt + 1,
                            onLanded,
                            onFailed);
                }
            }).exceptionally(throwable -> {
                onFailed.accept("Teleport failed: " + throwable.getMessage());
                return null;
            });
        });
    }
}
