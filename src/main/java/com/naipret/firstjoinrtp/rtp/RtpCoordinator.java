package com.naipret.firstjoinrtp.rtp;

import com.naipret.firstjoinrtp.action.PlaceholderResolver;
import com.naipret.firstjoinrtp.action.PostRtpActionPipeline;
import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.config.RtpMode;
import com.naipret.firstjoinrtp.scheduler.ScheduledTaskHandle;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import com.naipret.firstjoinrtp.storage.PlayerStateStorage;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Coordinates the end-to-end first-join RTP lifecycle across state machine, providers, protections, and storage.
 */
public class RtpCoordinator {

    public static final String BYPASS_PERMISSION = "firstjoinrtp.bypass";

    private final Supplier<PluginConfig> configSupplier;
    private final Supplier<PlayerStateStorage> storageSupplier;
    private final TaskScheduler scheduler;
    private final RtpStateMachine stateMachine;
    private final ProtectionManager protectionManager;
    private final PostRtpActionPipeline actionPipeline;
    private final NativeRtpProvider nativeProvider;
    private final CommandRtpProvider commandProvider;
    private final Logger logger;

    /**
     * Constructs an RTP coordinator.
     *
     * @param configSupplier Active configuration supplier.
     * @param storageSupplier Active storage supplier.
     * @param scheduler Platform task scheduler.
     * @param stateMachine RTP state machine.
     * @param protectionManager Player protection manager.
     * @param actionPipeline Post-RTP action pipeline.
     * @param logger Plugin logger.
     */
    public RtpCoordinator(
            Supplier<PluginConfig> configSupplier,
            Supplier<PlayerStateStorage> storageSupplier,
            TaskScheduler scheduler,
            RtpStateMachine stateMachine,
            ProtectionManager protectionManager,
            PostRtpActionPipeline actionPipeline,
            Logger logger) {
        this.configSupplier = configSupplier;
        this.storageSupplier = storageSupplier;
        this.scheduler = scheduler;
        this.stateMachine = stateMachine;
        this.protectionManager = protectionManager;
        this.actionPipeline = actionPipeline;
        this.nativeProvider = new NativeRtpProvider(scheduler, stateMachine);
        this.commandProvider = new CommandRtpProvider(scheduler);
        this.logger = logger;
    }

    /**
     * Handles a player entering a world via server join or world change.
     *
     * @param player Subject player.
     * @param world World entered.
     * @param isJoin True when called from {@code PlayerJoinEvent}.
     */
    public void handlePlayerEnterWorld(Player player, World world, boolean isJoin) {
        if (isJoin) {
            protectionManager.hideActivePlayersFrom(player);
        }

        PluginConfig config = configSupplier.get();
        if (!config.general().isTargetWorld(world.getName())) {
            logDebug(config, "Skipping " + player.getName() + ": world '" + world.getName() + "' is not a target.");
            return;
        }
        if (player.hasPermission(BYPASS_PERMISSION)) {
            logDebug(config, "Skipping " + player.getName() + ": holds " + BYPASS_PERMISSION + ".");
            return;
        }
        if (config.general().skipExistingPlayers() && player.hasPlayedBefore()) {
            logDebug(config, "Skipping " + player.getName() + ": existing player and skip-existing-players is true.");
            return;
        }
        if (storageSupplier.get().hasCompleted(player, world.getName())) {
            logDebug(config, "Skipping " + player.getName() + ": already completed in '" + world.getName() + "'.");
            return;
        }

        startRtp(player, world);
    }

    /**
     * Manually triggers an RTP sequence for an online player in the specified world.
     *
     * @param player Target player.
     * @param targetWorld Destination world.
     * @return True if started, false if the player already has an active session.
     */
    public boolean triggerManualRtp(Player player, World targetWorld) {
        return startRtp(player, targetWorld);
    }

    /**
     * Evaluates teleport events for {@link RtpMode#COMMAND} completion detection.
     *
     * @param event Teleport event.
     */
    public void handlePlayerTeleport(PlayerTeleportEvent event) {
        PluginConfig config = configSupplier.get();
        RtpProvider provider = activeProvider(config);
        if (!provider.expectsTeleportEvent()) {
            return;
        }

        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (!stateMachine.isAwaitingTeleport(uuid)) {
            return;
        }

        Location to = event.getTo();
        if (to == null) {
            return;
        }
        World toWorld = to.getWorld();
        if (toWorld == null) {
            return;
        }

        Optional<PlayerRtpSession> sessionOpt = stateMachine.getSession(uuid);
        if (sessionOpt.isEmpty()) {
            return;
        }
        String expectedWorld = sessionOpt.get().getTargetWorldName();
        if (!toWorld.getName().equalsIgnoreCase(expectedWorld)) {
            logDebug(config, "Ignoring teleport for " + player.getName() + ": destination world '"
                    + toWorld.getName() + "' does not match expected '" + expectedWorld + "'.");
            return;
        }

        if (!config.rtp().commandConfig().allowedCauses().contains(event.getCause())) {
            logDebug(config, "Ignoring teleport for " + player.getName() + ": cause " + event.getCause()
                    + " is not in allowed-causes.");
            return;
        }

        Location from = event.getFrom();
        World fromWorld = from.getWorld();
        int minDistance = config.rtp().minTeleportDistanceBlocks();
        if (fromWorld != null
                && fromWorld.equals(toWorld)
                && from.distanceSquared(to) < (double) minDistance * minDistance) {
            logDebug(config, "Ignoring teleport for " + player.getName()
                    + ": distance below min-teleport-distance-blocks (" + minDistance + ").");
            return;
        }

        onTeleportLanded(player, to, expectedWorld);
    }

    /**
     * Indicates whether damage should be cancelled for the given player.
     *
     * @param playerId Player UUID.
     * @return True if damage protection is active.
     */
    public boolean shouldCancelDamage(UUID playerId) {
        return configSupplier.get().protection().preventDamage() && stateMachine.isProtected(playerId);
    }

    /**
     * Indicates whether mob targeting should be cancelled for the given player.
     *
     * @param playerId Player UUID.
     * @return True if mob target protection is active.
     */
    public boolean shouldCancelMobTarget(UUID playerId) {
        return configSupplier.get().protection().preventMobTarget() && stateMachine.isProtected(playerId);
    }

    /**
     * Cleans up session state and protections when a player disconnects.
     *
     * @param player Disconnecting player.
     */
    public void handlePlayerQuit(Player player) {
        UUID uuid = player.getUniqueId();
        stateMachine.cancelSession(uuid);
        protectionManager.clearTracking(uuid);
    }

    /**
     * Cleans up all active sessions and restores player protections during plugin disable.
     */
    public void shutdown() {
        stateMachine.clearAll();
        protectionManager.cleanupAll();
    }

    private boolean startRtp(Player player, World targetWorld) {
        UUID uuid = player.getUniqueId();
        Optional<PlayerRtpSession> sessionOpt = stateMachine.beginSession(uuid, targetWorld.getName());
        if (sessionOpt.isEmpty()) {
            return false;
        }
        PlayerRtpSession session = sessionOpt.get();
        PluginConfig config = configSupplier.get();

        logConsole(config.messages().console().rtpStarted(), Map.of(
                "%player%", player.getName(),
                "%world%", targetWorld.getName(),
                "%mode%", config.rtp().mode().name()));

        protectionManager.applyProtections(player, config);

        long delayTicks = config.rtp().initialDelayTicks();
        if (delayTicks <= 0L) {
            dispatchProvider(player, targetWorld, session);
        } else {
            ScheduledTaskHandle delayHandle = scheduler.runAtEntityLater(
                    player, () -> dispatchProvider(player, targetWorld, session), delayTicks);
            session.trackTask(delayHandle);
        }
        return true;
    }

    private void dispatchProvider(Player player, World targetWorld, PlayerRtpSession session) {
        UUID uuid = player.getUniqueId();
        if (!player.isOnline()) {
            stateMachine.cancelSession(uuid);
            protectionManager.clearTracking(uuid);
            return;
        }
        if (!stateMachine.transition(uuid, RtpState.PENDING, RtpState.AWAITING_TELEPORT)) {
            return;
        }

        PluginConfig config = configSupplier.get();
        long timeoutTicks = config.rtp().timeoutSeconds() * 20L;
        ScheduledTaskHandle timeoutHandle = scheduler.runGlobalLater(() -> {
            if (stateMachine.isAwaitingTeleport(uuid)) {
                stateMachine.cancelSession(uuid);
                logWarning(config.messages().console().rtpTimeout(), Map.of(
                        "%player%", player.getName(),
                        "%world%", targetWorld.getName()));
                if (player.isOnline()) {
                    protectionManager.removeProtections(player);
                    sendFailureMessage(player, config);
                } else {
                    protectionManager.clearTracking(uuid);
                }
            }
        }, timeoutTicks);
        session.trackTask(timeoutHandle);

        RtpProvider provider = activeProvider(config);
        provider.initiate(
                player,
                targetWorld,
                config,
                destination -> onTeleportLanded(player, destination, targetWorld.getName()),
                reason -> onTeleportFailed(player, targetWorld.getName(), reason));
    }

    private void onTeleportLanded(Player player, Location destination, String targetWorldName) {
        UUID uuid = player.getUniqueId();
        if (!stateMachine.transition(uuid, RtpState.AWAITING_TELEPORT, RtpState.GRACE_PERIOD)) {
            return;
        }

        Optional<PlayerRtpSession> sessionOpt = stateMachine.getSession(uuid);
        sessionOpt.ifPresent(PlayerRtpSession::cancelTasks);

        PluginConfig config = configSupplier.get();
        persistCompletion(player, targetWorldName);
        actionPipeline.execute(player, destination, config);

        logger.info(PlaceholderResolver.resolveLocation(
                config.messages().console().rtpCompleted(),
                player.getName(),
                destination,
                targetWorldName));

        long graceTicks = config.protection().gracePeriodTicks();
        if (graceTicks <= 0L) {
            finalizeGrace(player, config);
        } else {
            ScheduledTaskHandle graceHandle = scheduler.runAtEntityLater(
                    player, () -> finalizeGrace(player, config), graceTicks);
            sessionOpt.ifPresent(session -> session.trackTask(graceHandle));
        }
    }

    private void finalizeGrace(Player player, PluginConfig config) {
        UUID uuid = player.getUniqueId();
        if (player.isOnline()) {
            protectionManager.removeProtections(player);
        } else {
            protectionManager.clearTracking(uuid);
        }
        stateMachine.completeAndRemove(uuid);
        logConsole(config.messages().console().graceEnded(), Map.of("%player%", player.getName()));
    }

    private void onTeleportFailed(Player player, String worldName, String reason) {
        UUID uuid = player.getUniqueId();
        if (!stateMachine.isAwaitingTeleport(uuid)) {
            return;
        }
        stateMachine.cancelSession(uuid);
        PluginConfig config = configSupplier.get();

        logWarning(config.messages().console().rtpFailed(), Map.of(
                "%player%", player.getName(),
                "%world%", worldName,
                "%reason%", reason != null ? reason : "Unknown error"));

        if (player.isOnline()) {
            protectionManager.removeProtections(player);
            sendFailureMessage(player, config);
        } else {
            protectionManager.clearTracking(uuid);
        }
    }

    private void persistCompletion(Player player, String targetWorldName) {
        PlayerStateStorage storage = storageSupplier.get();
        if (storage.supportsOfflineLookup()) {
            storage.markCompleted(player.getUniqueId(), targetWorldName);
        } else {
            scheduler.runAtEntity(player, () -> {
                if (player.isOnline()) {
                    storage.markCompleted(player, targetWorldName);
                }
            });
        }
    }

    private void sendFailureMessage(Player player, PluginConfig config) {
        scheduler.runAtEntity(player, () -> {
            if (player.isOnline()) {
                String msg = config.messages().prefix() + config.messages().player().teleportFailed();
                player.sendMessage(PlaceholderResolver.colorize(msg));
            }
        });
    }

    private RtpProvider activeProvider(PluginConfig config) {
        return config.rtp().mode() == RtpMode.COMMAND ? commandProvider : nativeProvider;
    }

    private void logDebug(PluginConfig config, String message) {
        if (config.general().debug()) {
            logger.info("[Debug] " + message);
        }
    }

    private void logConsole(String template, Map<String, String> placeholders) {
        logger.info(PlaceholderResolver.resolve(template, placeholders));
    }

    private void logWarning(String template, Map<String, String> placeholders) {
        logger.warning(PlaceholderResolver.resolve(template, placeholders));
    }
}
