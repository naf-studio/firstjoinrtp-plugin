package com.naipret.firstjoinrtp.storage;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * {@link PlayerStateStorage} implementation backed by Bukkit's {@link PersistentDataContainer}.
 * Preserves compatibility with the v1.7 {@code rtp_completed} key and supports multiple worlds.
 */
public class PdcStorage implements PlayerStateStorage {

    private final NamespacedKey legacyKey;
    private final NamespacedKey worldsKey;

    /**
     * Creates a PDC storage backend with explicit namespaced keys.
     *
     * @param legacyKey Legacy v1.7 {@code rtp_completed} key.
     * @param worldsKey Multi-world v2 {@code rtp_completed_worlds} key.
     */
    public PdcStorage(NamespacedKey legacyKey, NamespacedKey worldsKey) {
        this.legacyKey = legacyKey;
        this.worldsKey = worldsKey;
    }

    @Override
    public void initialize() {
        // PersistentDataContainer requires no external initialization.
    }

    @Override
    public void shutdown() {
        // PersistentDataContainer requires no shutdown cleanup.
    }

    @Override
    public boolean supportsOfflineLookup() {
        return false;
    }

    @Override
    public boolean hasCompleted(Player player, String worldName) {
        if (player == null || worldName == null || worldName.isBlank()) {
            return false;
        }
        if (LegacyPdcHelper.hasLegacyFlag(player, legacyKey)) {
            return true;
        }
        return readWorlds(player).contains(LegacyPdcHelper.normalizeWorld(worldName));
    }

    @Override
    public boolean hasCompleted(UUID playerId, String worldName) {
        throw new UnsupportedOperationException("PDC storage does not support offline UUID lookups.");
    }

    @Override
    public void markCompleted(Player player, String worldName) {
        if (player == null || worldName == null || worldName.isBlank()) {
            return;
        }
        Set<String> worlds = readWorlds(player);
        worlds.add(LegacyPdcHelper.normalizeWorld(worldName));
        writeWorlds(player, worlds);
    }

    @Override
    public void markCompleted(UUID playerId, String worldName) {
        throw new UnsupportedOperationException("PDC storage does not support offline UUID writes.");
    }

    @Override
    public void reset(Player player, String worldName) {
        if (player == null) {
            return;
        }
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        if (worldName == null || worldName.isBlank()) {
            pdc.remove(worldsKey);
            LegacyPdcHelper.clearLegacyFlag(player, legacyKey);
            return;
        }
        Set<String> worlds = readWorlds(player);
        worlds.remove(LegacyPdcHelper.normalizeWorld(worldName));
        if (worlds.isEmpty()) {
            pdc.remove(worldsKey);
        } else {
            writeWorlds(player, worlds);
        }
        LegacyPdcHelper.clearLegacyFlag(player, legacyKey);
    }

    @Override
    public void reset(UUID playerId, String worldName) {
        throw new UnsupportedOperationException("PDC storage does not support offline UUID resets.");
    }

    @Override
    public Set<String> getCompletedWorlds(Player player) {
        if (player == null) {
            return Collections.emptySet();
        }
        return Collections.unmodifiableSet(readWorlds(player));
    }

    @Override
    public Set<String> getCompletedWorlds(UUID playerId) {
        throw new UnsupportedOperationException("PDC storage does not support offline UUID queries.");
    }

    private Set<String> readWorlds(Player player) {
        String raw = player.getPersistentDataContainer().get(worldsKey, PersistentDataType.STRING);
        Set<String> worlds = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) {
            return worlds;
        }
        for (String entry : raw.split(",")) {
            if (!entry.isBlank()) {
                worlds.add(LegacyPdcHelper.normalizeWorld(entry));
            }
        }
        return worlds;
    }

    private void writeWorlds(Player player, Set<String> worlds) {
        player.getPersistentDataContainer().set(
                worldsKey, PersistentDataType.STRING, String.join(",", worlds));
    }
}
