package com.naipret.firstjoinrtp.storage;

import java.util.Locale;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Shared helpers for reading and clearing legacy v1.7 PersistentDataContainer flags.
 */
public final class LegacyPdcHelper {

    public static final String LEGACY_COMPLETED_KEY = "rtp_completed";
    public static final String COMPLETED_WORLDS_KEY = "rtp_completed_worlds";

    private LegacyPdcHelper() {
    }

    /**
     * Checks whether the player carries the legacy v1.7 {@code rtp_completed} byte flag.
     *
     * @param player Target player.
     * @param legacyKey Legacy namespaced key.
     * @return True if the legacy completion flag is set to 1.
     */
    public static boolean hasLegacyFlag(Player player, NamespacedKey legacyKey) {
        if (player == null || legacyKey == null) {
            return false;
        }
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        Byte value = pdc.get(legacyKey, PersistentDataType.BYTE);
        return value != null && value == (byte) 1;
    }

    /**
     * Removes the legacy v1.7 {@code rtp_completed} flag from a player's container.
     *
     * @param player Target player.
     * @param legacyKey Legacy namespaced key.
     */
    public static void clearLegacyFlag(Player player, NamespacedKey legacyKey) {
        if (player == null || legacyKey == null) {
            return;
        }
        player.getPersistentDataContainer().remove(legacyKey);
    }

    /**
     * Normalizes a world name for consistent case-insensitive storage keys.
     *
     * @param worldName Raw world name.
     * @return Trimmed lowercase world name.
     */
    public static String normalizeWorld(String worldName) {
        return worldName.trim().toLowerCase(Locale.ROOT);
    }
}
