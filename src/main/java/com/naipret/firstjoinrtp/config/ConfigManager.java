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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Loads, validates, migrates, and reloads {@code config.yml} into an immutable {@link PluginConfig}.
 */
public class ConfigManager {

    public static final String EXPECTED_CONFIG_VERSION = "2.0.0";
    public static final String CONFIG_FILE_NAME = "config.yml";
    public static final String V1_BACKUP_FILE_NAME = "config.yml.v1.bak";

    private static final List<String> DEFAULT_UNSAFE_BLOCKS = List.of(
            "LAVA", "WATER", "MAGMA_BLOCK", "CACTUS", "FIRE", "SOUL_FIRE",
            "CAMPFIRE", "SOUL_CAMPFIRE", "POWDER_SNOW", "SWEET_BERRY_BUSH",
            "WITHER_ROSE", "POINTED_DRIPSTONE", "COBWEB", "KELP",
            "KELP_PLANT", "SEAGRASS", "TALL_SEAGRASS");

    private static final List<String> DEFAULT_UNSAFE_BIOMES = List.of(
            "OCEAN", "DEEP_OCEAN", "COLD_OCEAN", "DEEP_COLD_OCEAN",
            "FROZEN_OCEAN", "DEEP_FROZEN_OCEAN", "LUKEWARM_OCEAN",
            "DEEP_LUKEWARM_OCEAN", "WARM_OCEAN", "RIVER", "FROZEN_RIVER");

    private final File dataFolder;
    private final Supplier<InputStream> defaultConfigSupplier;
    private final Logger logger;
    private volatile PluginConfig currentConfig;

    /**
     * Creates a manager bound to a Bukkit plugin instance.
     *
     * @param plugin Parent plugin instance.
     */
    public ConfigManager(JavaPlugin plugin) {
        this(plugin.getDataFolder(), () -> plugin.getResource(CONFIG_FILE_NAME), plugin.getLogger());
    }

    /**
     * Creates a manager with explicit folder, resource supplier, and logger for testability.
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
     * Loads or reloads {@code config.yml} from disk, migrating v1.x files automatically.
     *
     * @return Validated {@link PluginConfig} snapshot.
     */
    public PluginConfig load() {
        ensureDataFolderExists();
        File configFile = new File(dataFolder, CONFIG_FILE_NAME);
        boolean migratedFromV1 = false;

        if (!configFile.exists()) {
            writeDefaultConfig(configFile);
        } else {
            YamlConfiguration existing = YamlConfiguration.loadConfiguration(configFile);
            String version = existing.getString("config-version", "");
            if (!EXPECTED_CONFIG_VERSION.equals(version)) {
                backupLegacyConfig(configFile);
                writeDefaultConfig(configFile);
                migratedFromV1 = true;
            }
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
        PluginConfig parsed = parseAndValidate(yaml);
        this.currentConfig = parsed;

        if (migratedFromV1) {
            logger.warning(parsed.messages().console().configMigratedV1());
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

    private void backupLegacyConfig(File configFile) {
        Path source = configFile.toPath();
        Path backup = new File(dataFolder, V1_BACKUP_FILE_NAME).toPath();
        try {
            Files.copy(source, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            logger.severe("Failed to back up legacy config.yml to " + V1_BACKUP_FILE_NAME + ": " + ex.getMessage());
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

        List<String> rawWorlds = yaml.getStringList("general.target-worlds");
        List<String> targetWorlds = new ArrayList<>();
        for (String world : rawWorlds) {
            if (world != null && !world.isBlank()) {
                targetWorlds.add(world.trim());
            }
        }
        if (targetWorlds.isEmpty()) {
            logger.warning("general.target-worlds is empty; defaulting to [\"world\"].");
            targetWorlds.add("world");
        }
        boolean skipExisting = yaml.getBoolean("general.skip-existing-players", false);
        boolean debug = yaml.getBoolean("general.debug", false);
        PluginConfig.GeneralConfig general = new PluginConfig.GeneralConfig(
                Collections.unmodifiableList(targetWorlds), skipExisting, debug);

        StorageType storageType = parseEnum(
                yaml.getString("storage.type", "PDC"), StorageType.class, StorageType.PDC, "storage.type");
        String sqliteFile = yaml.getString("storage.sqlite.file", "data.db");
        if (sqliteFile == null || sqliteFile.isBlank()) {
            sqliteFile = "data.db";
        }
        PluginConfig.StorageConfig storage = new PluginConfig.StorageConfig(storageType, sqliteFile.trim());

        RtpMode rtpMode = parseEnum(
                yaml.getString("rtp.mode", "NATIVE"), RtpMode.class, RtpMode.NATIVE, "rtp.mode");
        long initialDelayTicks = Math.max(0L, yaml.getLong("rtp.initial-delay-ticks", 10L));
        long timeoutSeconds = Math.max(1L, yaml.getLong("rtp.timeout-seconds", 15L));
        int minDistanceBlocks = Math.max(0, yaml.getInt("rtp.min-teleport-distance-blocks", 10));

        int centerX = yaml.getInt("rtp.native.center-x-blocks", 0);
        int centerZ = yaml.getInt("rtp.native.center-z-blocks", 0);
        int minRadius = Math.max(0, yaml.getInt("rtp.native.min-radius-blocks", 150));
        int maxRadius = Math.max(minRadius + 1, yaml.getInt("rtp.native.max-radius-blocks", 5000));
        int maxAttempts = Math.max(1, yaml.getInt("rtp.native.max-attempts", 25));
        boolean respectBorder = yaml.getBoolean("rtp.native.respect-world-border", true);
        int minY = yaml.getInt("rtp.native.min-y-blocks", -60);
        int maxY = yaml.getInt("rtp.native.max-y-blocks", 256);
        if (maxY <= minY) {
            logger.warning("rtp.native.max-y-blocks must exceed min-y-blocks; resetting to [-60, 256].");
            minY = -60;
            maxY = 256;
        }
        Set<String> unsafeBlocks = parseUppercaseSet(
                yaml, "rtp.native.unsafe-blocks", DEFAULT_UNSAFE_BLOCKS);
        Set<String> unsafeBiomes = parseUppercaseSet(
                yaml, "rtp.native.unsafe-biomes", DEFAULT_UNSAFE_BIOMES);
        PluginConfig.NativeRtpConfig nativeConfig = new PluginConfig.NativeRtpConfig(
                centerX, centerZ, minRadius, maxRadius, maxAttempts, respectBorder,
                minY, maxY, Collections.unmodifiableSet(unsafeBlocks), Collections.unmodifiableSet(unsafeBiomes));

        String dispatchCommand = yaml.getString(
                "rtp.command.dispatch-command", "[CONSOLE] spreadplayers 0 0 150 10000 false %player%");
        if (dispatchCommand == null || dispatchCommand.isBlank()) {
            dispatchCommand = "[CONSOLE] spreadplayers 0 0 150 10000 false %player%";
        }
        Set<PlayerTeleportEvent.TeleportCause> allowedCauses = parseTeleportCauses(yaml);
        PluginConfig.CommandRtpConfig commandConfig = new PluginConfig.CommandRtpConfig(
                dispatchCommand.trim(), Collections.unmodifiableSet(allowedCauses));

        PluginConfig.RtpConfig rtp = new PluginConfig.RtpConfig(
                rtpMode, initialDelayTicks, timeoutSeconds, minDistanceBlocks, nativeConfig, commandConfig);

        boolean hidePlayer = yaml.getBoolean("protection.hide-player", true);
        boolean preventDamage = yaml.getBoolean("protection.prevent-damage", true);
        boolean preventMobTarget = yaml.getBoolean("protection.prevent-mob-target", true);
        boolean applyBlindness = yaml.getBoolean("protection.apply-blindness", false);
        int blindnessTicks = Math.max(1, yaml.getInt("protection.blindness-duration-ticks", 60));
        long graceTicks = Math.max(0L, yaml.getLong("protection.grace-period-ticks", 40L));
        PluginConfig.ProtectionConfig protection = new PluginConfig.ProtectionConfig(
                hidePlayer, preventDamage, preventMobTarget, applyBlindness, blindnessTicks, graceTicks);

        boolean setNativeSpawnpoint = yaml.getBoolean("post-rtp.set-native-spawnpoint", true);
        List<String> rawCommands = yaml.getStringList("post-rtp.commands");
        List<String> postCommands = new ArrayList<>();
        for (String cmd : rawCommands) {
            if (cmd != null && !cmd.isBlank()) {
                postCommands.add(cmd.trim());
            }
        }
        PluginConfig.FeedbackConfig feedback = new PluginConfig.FeedbackConfig(
                yaml.getBoolean("post-rtp.feedback.chat-enabled", true),
                yaml.getBoolean("post-rtp.feedback.title-enabled", false),
                Math.max(0, yaml.getInt("post-rtp.feedback.title-fade-in-ticks", 10)),
                Math.max(0, yaml.getInt("post-rtp.feedback.title-stay-ticks", 40)),
                Math.max(0, yaml.getInt("post-rtp.feedback.title-fade-out-ticks", 10)),
                yaml.getBoolean("post-rtp.feedback.actionbar-enabled", false),
                yaml.getBoolean("post-rtp.feedback.sound-enabled", true),
                yaml.getString("post-rtp.feedback.sound-name", "ENTITY_ENDERMAN_TELEPORT"),
                (float) Math.max(0.0, yaml.getDouble("post-rtp.feedback.sound-volume", 1.0)),
                (float) Math.max(0.0, yaml.getDouble("post-rtp.feedback.sound-pitch", 1.0)));
        PluginConfig.PostRtpConfig postRtp = new PluginConfig.PostRtpConfig(
                setNativeSpawnpoint, Collections.unmodifiableList(postCommands), feedback);

        PluginConfig.MessagesConfig messages = parseMessages(yaml);

        return new PluginConfig(configVersion, general, storage, rtp, protection, postRtp, messages);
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
                yaml.getString("messages.command.offline-lookup-unsupported",
                        "&cOffline player operations require storage.type set to SQLITE."),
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
                        "&eFirstJoinRTP v%version% &7| Mode: &f%mode% &7| Storage: &f%storage%"));

        PluginConfig.ConsoleMessages consoleMessages = new PluginConfig.ConsoleMessages(
                yaml.getString("messages.console.config-migrated-v1",
                        "Detected v1.x config.yml. Backed up legacy configuration to config.yml.v1.bak "
                                + "and generated v2.0.0 config.yml."),
                yaml.getString("messages.console.rtp-started",
                        "Initiating first-join RTP for %player% in world %world% using %mode% mode."),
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

    private <E extends Enum<E>> E parseEnum(String raw, Class<E> enumType, E fallback, String key) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            logger.warning("Invalid value '" + raw + "' for " + key + "; defaulting to " + fallback.name() + ".");
            return fallback;
        }
    }

    private Set<String> parseUppercaseSet(FileConfiguration yaml, String path, List<String> defaults) {
        List<String> values = yaml.isList(path) ? yaml.getStringList(path) : defaults;
        Set<String> result = new LinkedHashSet<>();
        for (String item : values) {
            if (item != null && !item.isBlank()) {
                result.add(item.trim().toUpperCase(Locale.ROOT));
            }
        }
        return result;
    }

    private Set<PlayerTeleportEvent.TeleportCause> parseTeleportCauses(FileConfiguration yaml) {
        Set<PlayerTeleportEvent.TeleportCause> causes = EnumSet.noneOf(PlayerTeleportEvent.TeleportCause.class);
        List<String> raw = yaml.getStringList("rtp.command.allowed-causes");
        for (String name : raw) {
            if (name == null || name.isBlank()) {
                continue;
            }
            try {
                causes.add(PlayerTeleportEvent.TeleportCause.valueOf(name.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ex) {
                logger.warning("Unknown TeleportCause in rtp.command.allowed-causes: " + name);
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
