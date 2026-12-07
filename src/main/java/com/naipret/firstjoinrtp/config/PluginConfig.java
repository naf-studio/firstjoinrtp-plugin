package com.naipret.firstjoinrtp.config;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Immutable typed representation of {@code config.yml} for FirstJoinRTP v2.
 *
 * @param configVersion Schema version string.
 * @param general General plugin settings.
 * @param storage Storage backend settings.
 * @param rtp Random teleport settings.
 * @param protection Player protection settings during RTP.
 * @param postRtp Post-RTP action and feedback settings.
 * @param messages Configurable chat and console message templates.
 */
public record PluginConfig(
        String configVersion,
        GeneralConfig general,
        StorageConfig storage,
        RtpConfig rtp,
        ProtectionConfig protection,
        PostRtpConfig postRtp,
        MessagesConfig messages) {

    /**
     * General plugin settings.
     *
     * @param targetWorlds Configured target world names.
     * @param skipExistingPlayers Whether players with prior server join history skip RTP.
     * @param debug Whether diagnostic logging is enabled.
     */
    public record GeneralConfig(
            List<String> targetWorlds,
            boolean skipExistingPlayers,
            boolean debug) {

        /**
         * Checks whether the specified world name matches any configured target world.
         *
         * @param worldName World name to check.
         * @return True if matched case-insensitively.
         */
        public boolean isTargetWorld(String worldName) {
            if (worldName == null || worldName.isBlank()) {
                return false;
            }
            for (String target : targetWorlds) {
                if (target.equalsIgnoreCase(worldName)) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * Storage backend configuration.
     *
     * @param type Active storage backend type.
     * @param sqliteFile Database file name under the plugin data folder.
     */
    public record StorageConfig(StorageType type, String sqliteFile) {
    }

    /**
     * Random teleport configuration.
     *
     * @param mode Active RTP provider mode.
     * @param initialDelayTicks Ticks to wait before initiating RTP.
     * @param timeoutSeconds Maximum seconds before cancelling an active RTP sequence.
     * @param minTeleportDistanceBlocks Minimum travel distance for command mode detection.
     * @param nativeConfig Settings for native asynchronous RTP.
     * @param commandConfig Settings for external command RTP.
     */
    public record RtpConfig(
            RtpMode mode,
            long initialDelayTicks,
            long timeoutSeconds,
            int minTeleportDistanceBlocks,
            NativeRtpConfig nativeConfig,
            CommandRtpConfig commandConfig) {
    }

    /**
     * Native asynchronous RTP settings.
     *
     * @param centerXBlocks Center X coordinate in blocks.
     * @param centerZBlocks Center Z coordinate in blocks.
     * @param minRadiusBlocks Minimum search radius in blocks.
     * @param maxRadiusBlocks Maximum search radius in blocks.
     * @param maxAttempts Maximum candidate coordinate checks.
     * @param respectWorldBorder Whether to clamp search bounds to the world border.
     * @param minYBlocks Minimum Y level to scan.
     * @param maxYBlocks Maximum Y level to scan.
     * @param unsafeBlocks Uppercase material names rejected during ground checks.
     * @param unsafeBiomes Uppercase biome names rejected during location selection.
     */
    public record NativeRtpConfig(
            int centerXBlocks,
            int centerZBlocks,
            int minRadiusBlocks,
            int maxRadiusBlocks,
            int maxAttempts,
            boolean respectWorldBorder,
            int minYBlocks,
            int maxYBlocks,
            Set<String> unsafeBlocks,
            Set<String> unsafeBiomes) {

        /**
         * Checks whether a material name is configured as unsafe.
         *
         * @param materialName Material enum name.
         * @return True if unsafe.
         */
        public boolean isUnsafeBlock(String materialName) {
            return materialName != null && unsafeBlocks.contains(materialName.toUpperCase(Locale.ROOT));
        }

        /**
         * Checks whether a biome name is configured as unsafe.
         *
         * @param biomeName Biome enum name.
         * @return True if unsafe.
         */
        public boolean isUnsafeBiome(String biomeName) {
            return biomeName != null && unsafeBiomes.contains(biomeName.toUpperCase(Locale.ROOT));
        }
    }

    /**
     * Command-based RTP provider settings.
     *
     * @param dispatchCommand Command template with optional {@code [CONSOLE]} or {@code [PLAYER]} prefix.
     * @param allowedCauses Teleport causes accepted as RTP completion.
     */
    public record CommandRtpConfig(
            String dispatchCommand,
            Set<PlayerTeleportEvent.TeleportCause> allowedCauses) {
    }

    /**
     * Player protection settings during RTP and grace period.
     *
     * @param hidePlayer Whether to hide the player from other online players.
     * @param preventDamage Whether to cancel incoming damage.
     * @param preventMobTarget Whether to cancel mob targeting.
     * @param applyBlindness Whether to apply temporary blindness.
     * @param blindnessDurationTicks Blindness duration in ticks.
     * @param gracePeriodTicks Grace period duration in ticks after teleportation.
     */
    public record ProtectionConfig(
            boolean hidePlayer,
            boolean preventDamage,
            boolean preventMobTarget,
            boolean applyBlindness,
            int blindnessDurationTicks,
            long gracePeriodTicks) {
    }

    /**
     * Post-RTP action pipeline settings.
     *
     * @param setNativeSpawnpoint Whether to set the player's native respawn location.
     * @param commands Ordered commands to execute after teleportation.
     * @param feedback Visual and audio feedback settings.
     */
    public record PostRtpConfig(
            boolean setNativeSpawnpoint,
            List<String> commands,
            FeedbackConfig feedback) {
    }

    /**
     * Visual and audio feedback settings after teleportation.
     *
     * @param chatEnabled Whether to send a chat message.
     * @param titleEnabled Whether to display a title and subtitle.
     * @param titleFadeInTicks Title fade-in duration in ticks.
     * @param titleStayTicks Title stay duration in ticks.
     * @param titleFadeOutTicks Title fade-out duration in ticks.
     * @param actionbarEnabled Whether to send an actionbar message.
     * @param soundEnabled Whether to play a sound effect.
     * @param soundName Sound enum name or namespaced key.
     * @param soundVolume Sound volume.
     * @param soundPitch Sound pitch.
     */
    public record FeedbackConfig(
            boolean chatEnabled,
            boolean titleEnabled,
            int titleFadeInTicks,
            int titleStayTicks,
            int titleFadeOutTicks,
            boolean actionbarEnabled,
            boolean soundEnabled,
            String soundName,
            float soundVolume,
            float soundPitch) {
    }

    /**
     * Configurable chat and console message templates.
     *
     * @param prefix Shared chat prefix.
     * @param player Player-facing messages.
     * @param command Administrative command responses.
     * @param console Console log templates.
     */
    public record MessagesConfig(
            String prefix,
            PlayerMessages player,
            CommandMessages command,
            ConsoleMessages console) {
    }

    /**
     * Player-facing message templates.
     *
     * @param teleportSuccess Sent after a successful teleport.
     * @param teleportFailed Sent when RTP fails.
     * @param title Title text displayed after teleport.
     * @param subtitle Subtitle text displayed after teleport.
     * @param actionbar Actionbar text displayed after teleport.
     */
    public record PlayerMessages(
            String teleportSuccess,
            String teleportFailed,
            String title,
            String subtitle,
            String actionbar) {
    }

    /**
     * Administrative command message templates.
     *
     * @param noPermission Missing permission response.
     * @param usage Command usage help.
     * @param playerNotFound Unknown player response.
     * @param playerMustBeOnline Offline target response for online-only actions.
     * @param worldNotFound Unloaded world response.
     * @param offlineLookupUnsupported Offline operation response on PDC backend.
     * @param reloaded Successful reload response.
     * @param statusHeader Header line for status output.
     * @param statusCompleted Line for a completed world.
     * @param statusPending Line for an uncompleted world.
     * @param resetAll Response when resetting all worlds.
     * @param resetWorld Response when resetting one world.
     * @param triggerStarted Response when manually triggering RTP.
     * @param triggerAlreadyActive Response when target already has an active RTP session.
     * @param versionInfo Version subcommand response.
     */
    public record CommandMessages(
            String noPermission,
            String usage,
            String playerNotFound,
            String playerMustBeOnline,
            String worldNotFound,
            String offlineLookupUnsupported,
            String reloaded,
            String statusHeader,
            String statusCompleted,
            String statusPending,
            String resetAll,
            String resetWorld,
            String triggerStarted,
            String triggerAlreadyActive,
            String versionInfo) {
    }

    /**
     * Console log message templates.
     *
     * @param configMigratedV1 Warning logged after backing up v1 config.
     * @param rtpStarted Logged when RTP begins.
     * @param rtpCompleted Logged when RTP finishes.
     * @param rtpFailed Logged when RTP fails.
     * @param rtpTimeout Logged when RTP times out.
     * @param graceEnded Logged when post-teleport grace ends.
     * @param reloaded Logged when configuration reloads.
     */
    public record ConsoleMessages(
            String configMigratedV1,
            String rtpStarted,
            String rtpCompleted,
            String rtpFailed,
            String rtpTimeout,
            String graceEnded,
            String reloaded) {
    }
}
