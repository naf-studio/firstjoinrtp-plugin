package com.naipret.firstjoinrtp;

import com.naipret.firstjoinrtp.action.PostRtpActionPipeline;
import com.naipret.firstjoinrtp.command.FirstJoinRtpCommand;
import com.naipret.firstjoinrtp.config.ConfigManager;
import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.metrics.MetricsManager;
import com.naipret.firstjoinrtp.rtp.CommandRtpProvider;
import com.naipret.firstjoinrtp.rtp.ProtectionManager;
import com.naipret.firstjoinrtp.rtp.RtpCoordinator;
import com.naipret.firstjoinrtp.rtp.RtpProvider;
import com.naipret.firstjoinrtp.rtp.RtpStateMachine;
import com.naipret.firstjoinrtp.scheduler.FoliaTaskScheduler;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import com.naipret.firstjoinrtp.storage.PlayerStateStorage;
import com.naipret.firstjoinrtp.storage.SqliteStorage;
import java.io.File;
import java.io.IOException;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main plugin entry point for FirstJoinRTP.
 * Wires configuration, Folia-compatible scheduling, SQLite storage, RTP coordination,
 * post-RTP actions, administrative commands, and bStats telemetry.
 */
public class FirstJoinRTP extends JavaPlugin {

    private ConfigManager configManager;
    private TaskScheduler taskScheduler;
    private PlayerStateStorage storage;
    private PluginConfig.StorageConfig activeStorageConfig;
    private RtpCoordinator rtpCoordinator;
    private MetricsManager metricsManager;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(
                getDataFolder(), () -> getResource(ConfigManager.CONFIG_FILE_NAME), getLogger());
        PluginConfig config = configManager.load();

        this.taskScheduler = new FoliaTaskScheduler(this);
        if (!initializeStorage(config.storage())) {
            getLogger().severe("Disabling FirstJoinRTP because SQLite storage could not be initialized.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        RtpStateMachine stateMachine = new RtpStateMachine();
        ProtectionManager protectionManager = new ProtectionManager(this, taskScheduler);
        PostRtpActionPipeline actionPipeline = new PostRtpActionPipeline(
                taskScheduler, PostRtpActionPipeline.defaultDispatcher(taskScheduler), getLogger());
        RtpProvider rtpProvider = new CommandRtpProvider(taskScheduler);

        this.rtpCoordinator = new RtpCoordinator(
                configManager::getConfig,
                () -> this.storage,
                taskScheduler,
                stateMachine,
                protectionManager,
                actionPipeline,
                rtpProvider,
                getLogger());

        getServer().getPluginManager().registerEvents(new RTPListener(rtpCoordinator), this);

        FirstJoinRtpCommand commandHandler = new FirstJoinRtpCommand(
                getDescription().getVersion(),
                configManager::getConfig,
                () -> this.storage,
                rtpCoordinator,
                this::reloadPlugin,
                getLogger());

        PluginCommand rootCommand = getCommand("firstjoinrtp");
        if (rootCommand != null) {
            rootCommand.setExecutor(commandHandler);
            rootCommand.setTabCompleter(commandHandler);
        }

        int bstatsPluginId = MetricsManager.loadPluginId(getResource(MetricsManager.BUILD_PROPERTIES_RESOURCE));
        this.metricsManager = new MetricsManager(this, bstatsPluginId);
        metricsManager.start();

        getLogger().info("FirstJoinRTP v" + getDescription().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (rtpCoordinator != null) {
            rtpCoordinator.shutdown();
        }
        if (taskScheduler != null) {
            taskScheduler.cancelAllTasks();
        }
        if (storage != null) {
            storage.shutdown();
            storage = null;
        }
        if (metricsManager != null) {
            metricsManager.shutdown();
            metricsManager = null;
        }
        getLogger().info("FirstJoinRTP has been disabled.");
    }

    /**
     * Reloads configuration from disk and reinitializes SQLite storage if the database file changed.
     */
    public void reloadPlugin() {
        if (configManager == null) {
            return;
        }
        PluginConfig refreshed = configManager.load();
        if (!refreshed.storage().equals(activeStorageConfig)) {
            initializeStorage(refreshed.storage());
        }
    }

    private boolean initializeStorage(PluginConfig.StorageConfig storageConfig) {
        File dbFile = new File(getDataFolder(), storageConfig.sqliteFile());
        PlayerStateStorage candidate = new SqliteStorage(dbFile, getLogger());
        try {
            candidate.initialize();
        } catch (IOException ex) {
            getLogger().severe("Failed to initialize SQLite storage at "
                    + dbFile.getAbsolutePath() + ": " + ex.getMessage());
            return false;
        }
        if (this.storage != null) {
            this.storage.shutdown();
        }
        this.storage = candidate;
        this.activeStorageConfig = storageConfig;
        return true;
    }
}
