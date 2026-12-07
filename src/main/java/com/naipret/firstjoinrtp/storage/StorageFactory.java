package com.naipret.firstjoinrtp.storage;

import com.naipret.firstjoinrtp.config.PluginConfig;
import com.naipret.firstjoinrtp.config.StorageType;
import java.io.File;
import java.util.logging.Logger;
import org.bukkit.NamespacedKey;

/**
 * Factory creating the configured {@link PlayerStateStorage} implementation.
 */
public final class StorageFactory {

    private StorageFactory() {
    }

    /**
     * Instantiates the storage backend selected in {@link PluginConfig.StorageConfig}.
     *
     * @param config Storage configuration section.
     * @param dataFolder Plugin data folder.
     * @param legacyKey Legacy v1.7 {@code rtp_completed} key.
     * @param worldsKey Multi-world v2 {@code rtp_completed_worlds} key.
     * @param logger Logger instance.
     * @return Configured {@link PlayerStateStorage} instance.
     */
    public static PlayerStateStorage create(
            PluginConfig.StorageConfig config,
            File dataFolder,
            NamespacedKey legacyKey,
            NamespacedKey worldsKey,
            Logger logger) {
        if (config.type() == StorageType.SQLITE) {
            File dbFile = new File(dataFolder, config.sqliteFile());
            return new SqliteStorage(dbFile, legacyKey, logger);
        }
        return new PdcStorage(legacyKey, worldsKey);
    }
}
