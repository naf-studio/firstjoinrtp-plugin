package com.naipret.firstjoinrtp.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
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
        assertEquals(Set.of("world", "resource"), storage.getCompletedWorlds(playerId));

        storage.reset(playerId, "world");
        assertFalse(storage.hasCompleted(playerId, "world"));
        assertTrue(storage.hasCompleted(playerId, "resource"));

        storage.reset(playerId, null);
        assertTrue(storage.getCompletedWorlds(playerId).isEmpty());
    }

    @Test
    void ignoresNullAndBlankInputsSafely() {
        UUID playerId = UUID.randomUUID();
        storage.markCompleted(null, "world");
        storage.markCompleted(playerId, "   ");
        storage.reset(null, "world");

        assertFalse(storage.hasCompleted(null, "world"));
        assertFalse(storage.hasCompleted(playerId, ""));
        assertTrue(storage.getCompletedWorlds(null).isEmpty());
    }
}
