package com.naipret.firstjoinrtp.metrics;

import com.naipret.firstjoinrtp.config.PluginConfig;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Manages bStats telemetry initialization, custom charts, and shutdown.
 */
public class MetricsManager {

    public static final int BSTATS_PLUGIN_ID = 35923;

    private final JavaPlugin plugin;
    private final Supplier<PluginConfig> configSupplier;
    private final int pluginId;
    private Metrics metrics;

    /**
     * Creates a metrics manager with the default FirstJoinRTP bStats plugin ID.
     *
     * @param plugin Parent plugin instance.
     * @param configSupplier Supplier returning the active {@link PluginConfig}.
     */
    public MetricsManager(JavaPlugin plugin, Supplier<PluginConfig> configSupplier) {
        this(plugin, configSupplier, BSTATS_PLUGIN_ID);
    }

    /**
     * Creates a metrics manager with an explicit bStats plugin ID.
     *
     * @param plugin Parent plugin instance.
     * @param configSupplier Supplier returning the active {@link PluginConfig}.
     * @param pluginId bStats service ID; values less than or equal to zero disable telemetry.
     */
    public MetricsManager(JavaPlugin plugin, Supplier<PluginConfig> configSupplier, int pluginId) {
        this.plugin = plugin;
        this.configSupplier = configSupplier;
        this.pluginId = pluginId;
    }

    /**
     * Initializes bStats and registers custom charts when a valid plugin ID is configured.
     */
    public void start() {
        if (pluginId <= 0) {
            return;
        }
        try {
            Metrics instance = new Metrics(plugin, pluginId);
            instance.addCustomChart(new SimplePie("rtp_mode", () -> configSupplier.get().rtp().mode().name()));
            instance.addCustomChart(
                    new SimplePie("storage_backend", () -> configSupplier.get().storage().type().name()));
            this.metrics = instance;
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
