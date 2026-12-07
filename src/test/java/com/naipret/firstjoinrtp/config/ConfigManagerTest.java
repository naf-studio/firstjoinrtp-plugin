package com.naipret.firstjoinrtp.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for {@link ConfigManager} covering default generation, validation, reload, and v1 migration.
 */
class ConfigManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsDefaultV2ConfigWhenMissing() {
        Logger logger = Logger.getLogger("ConfigManagerTest-default");
        ConfigManager manager = createManager(logger);

        PluginConfig config = manager.load();

        assertEquals("2.0.0", config.configVersion());
        assertEquals(List.of("world"), config.general().targetWorlds());
        assertFalse(config.general().skipExistingPlayers());
        assertEquals(StorageType.PDC, config.storage().type());
        assertEquals("data.db", config.storage().sqliteFile());
        assertEquals(10L, config.rtp().initialDelayTicks());
        assertEquals(15L, config.rtp().timeoutSeconds());
        assertEquals(10, config.rtp().minTeleportDistanceBlocks());
        assertTrue(config.postRtp().setNativeSpawnpoint());
        assertTrue(Files.exists(tempDir.resolve("config.yml")));
        assertFalse(Files.exists(tempDir.resolve("config.yml.v1.bak")));
    }

    @Test
    void backsUpLegacyV1ConfigAndGeneratesV2() throws IOException {
        Path configPath = tempDir.resolve("config.yml");
        String legacyContent = "target-world: \"survival\"\nrtp-command-enabled: true\n";
        Files.writeString(configPath, legacyContent, StandardCharsets.UTF_8);

        List<String> warnings = new ArrayList<>();
        Logger logger = Logger.getLogger("ConfigManagerTest-migrate");
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                warnings.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });

        ConfigManager manager = createManager(logger);
        PluginConfig config = manager.load();

        Path backupPath = tempDir.resolve("config.yml.v1.bak");
        assertTrue(Files.exists(backupPath));
        assertEquals(legacyContent, Files.readString(backupPath, StandardCharsets.UTF_8));
        assertEquals("2.0.0", config.configVersion());
        assertFalse(warnings.isEmpty());
        assertTrue(warnings.stream().anyMatch(msg -> msg.contains("config.yml.v1.bak")));
    }

    @Test
    void clampsInvalidValuesAndSupportsReload() throws IOException {
        Path configPath = tempDir.resolve("config.yml");
        String invalidYaml = """
                config-version: "2.0.0"
                general:
                  target-worlds: []
                  skip-existing-players: true
                storage:
                  type: "INVALID_BACKEND"
                  sqlite:
                    file: ""
                rtp:
                  initial-delay-ticks: -5
                  timeout-seconds: 0
                  min-teleport-distance-blocks: -10
                  command:
                    dispatch-command: ""
                    allowed-causes:
                      - "BOGUS_CAUSE"
                """;
        Files.writeString(configPath, invalidYaml, StandardCharsets.UTF_8);

        ConfigManager manager = createManager(Logger.getLogger("ConfigManagerTest-clamp"));
        PluginConfig config = manager.load();

        assertEquals(List.of("world"), config.general().targetWorlds());
        assertTrue(config.general().skipExistingPlayers());
        assertEquals(StorageType.PDC, config.storage().type());
        assertEquals("data.db", config.storage().sqliteFile());
        assertEquals(0L, config.rtp().initialDelayTicks());
        assertEquals(1L, config.rtp().timeoutSeconds());
        assertEquals(0, config.rtp().minTeleportDistanceBlocks());
        assertEquals(3, config.rtp().commandConfig().allowedCauses().size());

        String updatedYaml = """
                config-version: "2.0.0"
                general:
                  target-worlds:
                    - "survival"
                    - "resource"
                storage:
                  type: "SQLITE"
                rtp:
                  command:
                    dispatch-command: "[CONSOLE] cmi rt %player% %world%"
                """;
        Files.writeString(configPath, updatedYaml, StandardCharsets.UTF_8);

        PluginConfig reloaded = manager.load();
        assertEquals(List.of("survival", "resource"), reloaded.general().targetWorlds());
        assertTrue(reloaded.general().isTargetWorld("SURVIVAL"));
        assertFalse(reloaded.general().isTargetWorld("world_nether"));
        assertEquals(StorageType.SQLITE, reloaded.storage().type());
        assertEquals("[CONSOLE] cmi rt %player% %world%", reloaded.rtp().commandConfig().dispatchCommand());
    }

    private ConfigManager createManager(Logger logger) {
        File folder = tempDir.toFile();
        return new ConfigManager(
                folder,
                () -> ConfigManagerTest.class.getClassLoader().getResourceAsStream("config.yml"),
                logger);
    }
}
