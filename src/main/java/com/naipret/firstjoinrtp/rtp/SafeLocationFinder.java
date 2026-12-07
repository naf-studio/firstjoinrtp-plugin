package com.naipret.firstjoinrtp.rtp;

import com.naipret.firstjoinrtp.config.PluginConfig;
import java.util.Locale;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;

/**
 * Coordinate sampling, world border clamping, and safe landing verification for native RTP.
 */
public final class SafeLocationFinder {

    private static final double BORDER_MARGIN_BLOCKS = 16.0;
    private static final int NETHER_CEILING_Y = 125;

    private SafeLocationFinder() {
    }

    /**
     * Sampled horizontal block coordinates.
     *
     * @param x Block X coordinate.
     * @param z Block Z coordinate.
     */
    public record CoordinateCandidate(int x, int z) {
    }

    /**
     * Samples random X and Z coordinates within the configured ring and clamps them to world border bounds.
     *
     * @param config Native RTP configuration.
     * @param borderCenterX World border center X coordinate.
     * @param borderCenterZ World border center Z coordinate.
     * @param borderHalfSize Half of the world border diameter (size / 2.0).
     * @param random Random source.
     * @return Sampled and clamped {@link CoordinateCandidate}.
     */
    public static CoordinateCandidate sampleCandidate(
            PluginConfig.NativeRtpConfig config,
            double borderCenterX,
            double borderCenterZ,
            double borderHalfSize,
            Random random) {
        double minR = config.minRadiusBlocks();
        double maxR = Math.max(minR + 1.0, config.maxRadiusBlocks());
        double angle = random.nextDouble() * 2.0 * Math.PI;
        double radius = Math.sqrt(random.nextDouble() * (maxR * maxR - minR * minR) + minR * minR);

        double rawX = config.centerXBlocks() + Math.cos(angle) * radius;
        double rawZ = config.centerZBlocks() + Math.sin(angle) * radius;

        if (config.respectWorldBorder() && borderHalfSize > 0.0) {
            double margin = Math.min(BORDER_MARGIN_BLOCKS, Math.max(1.0, borderHalfSize * 0.1));
            double usableHalf = Math.max(0.0, borderHalfSize - margin);
            double minX = borderCenterX - usableHalf;
            double maxX = borderCenterX + usableHalf;
            double minZ = borderCenterZ - usableHalf;
            double maxZ = borderCenterZ + usableHalf;
            rawX = clamp(rawX, minX, maxX);
            rawZ = clamp(rawZ, minZ, maxZ);
        }

        return new CoordinateCandidate((int) Math.floor(rawX), (int) Math.floor(rawZ));
    }

    /**
     * Evaluates whether a vertical three-block column and biome satisfy configured safety constraints.
     *
     * @param ground Block the player stands on.
     * @param feet Block occupied by the player's feet.
     * @param head Block occupied by the player's head.
     * @param biomeName Biome enum name at the landing spot.
     * @param config Native RTP configuration.
     * @return True if the location is safe.
     */
    public static boolean isSafeSpot(
            Material ground,
            Material feet,
            Material head,
            String biomeName,
            PluginConfig.NativeRtpConfig config) {
        if (ground == null || feet == null || head == null) {
            return false;
        }
        return isSafeSpot(ground.name(), ground.isSolid(), feet.isAir(), head.isAir(), biomeName, config);
    }

    /**
     * Evaluates safety constraints using pre-resolved block properties without requiring a Bukkit registry.
     *
     * @param groundName Standing block material name.
     * @param groundSolid Whether the standing block is solid.
     * @param feetAir Whether the feet block is air.
     * @param headAir Whether the head block is air.
     * @param biomeName Biome enum name at the landing spot.
     * @param config Native RTP configuration.
     * @return True if the location is safe.
     */
    public static boolean isSafeSpot(
            String groundName,
            boolean groundSolid,
            boolean feetAir,
            boolean headAir,
            String biomeName,
            PluginConfig.NativeRtpConfig config) {
        if (groundName == null || !groundSolid) {
            return false;
        }
        if (config.isUnsafeBlock(groundName)) {
            return false;
        }
        if (!feetAir || !headAir) {
            return false;
        }
        return !config.isUnsafeBiome(biomeName);
    }

    /**
     * Scans a loaded column in the given world for a safe landing location.
     * Must be called on the region thread owning {@code (x, z)}.
     *
     * @param world Target world.
     * @param x Block X coordinate.
     * @param z Block Z coordinate.
     * @param config Native RTP configuration.
     * @return Safe {@link Location} centered on the block, or null if unsafe.
     */
    public static Location findSafeLocationInLoadedColumn(
            World world, int x, int z, PluginConfig.NativeRtpConfig config) {
        int minY = Math.max(world.getMinHeight(), config.minYBlocks());
        int maxY = Math.min(world.getMaxHeight() - 3, config.maxYBlocks());
        if (maxY < minY) {
            return null;
        }

        if (world.getEnvironment() == World.Environment.NETHER) {
            int startY = Math.min(maxY, NETHER_CEILING_Y);
            for (int y = startY; y >= minY; y--) {
                Location candidate = evaluateColumnAtY(world, x, y, z, config);
                if (candidate != null) {
                    return candidate;
                }
            }
            return null;
        }

        int highestY = world.getHighestBlockYAt(x, z);
        if (highestY < minY || highestY > maxY) {
            return null;
        }
        return evaluateColumnAtY(world, x, highestY, z, config);
    }

    private static Location evaluateColumnAtY(
            World world, int x, int y, int z, PluginConfig.NativeRtpConfig config) {
        Block ground = world.getBlockAt(x, y, z);
        Block feet = world.getBlockAt(x, y + 1, z);
        Block head = world.getBlockAt(x, y + 2, z);
        Biome biome = world.getBiome(x, y + 1, z);
        String biomeName = resolveBiomeName(biome);

        if (!isSafeSpot(ground.getType(), feet.getType(), head.getType(), biomeName, config)) {
            return null;
        }
        return new Location(world, x + 0.5, y + 1.0, z + 0.5);
    }

    private static String resolveBiomeName(Biome biome) {
        if (biome == null) {
            return "";
        }
        return biome.getKey().getKey().toUpperCase(Locale.ROOT);
    }

    private static double clamp(double value, double min, double max) {
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }
}
