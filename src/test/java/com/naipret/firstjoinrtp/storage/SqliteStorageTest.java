package com.naipret.firstjoinrtp.storage;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for {@link SqliteStorage} using a real temporary SQLite database.
 */
class SqliteStorageTest {

    @TempDir
    Path tempDir;

    private SqliteStorage storage;

    @BeforeEach
    void setUp() throws IOException {
        storage = new SqliteStorage(
                tempDir.resolve("data.db").toFile(),
                Logger.getLogger("SqliteStorageTest"));
        storage.initialize();
    }

    @AfterEach
    void tearDown() {
        storage.shutdown();
    }

    @Test
    void supportsOfflineQueriesAndMultiWorldResets() {
        UUID playerId = UUID.randomUUID();

        assertFalse(storage.hasCompleted(playerId, "world"));
        storage.markCompleted(playerId, "World");
        storage.markCompleted(playerId, "resource");

        assertTrue(storage.hasCompleted(playerId, "world"));
        assertTrue(storage.hasCompleted(playerId, "RESOURCE"));

        storage.reset(playerId, "world");
        assertFalse(storage.hasCompleted(playerId, "world"));
        assertTrue(storage.hasCompleted(playerId, "resource"));

        storage.reset(playerId, null);
        assertFalse(storage.hasCompleted(playerId, "world"));
        assertFalse(storage.hasCompleted(playerId, "resource"));
    }

    @Test
    void ignoresNullAndBlankInputsSafely() {
        UUID playerId = UUID.randomUUID();
        storage.markCompleted(null, "world");
        storage.markCompleted(playerId, "   ");
        storage.reset(null, "world");

        assertFalse(storage.hasCompleted(null, "world"));
        assertFalse(storage.hasCompleted(playerId, ""));
    }

    @Test
    void failsCleanlyWhenDatabasePathIsDirectory() throws IOException {
        Path dirPath = Files.createDirectory(tempDir.resolve("not-a-file"));
        SqliteStorage invalid = new SqliteStorage(dirPath.toFile(), Logger.getLogger("SqliteStorageTest-invalid"));

        assertThrows(IOException.class, invalid::initialize);
        assertFalse(invalid.hasCompleted(UUID.randomUUID(), "world"));
    }
}
