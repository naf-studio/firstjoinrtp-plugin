package com.naipret.firstjoinrtp.action;

import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import java.util.Locale;
import java.util.logging.Logger;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Executes ordered post-RTP actions including native spawnpoint assignment, commands, and player feedback.
 */
public class PostRtpActionPipeline {

    private final TaskScheduler scheduler;
    private final CommandDispatcher commandDispatcher;
    private final Logger logger;

    /**
     * Functional interface abstracting command dispatch for testability.
     */
    @FunctionalInterface
    public interface CommandDispatcher {
        /**
         * Dispatches a parsed command specification.
         *
         * @param player Subject player.
         * @param spec Parsed command specification.
         */
        void dispatch(Player player, CommandSpec spec);
    }

    /**
     * Creates a pipeline using the default Bukkit console and player dispatchers.
     *
     * @param scheduler Platform task scheduler.
     * @param logger Plugin logger.
     */
    public PostRtpActionPipeline(TaskScheduler scheduler, Logger logger) {
        this(scheduler, defaultDispatcher(scheduler), logger);
    }

    /**
     * Creates a pipeline with a custom command dispatcher for unit testing.
     *
     * @param scheduler Platform task scheduler.
     * @param commandDispatcher Custom command dispatcher.
     * @param logger Plugin logger.
     */
    public PostRtpActionPipeline(
            TaskScheduler scheduler, CommandDispatcher commandDispatcher, Logger logger) {
        this.scheduler = scheduler;
        this.commandDispatcher = commandDispatcher;
        this.logger = logger;
    }

    /**
     * Executes all configured post-RTP actions in order for the given player and landing location.
     *
     * @param player Subject player.
     * @param location Landing destination.
     * @param config Active plugin configuration.
     */
    public void execute(Player player, Location location, PluginConfig config) {
        if (player == null || location == null || config == null) {
            return;
        }
        World locWorld = location.getWorld();
        String fallbackWorld = locWorld != null ? locWorld.getName() : player.getWorld().getName();
        PluginConfig.PostRtpConfig postRtp = config.postRtp();

        if (postRtp.setNativeSpawnpoint()) {
            scheduler.runAtEntity(player, () -> {
                if (player.isOnline()) {
                    player.setRespawnLocation(location, true);
                }
            });
        }

        for (String rawCommand : postRtp.commands()) {
            String resolved = PlaceholderResolver.resolveLocation(
                    rawCommand, player.getName(), location, fallbackWorld);
            CommandSpec spec = CommandSpec.parse(resolved);
            if (spec != null) {
                commandDispatcher.dispatch(player, spec);
            }
        }

        sendFeedback(player, location, fallbackWorld, config);
    }

    @SuppressWarnings("deprecation")
    private void sendFeedback(
            Player player, Location location, String fallbackWorld, PluginConfig config) {
        PluginConfig.FeedbackConfig feedback = config.postRtp().feedback();
        PluginConfig.MessagesConfig messages = config.messages();

        if (!feedback.chatEnabled()
                && !feedback.titleEnabled()
                && !feedback.actionbarEnabled()
                && !feedback.soundEnabled()) {
            return;
        }

        scheduler.runAtEntity(player, () -> {
            if (!player.isOnline()) {
                return;
            }

            if (feedback.chatEnabled()) {
                String chatRaw = messages.prefix() + messages.player().teleportSuccess();
                String chatResolved = PlaceholderResolver.resolveLocation(
                        chatRaw, player.getName(), location, fallbackWorld);
                player.sendMessage(PlaceholderResolver.colorize(chatResolved));
            }

            if (feedback.titleEnabled()) {
                String title = PlaceholderResolver.colorize(PlaceholderResolver.resolveLocation(
                        messages.player().title(), player.getName(), location, fallbackWorld));
                String subtitle = PlaceholderResolver.colorize(PlaceholderResolver.resolveLocation(
                        messages.player().subtitle(), player.getName(), location, fallbackWorld));
                player.sendTitle(
                        title,
                        subtitle,
                        feedback.titleFadeInTicks(),
                        feedback.titleStayTicks(),
                        feedback.titleFadeOutTicks());
            }

            if (feedback.actionbarEnabled()) {
                String actionbar = PlaceholderResolver.colorize(PlaceholderResolver.resolveLocation(
                        messages.player().actionbar(), player.getName(), location, fallbackWorld));
                player.spigot().sendMessage(
                        ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(actionbar));
            }

            if (feedback.soundEnabled() && feedback.soundName() != null && !feedback.soundName().isBlank()) {
                playSoundSafely(player, location, feedback);
            }
        });
    }

    private void playSoundSafely(Player player, Location location, PluginConfig.FeedbackConfig feedback) {
        String soundName = feedback.soundName().trim();
        if (soundName.indexOf('.') >= 0 || soundName.indexOf(':') >= 0) {
            playSoundKey(player, location, soundName.toLowerCase(Locale.ROOT), soundName, feedback);
            return;
        }
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase(Locale.ROOT));
            player.playSound(location, sound, feedback.soundVolume(), feedback.soundPitch());
        } catch (IllegalArgumentException | LinkageError ex) {
            String keyFallback = soundName.toLowerCase(Locale.ROOT).replace('_', '.');
            playSoundKey(player, location, keyFallback, soundName, feedback);
        }
    }

    private void playSoundKey(
            Player player,
            Location location,
            String soundKey,
            String originalName,
            PluginConfig.FeedbackConfig feedback) {
        try {
            player.playSound(location, soundKey, feedback.soundVolume(), feedback.soundPitch());
        } catch (RuntimeException ex) {
            logger.warning("Invalid post-RTP sound '" + originalName + "': " + ex.getMessage());
        }
    }

    private static CommandDispatcher defaultDispatcher(TaskScheduler scheduler) {
        return (player, spec) -> {
            if (spec.executor() == CommandSpec.Executor.CONSOLE) {
                scheduler.runGlobal(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), spec.command()));
            } else {
                scheduler.runAtEntity(player, () -> {
                    if (player.isOnline()) {
                        player.performCommand(spec.command());
                    }
                });
            }
        };
    }
}
