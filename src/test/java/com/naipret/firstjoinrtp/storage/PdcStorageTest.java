package com.naipret.firstjoinrtp.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PdcStorage} including multi-world tracking and legacy v1.7 key compatibility.
 */
class PdcStorageTest {

    private NamespacedKey legacyKey;
    private NamespacedKey worldsKey;
    private PdcStorage storage;
    private Map<NamespacedKey, Object> pdcMap;
    private Player player;

    @BeforeEach
    void setUp() {
        legacyKey = NamespacedKey.fromString("firstjoinrtp:rtp_completed");
        worldsKey = NamespacedKey.fromString("firstjoinrtp:rtp_completed_worlds");
        storage = new PdcStorage(legacyKey, worldsKey);
        pdcMap = new HashMap<>();

        PersistentDataContainer pdc = mock(PersistentDataContainer.class);
        when(pdc.get(any(NamespacedKey.class), eq(PersistentDataType.BYTE)))
                .thenAnswer(inv -> pdcMap.get(inv.getArgument(0)));
        when(pdc.get(any(NamespacedKey.class), eq(PersistentDataType.STRING)))
                .thenAnswer(inv -> pdcMap.get(inv.getArgument(0)));
        doAnswer(inv -> {
            pdcMap.put(inv.getArgument(0), inv.getArgument(2));
            return null;
        }).when(pdc).set(any(NamespacedKey.class), eq(PersistentDataType.STRING), any(String.class));
        doAnswer(inv -> {
            pdcMap.remove(inv.getArgument(0));
            return null;
        }).when(pdc).remove(any(NamespacedKey.class));

        player = mock(Player.class);
        when(player.getPersistentDataContainer()).thenReturn(pdc);
    }

    @Test
    void tracksCompletionPerWorldCaseInsensitively() {
        assertFalse(storage.supportsOfflineLookup());
        assertFalse(storage.hasCompleted(player, "world"));

        storage.markCompleted(player, "World");
        storage.markCompleted(player, "world_resource");

        assertTrue(storage.hasCompleted(player, "world"));
        assertTrue(storage.hasCompleted(player, "WORLD_RESOURCE"));
        assertFalse(storage.hasCompleted(player, "world_nether"));
        assertEquals(Set.of("world", "world_resource"), storage.getCompletedWorlds(player));

        storage.reset(player, "world");
        assertFalse(storage.hasCompleted(player, "world"));
        assertTrue(storage.hasCompleted(player, "world_resource"));

        storage.reset(player, null);
        assertTrue(storage.getCompletedWorlds(player).isEmpty());
    }

    @Test
    void recognizesAndClearsLegacyV17Flag() {
        pdcMap.put(legacyKey, (byte) 1);

        assertTrue(storage.hasCompleted(player, "world"));
        assertTrue(storage.hasCompleted(player, "survival"));

        storage.reset(player, "world");
        assertFalse(storage.hasCompleted(player, "world"));
        assertFalse(pdcMap.containsKey(legacyKey));
    }

    @Test
    void rejectsOfflineUuidCalls() {
        UUID id = UUID.randomUUID();
        assertThrows(UnsupportedOperationException.class, () -> storage.hasCompleted(id, "world"));
        assertThrows(UnsupportedOperationException.class, () -> storage.markCompleted(id, "world"));
        assertThrows(UnsupportedOperationException.class, () -> storage.reset(id, "world"));
        assertThrows(UnsupportedOperationException.class, () -> storage.getCompletedWorlds(id));
    }
}
