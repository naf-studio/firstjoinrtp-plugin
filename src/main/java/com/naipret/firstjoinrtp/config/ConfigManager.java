package com.naipret.firstjoinrtp.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Loads, validates, upgrades, and reloads {@code config.yml} into an immutable {@link PluginConfig}.
 */
public class ConfigManager {

    public static final String EXPECTED_CONFIG_VERSION = "2.0.0";
    public static final String CONFIG_FILE_NAME = "config.yml";
    public static final String BACKUP_FILE_NAME = "config.yml.bak";
    private static final String DEFAULT_RTP_COMMAND =
            "[CONSOLE] spreadplayers 0 0 150 10000 false %player%";
    private static final String DEFAULT_RESPAWN_COMMAND =
            "[CONSOLE] spawnpoint %player% %x% %y% %z%";

    private final File dataFolder;
    private final Supplier<InputStream> defaultConfigSupplier;
    private final Logger logger;
    private volatile PluginConfig currentConfig;

    /**
     * Creates a configuration manager.
     *
     * @param dataFolder Plugin data directory.
     * @param defaultConfigSupplier Supplier returning a fresh stream of the bundled {@code config.yml}.
     * @param logger Logger instance.
     */
    public ConfigManager(File dataFolder, Supplier<InputStream> defaultConfigSupplier, Logger logger) {
        this.dataFolder = dataFolder;
        this.defaultConfigSupplier = defaultConfigSupplier;
        this.logger = logger;
    }

    /**
     * Loads or reloads {@code config.yml} from disk, backing up incompatible schemas automatically.
     *
     * @return Validated {@link PluginConfig} snapshot.
     */
    public PluginConfig load() {
        ensureDataFolderExists();
        File configFile = new File(dataFolder, CONFIG_FILE_NAME);
        boolean upgraded = false;

        if (!configFile.exists()) {
            writeDefaultConfig(configFile);
        } else {
            YamlConfiguration existing = YamlConfiguration.loadConfiguration(configFile);
            String version = existing.getString("config-version", "");
            if (!EXPECTED_CONFIG_VERSION.equals(version)) {
                backupConfig(configFile);
                writeDefaultConfig(configFile);
                upgraded = true;
            }
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
        PluginConfig parsed = parseAndValidate(yaml);
        this.currentConfig = parsed;

        if (upgraded) {
            logger.warning(parsed.messages().console().configUpgraded());
        }

        return parsed;
    }

    /**
     * Returns the currently loaded configuration snapshot, loading it if needed.
     *
     * @return Active {@link PluginConfig}.
     */
    public PluginConfig getConfig() {
        PluginConfig snapshot = this.currentConfig;
        if (snapshot == null) {
            return load();
        }
        return snapshot;
    }

    private void ensureDataFolderExists() {
        if (!dataFolder.exists() && !dataFolder.mkdirs()) {
            logger.warning("Could not create plugin data directory: " + dataFolder.getAbsolutePath());
        }
    }

    private void backupConfig(File configFile) {
        Path source = configFile.toPath();
        Path backup = new File(dataFolder, BACKUP_FILE_NAME).toPath();
        try {
            Files.copy(source, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            logger.severe("Failed to back up config.yml to " + BACKUP_FILE_NAME + ": " + ex.getMessage());
        }
    }

    private void writeDefaultConfig(File targetFile) {
        try (InputStream in = defaultConfigSupplier.get()) {
            if (in == null) {
                logger.severe("Bundled default config.yml resource is missing.");
                return;
            }
            Files.copy(in, targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            logger.severe("Failed to write default config.yml: " + ex.getMessage());
        }
    }

    private PluginConfig parseAndValidate(FileConfiguration yaml) {
        String configVersion = yaml.getString("config-version", EXPECTED_CONFIG_VERSION);

        List<String> rawWorlds = yaml.getStringList("worlds");
        List<String> worlds = new ArrayList<>();
        for (String world : rawWorlds) {
            if (world != null && !world.isBlank()) {
                worlds.add(world.trim());
            }
        }
        if (worlds.isEmpty()) {
            logger.warning("worlds is empty; defaulting to [\"world\"].");
            worlds.add("world");
        }

        String rtpCommand = yaml.getString("rtp.command", DEFAULT_RTP_COMMAND);
        if (rtpCommand == null || rtpCommand.isBlank()) {
            rtpCommand = DEFAULT_RTP_COMMAND;
        }
        PluginConfig.RtpConfig rtp = new PluginConfig.RtpConfig(rtpCommand.trim());

        List<String> respawnCommands = parseRespawnCommands(yaml);
        PluginConfig.RespawnConfig respawn =
                new PluginConfig.RespawnConfig(Collections.unmodifiableList(respawnCommands));

        boolean hidePlayer = yaml.getBoolean("protection.hide-player", true);
        boolean preventDamage = yaml.getBoolean("protection.prevent-damage", true);
        boolean preventMobTarget = yaml.getBoolean("protection.prevent-mob-target", true);
        boolean applyBlindness = yaml.getBoolean("protection.apply-blindness", false);
        int blindnessTicks = Math.max(1, yaml.getInt("protection.blindness-duration-ticks", 60));
        long graceTicks = Math.max(0L, yaml.getLong("protection.grace-period-ticks", 40L));
        PluginConfig.ProtectionConfig protection = new PluginConfig.ProtectionConfig(
                hidePlayer, preventDamage, preventMobTarget, applyBlindness, blindnessTicks, graceTicks);

        PluginConfig.FeedbackConfig feedback = new PluginConfig.FeedbackConfig(
                yaml.getBoolean("feedback.chat-enabled", false),
                yaml.getBoolean("feedback.title-enabled", false),
                Math.max(0, yaml.getInt("feedback.title-fade-in-ticks", 10)),
                Math.max(0, yaml.getInt("feedback.title-stay-ticks", 40)),
                Math.max(0, yaml.getInt("feedback.title-fade-out-ticks", 10)),
                yaml.getBoolean("feedback.actionbar-enabled", false),
                yaml.getBoolean("feedback.sound-enabled", true),
                yaml.getString("feedback.sound-name", "ENTITY_ENDERMAN_TELEPORT"),
                (float) Math.max(0.0, yaml.getDouble("feedback.sound-volume", 1.0)),
                (float) Math.max(0.0, yaml.getDouble("feedback.sound-pitch", 1.0)));

        boolean skipExisting = yaml.getBoolean("advanced.skip-existing-players", false);
        long initialDelayTicks = Math.max(0L, yaml.getLong("advanced.initial-delay-ticks", 10L));
        long timeoutSeconds = Math.max(1L, yaml.getLong("advanced.timeout-seconds", 15L));
        int minDistanceBlocks = Math.max(0, yaml.getInt("advanced.min-teleport-distance-blocks", 10));
        Set<PlayerTeleportEvent.TeleportCause> allowedCauses = parseTeleportCauses(yaml);
        String databaseFile = yaml.getString("advanced.database-file", "data.db");
        if (databaseFile == null || databaseFile.isBlank()) {
            databaseFile = "data.db";
        }
        boolean debug = yaml.getBoolean("advanced.debug", false);
        PluginConfig.AdvancedConfig advanced = new PluginConfig.AdvancedConfig(
                skipExisting,
                initialDelayTicks,
                timeoutSeconds,
                minDistanceBlocks,
                Collections.unmodifiableSet(allowedCauses),
                databaseFile.trim(),
                debug);

        PluginConfig.MessagesConfig messages = parseMessages(yaml);

        return new PluginConfig(
                configVersion,
                Collections.unmodifiableList(worlds),
                rtp,
                respawn,
                protection,
                feedback,
                advanced,
                messages);
    }

    private List<String> parseRespawnCommands(FileConfiguration yaml) {
        if (!yaml.contains("respawn.commands")) {
            return List.of(DEFAULT_RESPAWN_COMMAND);
        }
        List<String> commands = new ArrayList<>();
        for (String cmd : yaml.getStringList("respawn.commands")) {
            if (cmd != null && !cmd.isBlank()) {
                commands.add(cmd.trim());
            }
        }
        return commands;
    }

    private PluginConfig.MessagesConfig parseMessages(FileConfiguration yaml) {
        String prefix = yaml.getString("messages.prefix", "&8[&6FirstJoinRTP&8] &r");

        PluginConfig.PlayerMessages playerMessages = new PluginConfig.PlayerMessages(
                yaml.getString("messages.player.teleport-success",
                        "&aTeleported to %x%, %y%, %z% in %world%."),
                yaml.getString("messages.player.teleport-failed",
                        "&cUnable to find a safe random teleport location. Please contact an administrator."),
                yaml.getString("messages.player.title", "&aWelcome"),
                yaml.getString("messages.player.subtitle", "&7Spawned at %x%, %y%, %z%"),
                yaml.getString("messages.player.actionbar", "&aSafe location reached: %x%, %y%, %z%"));

        PluginConfig.CommandMessages commandMessages = new PluginConfig.CommandMessages(
                yaml.getString("messages.command.no-permission",
                        "&cYou do not have permission to execute this command."),
                yaml.getString("messages.command.usage",
                        "&eUsage: /%label% <reload|status|reset|trigger|version>"),
                yaml.getString("messages.command.player-not-found",
                        "&cPlayer %player% was not found."),
                yaml.getString("messages.command.player-must-be-online",
                        "&cPlayer %player% must be online to execute this action."),
                yaml.getString("messages.command.world-not-found",
                        "&cWorld %world% is not loaded."),
                yaml.getString("messages.command.reloaded",
                        "&aConfiguration reloaded successfully."),
                yaml.getString("messages.command.status-header",
                        "&eFirstJoinRTP status for %player%:"),
                yaml.getString("messages.command.status-completed",
                        "&7  %world%: &aCOMPLETED"),
                yaml.getString("messages.command.status-pending",
                        "&7  %world%: &eNOT COMPLETED"),
                yaml.getString("messages.command.reset-all",
                        "&aReset FirstJoinRTP state for %player% across all worlds."),
                yaml.getString("messages.command.reset-world",
                        "&aReset FirstJoinRTP state for %player% in world %world%."),
                yaml.getString("messages.command.trigger-started",
                        "&aTriggered first-join RTP for %player% in world %world%."),
                yaml.getString("messages.command.trigger-already-active",
                        "&cPlayer %player% already has an active RTP sequence."),
                yaml.getString("messages.command.version-info",
                        "&eFirstJoinRTP v%version%"));

        PluginConfig.ConsoleMessages consoleMessages = new PluginConfig.ConsoleMessages(
                yaml.getString("messages.console.config-upgraded",
                        "Detected incompatible config.yml schema. Backed up previous configuration to "
                                + "config.yml.bak and generated a fresh config.yml."),
                yaml.getString("messages.console.rtp-started",
                        "Initiating first-join RTP for %player% in world %world%."),
                yaml.getString("messages.console.rtp-completed",
                        "Completed first-join RTP for %player% at %x%, %y%, %z% in world %world%."),
                yaml.getString("messages.console.rtp-failed",
                        "First-join RTP failed for %player% in world %world%: %reason%"),
                yaml.getString("messages.console.rtp-timeout",
                        "First-join RTP timed out for %player% in world %world%. Restoring protections."),
                yaml.getString("messages.console.grace-ended",
                        "Protection grace period ended for %player%."),
                yaml.getString("messages.console.reloaded",
                        "Configuration reloaded by %player%."));

        return new PluginConfig.MessagesConfig(prefix, playerMessages, commandMessages, consoleMessages);
    }

    private Set<PlayerTeleportEvent.TeleportCause> parseTeleportCauses(FileConfiguration yaml) {
        Set<PlayerTeleportEvent.TeleportCause> causes = EnumSet.noneOf(PlayerTeleportEvent.TeleportCause.class);
        List<String> raw = yaml.getStringList("advanced.allowed-teleport-causes");
        for (String name : raw) {
            if (name == null || name.isBlank()) {
                continue;
            }
            try {
                causes.add(PlayerTeleportEvent.TeleportCause.valueOf(name.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ex) {
                logger.warning("Unknown TeleportCause in advanced.allowed-teleport-causes: " + name);
            }
        }
        if (causes.isEmpty()) {
            causes.add(PlayerTeleportEvent.TeleportCause.COMMAND);
            causes.add(PlayerTeleportEvent.TeleportCause.PLUGIN);
            causes.add(PlayerTeleportEvent.TeleportCause.UNKNOWN);
        }
        return causes;
    }
}
