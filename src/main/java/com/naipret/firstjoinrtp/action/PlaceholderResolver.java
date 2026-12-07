package com.naipret.firstjoinrtp.action;

import java.util.Map;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Interpolates placeholders and color codes across commands, chat messages, and console logs.
 */
public final class PlaceholderResolver {

    private PlaceholderResolver() {
    }

    /**
     * Replaces standard location and player placeholders in the given template.
     *
     * @param template Input string containing placeholders.
     * @param playerName Player display or account name.
     * @param location Target location (may be null for pre-teleport templates).
     * @param fallbackWorld World name used if {@code location} or its world is null.
     * @return Interpolated string.
     */
    public static String resolveLocation(
            String template, String playerName, Location location, String fallbackWorld) {
        if (template == null) {
            return "";
        }
        World locWorld = location != null ? location.getWorld() : null;
        String worldName = locWorld != null ? locWorld.getName() : (fallbackWorld != null ? fallbackWorld : "");
        String safePlayer = playerName != null ? playerName : "";

        String resolved = template
                .replace("%player%", safePlayer)
                .replace("%world%", worldName);

        if (location != null) {
            resolved = resolved
                    .replace("%x%", String.valueOf(location.getBlockX()))
                    .replace("%y%", String.valueOf(location.getBlockY()))
                    .replace("%z%", String.valueOf(location.getBlockZ()))
                    .replace("%yaw%", String.valueOf(Math.round(location.getYaw())))
                    .replace("%pitch%", String.valueOf(Math.round(location.getPitch())));
        }
        return resolved;
    }

    /**
     * Replaces arbitrary placeholder key-value pairs in the given template.
     *
     * @param template Input template.
     * @param placeholders Placeholder map (keys including delimiters such as {@code %player%}).
     * @return Interpolated string.
     */
    public static String resolve(String template, Map<String, String> placeholders) {
        if (template == null) {
            return "";
        }
        String result = template;
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                result = result.replace(entry.getKey(), entry.getValue() != null ? entry.getValue() : "");
            }
        }
        return result;
    }

    /**
     * Translates ampersand color codes into Minecraft section-sign color codes.
     *
     * @param input Raw message text.
     * @return Colorized text.
     */
    @SuppressWarnings("deprecation")
    public static String colorize(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&', input);
    }
}
