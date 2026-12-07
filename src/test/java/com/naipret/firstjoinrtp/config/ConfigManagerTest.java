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
 * Unit tests for {@link ConfigManager} covering default generation, validation, reload, and schema upgrade backup.
 */
class ConfigManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsDefaultConfigWhenMissing() {
        Logger logger = Logger.getLogger("ConfigManagerTest-default");
        ConfigManager manager = createManager(logger);

        PluginConfig config = manager.load();

        assertEquals("2.0.0", config.configVersion());
        assertEquals(List.of("world"), config.worlds());
        assertEquals("[CONSOLE] spreadplayers 0 0 150 10000 false %player%", config.rtp().command());
        assertEquals(List.of("[CONSOLE] spawnpoint %player% %x% %y% %z%"), config.respawn().commands());
        assertFalse(config.feedback().chatEnabled());
        assertFalse(config.feedback().titleEnabled());
        assertFalse(config.feedback().actionbarEnabled());
        assertTrue(config.feedback().soundEnabled());
        assertFalse(config.advanced().skipExistingPlayers());
        assertEquals(10L, config.advanced().initialDelayTicks());
        assertEquals(15L, config.advanced().timeoutSeconds());
        assertEquals(10, config.advanced().minTeleportDistanceBlocks());
        assertEquals(3, config.advanced().allowedTeleportCauses().size());
        assertEquals("data.db", config.advanced().databaseFile());
        assertFalse(config.advanced().debug());
        assertTrue(Files.exists(tempDir.resolve("config.yml")));
        assertFalse(Files.exists(tempDir.resolve("config.yml.bak")));
    }

    @Test
    void backsUpIncompatibleConfigAndGeneratesDefault() throws IOException {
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

        Path backupPath = tempDir.resolve("config.yml.bak");
        assertTrue(Files.exists(backupPath));
        assertEquals(legacyContent, Files.readString(backupPath, StandardCharsets.UTF_8));
        assertEquals("2.0.0", config.configVersion());
        assertFalse(warnings.isEmpty());
        assertTrue(warnings.stream().anyMatch(msg -> msg.contains("config.yml.bak")));
    }

    @Test
    void clampsInvalidValuesAndSupportsReload() throws IOException {
        Path configPath = tempDir.resolve("config.yml");
        String invalidYaml = """
                config-version: "2.0.0"
                worlds: []
                rtp:
                  command: ""
                respawn:
                  commands: []
                protection:
                  blindness-duration-ticks: 0
                  grace-period-ticks: -5
                feedback:
                  title-fade-in-ticks: -1
                  title-stay-ticks: -2
                  title-fade-out-ticks: -3
                  sound-volume: -0.5
                  sound-pitch: -1.0
                advanced:
                  skip-existing-players: true
                  initial-delay-ticks: -5
                  timeout-seconds: 0
                  min-teleport-distance-blocks: -10
                  allowed-teleport-causes:
                    - "BOGUS_CAUSE"
                  database-file: ""
                """;
        Files.writeString(configPath, invalidYaml, StandardCharsets.UTF_8);

        ConfigManager manager = createManager(Logger.getLogger("ConfigManagerTest-clamp"));
        PluginConfig config = manager.load();

        assertEquals(List.of("world"), config.worlds());
        assertEquals("[CONSOLE] spreadplayers 0 0 150 10000 false %player%", config.rtp().command());
        assertTrue(config.respawn().commands().isEmpty());
        assertEquals(1, config.protection().blindnessDurationTicks());
        assertEquals(0L, config.protection().gracePeriodTicks());
        assertFalse(config.feedback().chatEnabled());
        assertEquals(0, config.feedback().titleFadeInTicks());
        assertEquals(0, config.feedback().titleStayTicks());
        assertEquals(0, config.feedback().titleFadeOutTicks());
        assertEquals(0.0f, config.feedback().soundVolume());
        assertEquals(0.0f, config.feedback().soundPitch());
        assertTrue(config.advanced().skipExistingPlayers());
        assertEquals(0L, config.advanced().initialDelayTicks());
        assertEquals(1L, config.advanced().timeoutSeconds());
        assertEquals(0, config.advanced().minTeleportDistanceBlocks());
        assertEquals(3, config.advanced().allowedTeleportCauses().size());
        assertEquals("data.db", config.advanced().databaseFile());

        String updatedYaml = """
                config-version: "2.0.0"
                worlds:
                  - "survival"
                  - "resource"
                rtp:
                  command: "[CONSOLE] cmi rt %player% %world%"
                feedback:
                  chat-enabled: true
                advanced:
                  database-file: "custom.db"
                """;
        Files.writeString(configPath, updatedYaml, StandardCharsets.UTF_8);

        PluginConfig reloaded = manager.load();
        assertEquals(List.of("survival", "resource"), reloaded.worlds());
        assertTrue(reloaded.isTargetWorld("SURVIVAL"));
        assertFalse(reloaded.isTargetWorld("world_nether"));
        assertEquals("[CONSOLE] cmi rt %player% %world%", reloaded.rtp().command());
        assertEquals(List.of("[CONSOLE] spawnpoint %player% %x% %y% %z%"), reloaded.respawn().commands());
        assertTrue(reloaded.feedback().chatEnabled());
        assertEquals("custom.db", reloaded.advanced().databaseFile());
    }

    private ConfigManager createManager(Logger logger) {
        File folder = tempDir.toFile();
        return new ConfigManager(
                folder,
                () -> ConfigManagerTest.class.getClassLoader().getResourceAsStream("config.yml"),
                logger);
    }
}
