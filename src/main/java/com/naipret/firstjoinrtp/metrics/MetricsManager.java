package com.naipret.firstjoinrtp.metrics;

import java.util.logging.Logger;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Manages standard bStats telemetry initialization and shutdown.
 */
public class MetricsManager {

    public static final int BSTATS_PLUGIN_ID = 35923;

    private final JavaPlugin plugin;
    private final int pluginId;
    private Metrics metrics;

    /**
     * Creates a metrics manager with the default FirstJoinRTP bStats plugin ID.
     *
     * @param plugin Parent plugin instance.
     */
    public MetricsManager(JavaPlugin plugin) {
        this(plugin, BSTATS_PLUGIN_ID);
    }

    /**
     * Creates a metrics manager with an explicit bStats plugin ID.
     *
     * @param plugin Parent plugin instance.
     * @param pluginId bStats service ID; values less than or equal to zero disable telemetry.
     */
    public MetricsManager(JavaPlugin plugin, int pluginId) {
        this.plugin = plugin;
        this.pluginId = pluginId;
    }

    /**
     * Initializes standard bStats telemetry when a valid plugin ID is configured.
     */
    public void start() {
        if (pluginId <= 0) {
            return;
        }
        try {
            this.metrics = new Metrics(plugin, pluginId);
        } catch (RuntimeException ex) {
            Logger logger = plugin.getLogger();
            logger.warning("Failed to initialize bStats metrics: " + ex.getMessage());
        }
    }

    /**
     * Shuts down bStats cleanly during plugin disable.
     */
    public void shutdown() {
        if (metrics != null) {
            metrics.shutdown();
            metrics = null;
        }
    }
}
