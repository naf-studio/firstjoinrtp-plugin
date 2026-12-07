package com.naipret.firstjoinrtp.storage;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * {@link PlayerStateStorage} implementation backed by a local SQLite database file.
 */
public class SqliteStorage implements PlayerStateStorage {

    private static final String CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS player_rtp_state ("
                    + "player_uuid TEXT NOT NULL, "
                    + "world_name TEXT NOT NULL, "
                    + "completed_at INTEGER NOT NULL, "
                    + "PRIMARY KEY (player_uuid, world_name))";

    private static final String SELECT_ONE_SQL =
            "SELECT 1 FROM player_rtp_state WHERE player_uuid = ? AND world_name = ?";

    private static final String SELECT_WORLDS_SQL =
            "SELECT world_name FROM player_rtp_state WHERE player_uuid = ?";

    private static final String UPSERT_SQL =
            "INSERT OR REPLACE INTO player_rtp_state (player_uuid, world_name, completed_at) VALUES (?, ?, ?)";

    private static final String DELETE_ONE_SQL =
            "DELETE FROM player_rtp_state WHERE player_uuid = ? AND world_name = ?";

    private static final String DELETE_ALL_SQL =
            "DELETE FROM player_rtp_state WHERE player_uuid = ?";

    private final File databaseFile;
    private final Logger logger;
    private final Object lock = new Object();
    private Connection connection;

    /**
     * Creates a SQLite storage instance targeting the specified database file.
     *
     * @param databaseFile SQLite database file path.
     * @param logger Logger instance.
     */
    public SqliteStorage(File databaseFile, Logger logger) {
        this.databaseFile = databaseFile;
        this.logger = logger;
    }

    @Override
    public void initialize() throws IOException {
        synchronized (lock) {
            File parent = databaseFile.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IOException("Failed to create directory for SQLite database: " + parent.getAbsolutePath());
            }
            try {
                Class.forName("org.sqlite.JDBC");
                this.connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.getAbsolutePath());
                try (Statement stmt = connection.createStatement()) {
                    stmt.execute(CREATE_TABLE_SQL);
                }
            } catch (ClassNotFoundException ex) {
                throw new IOException("SQLite JDBC driver (org.sqlite.JDBC) is not available.", ex);
            } catch (SQLException ex) {
                throw new IOException("Failed to initialize SQLite database at " + databaseFile.getAbsolutePath(), ex);
            }
        }
    }

    @Override
    public void shutdown() {
        synchronized (lock) {
            if (connection != null) {
                try {
                    connection.close();
                } catch (SQLException ex) {
                    logger.warning("Error closing SQLite connection: " + ex.getMessage());
                } finally {
                    connection = null;
                }
            }
        }
    }

    @Override
    public boolean hasCompleted(UUID playerId, String worldName) {
        if (playerId == null || worldName == null || worldName.isBlank()) {
            return false;
        }
        synchronized (lock) {
            if (connection == null) {
                return false;
            }
            try (PreparedStatement stmt = connection.prepareStatement(SELECT_ONE_SQL)) {
                stmt.setString(1, playerId.toString());
                stmt.setString(2, normalizeWorld(worldName));
                try (ResultSet rs = stmt.executeQuery()) {
                    return rs.next();
                }
            } catch (SQLException ex) {
                logger.severe("SQLite query failed in hasCompleted: " + ex.getMessage());
                return false;
            }
        }
    }

    @Override
    public void markCompleted(UUID playerId, String worldName) {
        if (playerId == null || worldName == null || worldName.isBlank()) {
            return;
        }
        synchronized (lock) {
            if (connection == null) {
                return;
            }
            try (PreparedStatement stmt = connection.prepareStatement(UPSERT_SQL)) {
                stmt.setString(1, playerId.toString());
                stmt.setString(2, normalizeWorld(worldName));
                stmt.setLong(3, System.currentTimeMillis());
                stmt.executeUpdate();
            } catch (SQLException ex) {
                logger.severe("SQLite write failed in markCompleted: " + ex.getMessage());
            }
        }
    }

    @Override
    public void reset(UUID playerId, String worldName) {
        if (playerId == null) {
            return;
        }
        synchronized (lock) {
            if (connection == null) {
                return;
            }
            boolean resetAll = worldName == null || worldName.isBlank();
            try {
                if (resetAll) {
                    try (PreparedStatement stmt = connection.prepareStatement(DELETE_ALL_SQL)) {
                        stmt.setString(1, playerId.toString());
                        stmt.executeUpdate();
                    }
                } else {
                    try (PreparedStatement stmt = connection.prepareStatement(DELETE_ONE_SQL)) {
                        stmt.setString(1, playerId.toString());
                        stmt.setString(2, normalizeWorld(worldName));
                        stmt.executeUpdate();
                    }
                }
            } catch (SQLException ex) {
                logger.severe("SQLite delete failed in reset: " + ex.getMessage());
            }
        }
    }

    @Override
    public Set<String> getCompletedWorlds(UUID playerId) {
        if (playerId == null) {
            return Collections.emptySet();
        }
        synchronized (lock) {
            if (connection == null) {
                return Collections.emptySet();
            }
            Set<String> worlds = new LinkedHashSet<>();
            try (PreparedStatement stmt = connection.prepareStatement(SELECT_WORLDS_SQL)) {
                stmt.setString(1, playerId.toString());
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        worlds.add(rs.getString(1));
                    }
                }
            } catch (SQLException ex) {
                logger.severe("SQLite query failed in getCompletedWorlds: " + ex.getMessage());
            }
            return Collections.unmodifiableSet(worlds);
        }
    }

    private static String normalizeWorld(String worldName) {
        return worldName.trim().toLowerCase(Locale.ROOT);
    }
}
