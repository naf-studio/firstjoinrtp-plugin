package com.naipret.firstjoinrtp.config;

import java.util.List;
import java.util.Set;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Immutable typed representation of {@code config.yml} for FirstJoinRTP.
 *
 * @param configVersion Schema version string.
 * @param worlds Configured target world names.
 * @param rtp Random teleport settings.
 * @param respawn Respawn and post-teleport command settings.
 * @param protection Player protection settings during RTP.
 * @param feedback Visual and audio feedback settings after teleportation.
 * @param advanced Advanced timing, detection, storage, and diagnostic settings.
 * @param messages Configurable chat and console message templates.
 */
public record PluginConfig(
        String configVersion,
        List<String> worlds,
        RtpConfig rtp,
        RespawnConfig respawn,
        ProtectionConfig protection,
        FeedbackConfig feedback,
        AdvancedConfig advanced,
        MessagesConfig messages) {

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
        for (String target : worlds) {
            if (target.equalsIgnoreCase(worldName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Random teleport command configuration.
     *
     * @param command Command template with optional {@code [CONSOLE]} or {@code [PLAYER]} prefix.
     */
    public record RtpConfig(String command) {
    }

    /**
     * Respawn and post-teleport command configuration.
     *
     * @param commands Ordered commands executed after teleportation.
     */
    public record RespawnConfig(List<String> commands) {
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
     * Advanced timing, teleport detection, storage, and diagnostic settings.
     *
     * @param skipExistingPlayers Whether players with prior server join history skip RTP.
     * @param initialDelayTicks Ticks to wait before initiating RTP.
     * @param timeoutSeconds Maximum seconds before cancelling an active RTP sequence.
     * @param minTeleportDistanceBlocks Minimum travel distance for teleport detection.
     * @param allowedTeleportCauses Teleport causes accepted as RTP completion.
     * @param databaseFile Local SQLite database file name inside the plugin data folder.
     * @param debug Whether diagnostic logging is enabled.
     */
    public record AdvancedConfig(
            boolean skipExistingPlayers,
            long initialDelayTicks,
            long timeoutSeconds,
            int minTeleportDistanceBlocks,
            Set<PlayerTeleportEvent.TeleportCause> allowedTeleportCauses,
            String databaseFile,
            boolean debug) {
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
     * @param configUpgraded Warning logged after backing up an incompatible config schema.
     * @param rtpStarted Logged when RTP begins.
     * @param rtpCompleted Logged when RTP finishes.
     * @param rtpFailed Logged when RTP fails.
     * @param rtpTimeout Logged when RTP times out.
     * @param graceEnded Logged when post-teleport grace ends.
     * @param reloaded Logged when configuration reloads.
     */
    public record ConsoleMessages(
            String configUpgraded,
            String rtpStarted,
            String rtpCompleted,
            String rtpFailed,
            String rtpTimeout,
            String graceEnded,
            String reloaded) {
    }
}
