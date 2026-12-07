package com.naipret.firstjoinrtp.rtp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.naipret.firstjoinrtp.config.PluginConfig;
import java.util.Random;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link SafeLocationFinder} coordinate sampling, border clamping, and safety filters.
 */
class SafeLocationFinderTest {

    private static final PluginConfig.NativeRtpConfig DEFAULT_NATIVE = new PluginConfig.NativeRtpConfig(
            0,
            0,
            100,
            500,
            10,
            true,
            -60,
            256,
            Set.of("LAVA", "WATER", "CACTUS", "MAGMA_BLOCK"),
            Set.of("OCEAN", "DEEP_OCEAN", "RIVER"));

    @Test
    void clampsSampledCoordinatesInsideWorldBorder() {
        Random random = new Random(42L);
        for (int i = 0; i < 100; i++) {
            SafeLocationFinder.CoordinateCandidate candidate =
                    SafeLocationFinder.sampleCandidate(DEFAULT_NATIVE, 0.0, 0.0, 200.0, random);
            assertTrue(candidate.x() >= -184 && candidate.x() <= 184, "X out of border: " + candidate.x());
            assertTrue(candidate.z() >= -184 && candidate.z() <= 184, "Z out of border: " + candidate.z());
        }
    }

    @Test
    void evaluatesGroundFeetHeadAndBiomeSafety() {
        assertTrue(SafeLocationFinder.isSafeSpot("GRASS_BLOCK", true, true, true, "PLAINS", DEFAULT_NATIVE));
        assertFalse(SafeLocationFinder.isSafeSpot("LAVA", true, true, true, "PLAINS", DEFAULT_NATIVE));
        assertFalse(SafeLocationFinder.isSafeSpot("CACTUS", true, true, true, "DESERT", DEFAULT_NATIVE));
        assertFalse(SafeLocationFinder.isSafeSpot("GRASS_BLOCK", true, false, true, "PLAINS", DEFAULT_NATIVE));
        assertFalse(SafeLocationFinder.isSafeSpot("GRASS_BLOCK", true, true, false, "PLAINS", DEFAULT_NATIVE));
        assertFalse(SafeLocationFinder.isSafeSpot("GRASS_BLOCK", true, true, true, "OCEAN", DEFAULT_NATIVE));
        assertFalse(SafeLocationFinder.isSafeSpot("AIR", false, true, true, "PLAINS", DEFAULT_NATIVE));
        assertFalse(SafeLocationFinder.isSafeSpot(null, true, true, true, "PLAINS", DEFAULT_NATIVE));
    }

    @Test
    void findsSafeColumnInOverworldAndRejectsUnsafeBiome() {
        World world = mock(World.class);
        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);
        when(world.getEnvironment()).thenReturn(World.Environment.NORMAL);
        when(world.getHighestBlockYAt(10, 20)).thenReturn(70);

        Material solidGrass = mock(Material.class);
        when(solidGrass.name()).thenReturn("GRASS_BLOCK");
        when(solidGrass.isSolid()).thenReturn(true);

        Material air = mock(Material.class);
        when(air.isAir()).thenReturn(true);

        Block ground = mock(Block.class);
        Block feet = mock(Block.class);
        Block head = mock(Block.class);
        when(ground.getType()).thenReturn(solidGrass);
        when(feet.getType()).thenReturn(air);
        when(head.getType()).thenReturn(air);
        when(world.getBlockAt(10, 70, 20)).thenReturn(ground);
        when(world.getBlockAt(10, 71, 20)).thenReturn(feet);
        when(world.getBlockAt(10, 72, 20)).thenReturn(head);
        when(world.getBiome(10, 71, 20)).thenReturn(Biome.PLAINS);

        Location safe = SafeLocationFinder.findSafeLocationInLoadedColumn(world, 10, 20, DEFAULT_NATIVE);
        assertNotNull(safe);
        assertEquals(10.5, safe.getX());
        assertEquals(71.0, safe.getY());
        assertEquals(20.5, safe.getZ());

        when(world.getBiome(10, 71, 20)).thenReturn(Biome.OCEAN);
        assertNull(SafeLocationFinder.findSafeLocationInLoadedColumn(world, 10, 20, DEFAULT_NATIVE));
    }

    @Test
    void scansUnderNetherCeilingToFindSafePlatform() {
        World nether = mock(World.class);
        when(nether.getMinHeight()).thenReturn(0);
        when(nether.getMaxHeight()).thenReturn(128);
        when(nether.getEnvironment()).thenReturn(World.Environment.NETHER);

        Material netherrack = mock(Material.class);
        when(netherrack.name()).thenReturn("NETHERRACK");
        when(netherrack.isSolid()).thenReturn(true);
        when(netherrack.isAir()).thenReturn(false);

        Material air = mock(Material.class);
        when(air.name()).thenReturn("AIR");
        when(air.isSolid()).thenReturn(false);
        when(air.isAir()).thenReturn(true);

        Block solidBlock = mock(Block.class);
        when(solidBlock.getType()).thenReturn(netherrack);
        Block airBlock = mock(Block.class);
        when(airBlock.getType()).thenReturn(air);

        for (int y = 0; y <= 127; y++) {
            when(nether.getBlockAt(5, y, 5)).thenReturn(solidBlock);
            when(nether.getBiome(5, y, 5)).thenReturn(Biome.NETHER_WASTES);
        }
        when(nether.getBlockAt(5, 65, 5)).thenReturn(airBlock);
        when(nether.getBlockAt(5, 66, 5)).thenReturn(airBlock);

        Location safe = SafeLocationFinder.findSafeLocationInLoadedColumn(nether, 5, 5, DEFAULT_NATIVE);
        assertNotNull(safe);
        assertEquals(5.5, safe.getX());
        assertEquals(65.0, safe.getY());
        assertEquals(5.5, safe.getZ());
    }
}
