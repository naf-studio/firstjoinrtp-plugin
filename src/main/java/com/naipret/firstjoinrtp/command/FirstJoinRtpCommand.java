package com.naipret.firstjoinrtp.command;

import com.naipret.firstjoinrtp.action.PlaceholderResolver;
import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.rtp.RtpCoordinator;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import com.naipret.firstjoinrtp.storage.PlayerStateStorage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/**
 * Administrative command executor and tab completer for {@code /firstjoinrtp}.
 */
public class FirstJoinRtpCommand implements CommandExecutor, TabCompleter {

    public static final String PERM_RELOAD = "firstjoinrtp.admin.reload";
    public static final String PERM_STATUS = "firstjoinrtp.admin.status";
    public static final String PERM_RESET = "firstjoinrtp.admin.reset";
    public static final String PERM_TRIGGER = "firstjoinrtp.admin.trigger";
    public static final String PERM_VERSION = "firstjoinrtp.admin.version";

    private final String pluginVersion;
    private final Supplier<PluginConfig> configSupplier;
    private final Supplier<PlayerStateStorage> storageSupplier;
    private final RtpCoordinator coordinator;
    private final TaskScheduler scheduler;
    private final Runnable reloadAction;
    private final Logger logger;

    /**
     * Creates the {@code /firstjoinrtp} command handler.
     *
     * @param pluginVersion Plugin version string from {@code plugin.yml}.
     * @param configSupplier Active configuration supplier.
     * @param storageSupplier Active storage supplier.
     * @param coordinator RTP coordinator.
     * @param scheduler Platform task scheduler.
     * @param reloadAction Callback executed on {@code /firstjoinrtp reload}.
     * @param logger Plugin logger.
     */
    public FirstJoinRtpCommand(
            String pluginVersion,
            Supplier<PluginConfig> configSupplier,
            Supplier<PlayerStateStorage> storageSupplier,
            RtpCoordinator coordinator,
            TaskScheduler scheduler,
            Runnable reloadAction,
            Logger logger) {
        this.pluginVersion = pluginVersion;
        this.configSupplier = configSupplier;
        this.storageSupplier = storageSupplier;
        this.coordinator = coordinator;
        this.scheduler = scheduler;
        this.reloadAction = reloadAction;
        this.logger = logger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        PluginConfig config = configSupplier.get();
        if (args.length == 0) {
            sendMessage(sender, config, config.messages().command().usage(), Map.of("%label%", label));
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "reload" -> handleReload(sender, config);
            case "status" -> handleStatus(sender, config, label, args);
            case "reset" -> handleReset(sender, config, label, args);
            case "trigger" -> handleTrigger(sender, config, label, args);
            case "version" -> handleVersion(sender, config);
            default -> {
                sendMessage(sender, config, config.messages().command().usage(), Map.of("%label%", label));
                yield true;
            }
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> matches = new ArrayList<>();
            addIfPermitted(sender, PERM_RELOAD, "reload", prefix, matches);
            addIfPermitted(sender, PERM_STATUS, "status", prefix, matches);
            addIfPermitted(sender, PERM_RESET, "reset", prefix, matches);
            addIfPermitted(sender, PERM_TRIGGER, "trigger", prefix, matches);
            addIfPermitted(sender, PERM_VERSION, "version", prefix, matches);
            return matches;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2 && isPlayerArgSubcommand(sub, sender)) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> names = new ArrayList<>();
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    names.add(online.getName());
                }
            }
            return names;
        }

        if (args.length == 3 && isPlayerArgSubcommand(sub, sender)) {
            String prefix = args[2].toLowerCase(Locale.ROOT);
            List<String> worlds = new ArrayList<>();
            for (String worldName : configSupplier.get().general().targetWorlds()) {
                if (worldName.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    worlds.add(worldName);
                }
            }
            for (World loaded : Bukkit.getWorlds()) {
                String name = loaded.getName();
                if (name.toLowerCase(Locale.ROOT).startsWith(prefix) && !worlds.contains(name)) {
                    worlds.add(name);
                }
            }
            return worlds;
        }

        return Collections.emptyList();
    }

    private boolean handleReload(CommandSender sender, PluginConfig config) {
        if (!requirePermission(sender, PERM_RELOAD, config)) {
            return true;
        }
        reloadAction.run();
        PluginConfig refreshed = configSupplier.get();
        sendMessage(sender, refreshed, refreshed.messages().command().reloaded(), Map.of());
        logger.info(PlaceholderResolver.resolve(
                refreshed.messages().console().reloaded(), Map.of("%player%", sender.getName())));
        return true;
    }

    private boolean handleStatus(CommandSender sender, PluginConfig config, String label, String[] args) {
        if (!requirePermission(sender, PERM_STATUS, config)) {
            return true;
        }
        if (args.length < 2) {
            sendMessage(sender, config, config.messages().command().usage(), Map.of("%label%", label));
            return true;
        }

        String targetName = args[1];
        List<String> worldsToCheck = args.length >= 3
                ? List.of(args[2])
                : config.general().targetWorlds();

        PlayerStateStorage storage = storageSupplier.get();
        Player online = Bukkit.getPlayerExact(targetName);
        if (online != null) {
            Runnable statusTask = () -> {
                if (!online.isOnline()) {
                    return;
                }
                sendMessage(sender, config, config.messages().command().statusHeader(),
                        Map.of("%player%", online.getName()));
                for (String worldName : worldsToCheck) {
                    boolean completed = storage.hasCompleted(online, worldName);
                    String template = completed
                            ? config.messages().command().statusCompleted()
                            : config.messages().command().statusPending();
                    sendRaw(sender, PlaceholderResolver.resolve(template, Map.of("%world%", worldName)));
                }
            };
            if (storage.supportsOfflineLookup()) {
                statusTask.run();
            } else {
                scheduler.runAtEntity(online, statusTask);
            }
            return true;
        }

        if (!storage.supportsOfflineLookup()) {
            sendMessage(sender, config, config.messages().command().offlineLookupUnsupported(), Map.of());
            return true;
        }

        OfflinePlayer offline = resolveKnownOfflinePlayer(targetName);
        if (offline == null) {
            sendMessage(sender, config, config.messages().command().playerNotFound(),
                    Map.of("%player%", targetName));
            return true;
        }

        UUID uuid = offline.getUniqueId();
        String displayName = offline.getName() != null ? offline.getName() : targetName;
        sendMessage(sender, config, config.messages().command().statusHeader(),
                Map.of("%player%", displayName));
        for (String worldName : worldsToCheck) {
            boolean completed = storage.hasCompleted(uuid, worldName);
            String template = completed
                    ? config.messages().command().statusCompleted()
                    : config.messages().command().statusPending();
            sendRaw(sender, PlaceholderResolver.resolve(template, Map.of("%world%", worldName)));
        }
        return true;
    }

    private boolean handleReset(CommandSender sender, PluginConfig config, String label, String[] args) {
        if (!requirePermission(sender, PERM_RESET, config)) {
            return true;
        }
        if (args.length < 2) {
            sendMessage(sender, config, config.messages().command().usage(), Map.of("%label%", label));
            return true;
        }

        String targetName = args[1];
        String worldArg = args.length >= 3 ? args[2] : null;
        PlayerStateStorage storage = storageSupplier.get();

        Player online = Bukkit.getPlayerExact(targetName);
        if (online != null) {
            Runnable resetTask = () -> {
                if (!online.isOnline()) {
                    return;
                }
                storage.reset(online, worldArg);
                sendResetConfirmation(sender, config, online.getName(), worldArg);
            };
            if (storage.supportsOfflineLookup()) {
                resetTask.run();
            } else {
                scheduler.runAtEntity(online, resetTask);
            }
            return true;
        }

        if (!storage.supportsOfflineLookup()) {
            sendMessage(sender, config, config.messages().command().offlineLookupUnsupported(), Map.of());
            return true;
        }

        OfflinePlayer offline = resolveKnownOfflinePlayer(targetName);
        if (offline == null) {
            sendMessage(sender, config, config.messages().command().playerNotFound(),
                    Map.of("%player%", targetName));
            return true;
        }

        storage.reset(offline.getUniqueId(), worldArg);
        String displayName = offline.getName() != null ? offline.getName() : targetName;
        sendResetConfirmation(sender, config, displayName, worldArg);
        return true;
    }

    private boolean handleTrigger(CommandSender sender, PluginConfig config, String label, String[] args) {
        if (!requirePermission(sender, PERM_TRIGGER, config)) {
            return true;
        }
        if (args.length < 2) {
            sendMessage(sender, config, config.messages().command().usage(), Map.of("%label%", label));
            return true;
        }

        String targetName = args[1];
        Player online = Bukkit.getPlayerExact(targetName);
        if (online == null) {
            sendMessage(sender, config, config.messages().command().playerMustBeOnline(),
                    Map.of("%player%", targetName));
            return true;
        }

        World targetWorld;
        if (args.length >= 3) {
            targetWorld = Bukkit.getWorld(args[2]);
            if (targetWorld == null) {
                sendMessage(sender, config, config.messages().command().worldNotFound(),
                        Map.of("%world%", args[2]));
                return true;
            }
        } else {
            targetWorld = online.getWorld();
        }

        boolean started = coordinator.triggerManualRtp(online, targetWorld);
        if (started) {
            sendMessage(sender, config, config.messages().command().triggerStarted(), Map.of(
                    "%player%", online.getName(),
                    "%world%", targetWorld.getName()));
        } else {
            sendMessage(sender, config, config.messages().command().triggerAlreadyActive(), Map.of(
                    "%player%", online.getName()));
        }
        return true;
    }

    private boolean handleVersion(CommandSender sender, PluginConfig config) {
        if (!requirePermission(sender, PERM_VERSION, config)) {
            return true;
        }
        sendMessage(sender, config, config.messages().command().versionInfo(), Map.of(
                "%version%", pluginVersion,
                "%mode%", config.rtp().mode().name(),
                "%storage%", config.storage().type().name()));
        return true;
    }

    private void sendResetConfirmation(
            CommandSender sender, PluginConfig config, String playerName, String worldName) {
        if (worldName == null || worldName.isBlank()) {
            sendMessage(sender, config, config.messages().command().resetAll(),
                    Map.of("%player%", playerName));
        } else {
            sendMessage(sender, config, config.messages().command().resetWorld(),
                    Map.of("%player%", playerName, "%world%", worldName));
        }
    }

    @SuppressWarnings("deprecation")
    private OfflinePlayer resolveKnownOfflinePlayer(String name) {
        OfflinePlayer candidate = Bukkit.getOfflinePlayer(name);
        if (candidate.hasPlayedBefore() || candidate.isOnline()) {
            return candidate;
        }
        return null;
    }

    private boolean requirePermission(CommandSender sender, String permission, PluginConfig config) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        sendMessage(sender, config, config.messages().command().noPermission(), Map.of());
        return false;
    }

    private boolean isPlayerArgSubcommand(String sub, CommandSender sender) {
        return ("status".equals(sub) && sender.hasPermission(PERM_STATUS))
                || ("reset".equals(sub) && sender.hasPermission(PERM_RESET))
                || ("trigger".equals(sub) && sender.hasPermission(PERM_TRIGGER));
    }

    private void addIfPermitted(
            CommandSender sender, String permission, String candidate, String prefix, List<String> matches) {
        if (sender.hasPermission(permission) && candidate.startsWith(prefix)) {
            matches.add(candidate);
        }
    }

    private void sendMessage(
            CommandSender sender, PluginConfig config, String template, Map<String, String> placeholders) {
        String combined = config.messages().prefix() + template;
        sendRaw(sender, PlaceholderResolver.resolve(combined, placeholders));
    }

    private void sendRaw(CommandSender sender, String raw) {
        sender.sendMessage(PlaceholderResolver.colorize(raw));
    }
}
