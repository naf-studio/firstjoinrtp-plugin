package com.naipret.firstjoinrtp;

import com.naipret.firstjoinrtp.action.PostRtpActionPipeline;
import com.naipret.firstjoinrtp.command.FirstJoinRtpCommand;
import com.naipret.firstjoinrtp.config.ConfigManager;
import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.metrics.MetricsManager;
import com.naipret.firstjoinrtp.rtp.ProtectionManager;
import com.naipret.firstjoinrtp.rtp.RtpCoordinator;
import com.naipret.firstjoinrtp.rtp.RtpStateMachine;
import com.naipret.firstjoinrtp.scheduler.FoliaTaskScheduler;
import com.naipret.firstjoinrtp.scheduler.TaskScheduler;
import com.naipret.firstjoinrtp.storage.LegacyPdcHelper;
import com.naipret.firstjoinrtp.storage.PdcStorage;
import com.naipret.firstjoinrtp.storage.PlayerStateStorage;
import com.naipret.firstjoinrtp.storage.StorageFactory;
import java.io.IOException;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main plugin entry point for FirstJoinRTP v2.
 * Wires configuration, Folia-compatible scheduling, pluggable storage, RTP coordination,
 * post-RTP actions, administrative commands, and bStats telemetry.
 */
public class FirstJoinRTP extends JavaPlugin {

    private NamespacedKey legacyCompletedKey;
    private NamespacedKey completedWorldsKey;
    private ConfigManager configManager;
    private TaskScheduler taskScheduler;
    private PlayerStateStorage storage;
    private PluginConfig.StorageConfig activeStorageConfig;
    private RtpCoordinator rtpCoordinator;
    private MetricsManager metricsManager;

    @Override
    public void onEnable() {
        this.legacyCompletedKey = new NamespacedKey(this, LegacyPdcHelper.LEGACY_COMPLETED_KEY);
        this.completedWorldsKey = new NamespacedKey(this, LegacyPdcHelper.COMPLETED_WORLDS_KEY);

        this.configManager = new ConfigManager(this);
        PluginConfig config = configManager.load();

        this.taskScheduler = new FoliaTaskScheduler(this);
        initializeStorage(config.storage());

        RtpStateMachine stateMachine = new RtpStateMachine();
        ProtectionManager protectionManager = new ProtectionManager(this, taskScheduler);
        PostRtpActionPipeline actionPipeline = new PostRtpActionPipeline(taskScheduler, getLogger());

        this.rtpCoordinator = new RtpCoordinator(
                configManager::getConfig,
                () -> this.storage,
                taskScheduler,
                stateMachine,
                protectionManager,
                actionPipeline,
                getLogger());

        getServer().getPluginManager().registerEvents(new RTPListener(rtpCoordinator), this);

        FirstJoinRtpCommand commandHandler = new FirstJoinRtpCommand(
                getDescription().getVersion(),
                configManager::getConfig,
                () -> this.storage,
                rtpCoordinator,
                taskScheduler,
                this::reloadPlugin,
                getLogger());

        PluginCommand rootCommand = getCommand("firstjoinrtp");
        if (rootCommand != null) {
            rootCommand.setExecutor(commandHandler);
            rootCommand.setTabCompleter(commandHandler);
        }

        this.metricsManager = new MetricsManager(this, configManager::getConfig);
        metricsManager.start();

        getLogger().info("FirstJoinRTP v" + getDescription().getVersion()
                + " enabled (mode=" + config.rtp().mode()
                + ", storage=" + config.storage().type() + ").");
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
     * Reloads configuration from disk and reinitializes storage if backend settings changed.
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

    /**
     * Returns the legacy v1.7 {@code rtp_completed} namespaced key.
     *
     * @return Legacy namespaced key.
     */
    public NamespacedKey getRtpCompletedKey() {
        return legacyCompletedKey;
    }

    private void initializeStorage(PluginConfig.StorageConfig storageConfig) {
        if (this.storage != null) {
            this.storage.shutdown();
        }
        PlayerStateStorage candidate = StorageFactory.create(
                storageConfig, getDataFolder(), legacyCompletedKey, completedWorldsKey, getLogger());
        try {
            candidate.initialize();
            this.storage = candidate;
            this.activeStorageConfig = storageConfig;
        } catch (IOException ex) {
            getLogger().severe("Failed to initialize " + storageConfig.type()
                    + " storage: " + ex.getMessage() + ". Falling back to PDC storage.");
            this.storage = new PdcStorage(legacyCompletedKey, completedWorldsKey);
            this.activeStorageConfig = storageConfig;
        }
    }
}
