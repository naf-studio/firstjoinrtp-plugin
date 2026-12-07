package com.naipret.firstjoinrtp.metrics;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.logging.Logger;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Manages standard bStats telemetry initialization and shutdown.
 */
public class MetricsManager {

    public static final String BUILD_PROPERTIES_RESOURCE = "build.properties";
    public static final String BSTATS_PLUGIN_ID_KEY = "bstats.plugin.id";

    private final JavaPlugin plugin;
    private final int pluginId;
    private Metrics metrics;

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
     * Reads and parses the build-time {@code bstats.plugin.id} property from a resource stream.
     *
     * @param propertiesStream Input stream of {@code build.properties}, or null when absent.
     * @return Positive bStats plugin ID, or {@code 0} when disabled or invalid.
     */
    public static int loadPluginId(InputStream propertiesStream) {
        if (propertiesStream == null) {
            return 0;
        }
        Properties properties = new Properties();
        try (InputStream stream = propertiesStream) {
            properties.load(stream);
        } catch (IOException ex) {
            return 0;
        }
        String raw = properties.getProperty(BSTATS_PLUGIN_ID_KEY);
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return Math.max(parsed, 0);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    /**
     * Initializes standard bStats telemetry when a positive plugin ID is configured.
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
