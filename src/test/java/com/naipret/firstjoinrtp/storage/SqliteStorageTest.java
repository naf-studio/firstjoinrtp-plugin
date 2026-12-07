package com.naipret.firstjoinrtp.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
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

    private NamespacedKey legacyKey;
    private SqliteStorage storage;

    @BeforeEach
    void setUp() throws IOException {
        legacyKey = NamespacedKey.fromString("firstjoinrtp:rtp_completed");
        storage = new SqliteStorage(
                tempDir.resolve("data.db").toFile(),
                legacyKey,
                Logger.getLogger("SqliteStorageTest"));
        storage.initialize();
    }

    @AfterEach
    void tearDown() {
        storage.shutdown();
    }

    @Test
    void supportsOfflineQueriesAndMultiWorldResets() {
        assertTrue(storage.supportsOfflineLookup());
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
    void migratesLegacyV17PdcFlagAutomatically() {
        UUID playerId = UUID.randomUUID();
        Player player = mock(Player.class);
        PersistentDataContainer pdc = mock(PersistentDataContainer.class);
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getPersistentDataContainer()).thenReturn(pdc);
        when(pdc.get(legacyKey, PersistentDataType.BYTE)).thenReturn((byte) 1);

        assertTrue(storage.hasCompleted(player, "world"));
        assertTrue(storage.hasCompleted(playerId, "world"));

        storage.reset(player, "world");
        verify(pdc).remove(legacyKey);
        assertFalse(storage.hasCompleted(playerId, "world"));
    }
}
