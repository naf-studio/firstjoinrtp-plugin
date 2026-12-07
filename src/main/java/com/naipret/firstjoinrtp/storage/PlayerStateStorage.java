package com.naipret.firstjoinrtp.storage;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * Persistence contract for tracking per-world first-join RTP completion state.
 */
public interface PlayerStateStorage {

    /**
     * Initializes any underlying storage resources.
     *
     * @throws IOException If storage initialization fails.
     */
    void initialize() throws IOException;

    /**
     * Releases any open storage handles or connections.
     */
    void shutdown();

    /**
     * Indicates whether UUID-only queries and resets are supported for offline players.
     *
     * @return True if offline lookups are supported.
     */
    boolean supportsOfflineLookup();

    /**
     * Checks whether an online player has completed first-join RTP in the given world.
     *
     * @param player Online player instance.
     * @param worldName Target world name.
     * @return True if completed.
     */
    boolean hasCompleted(Player player, String worldName);

    /**
     * Checks whether a player UUID has completed first-join RTP in the given world.
     *
     * @param playerId Player UUID.
     * @param worldName Target world name.
     * @return True if completed.
     */
    boolean hasCompleted(UUID playerId, String worldName);

    /**
     * Marks first-join RTP as completed for an online player in the given world.
     *
     * @param player Online player instance.
     * @param worldName Target world name.
     */
    void markCompleted(Player player, String worldName);

    /**
     * Marks first-join RTP as completed for a player UUID in the given world.
     *
     * @param playerId Player UUID.
     * @param worldName Target world name.
     */
    void markCompleted(UUID playerId, String worldName);

    /**
     * Resets completion state for an online player in one world, or all worlds when {@code worldName} is null.
     *
     * @param player Online player instance.
     * @param worldName Target world name, or null to reset all worlds.
     */
    void reset(Player player, String worldName);

    /**
     * Resets completion state for a player UUID in one world, or all worlds when {@code worldName} is null.
     *
     * @param playerId Player UUID.
     * @param worldName Target world name, or null to reset all worlds.
     */
    void reset(UUID playerId, String worldName);

    /**
     * Returns the set of normalized world names where an online player has completed RTP.
     *
     * @param player Online player instance.
     * @return Set of completed world names.
     */
    Set<String> getCompletedWorlds(Player player);

    /**
     * Returns the set of normalized world names where a player UUID has completed RTP.
     *
     * @param playerId Player UUID.
     * @return Set of completed world names.
     */
    Set<String> getCompletedWorlds(UUID playerId);
}
