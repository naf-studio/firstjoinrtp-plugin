package com.naipret.firstjoinrtp.metrics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link MetricsManager} build property parsing and disabled telemetry handling.
 */
class MetricsManagerTest {

    @Test
    void parsesValidAndInvalidPluginIds() {
        assertEquals(12345, MetricsManager.loadPluginId(streamOf("bstats.plugin.id=12345\n")));
        assertEquals(0, MetricsManager.loadPluginId(streamOf("bstats.plugin.id=0\n")));
        assertEquals(0, MetricsManager.loadPluginId(streamOf("bstats.plugin.id=-5\n")));
        assertEquals(0, MetricsManager.loadPluginId(streamOf("bstats.plugin.id=invalid\n")));
        assertEquals(0, MetricsManager.loadPluginId(streamOf("bstats.plugin.id=\n")));
        assertEquals(0, MetricsManager.loadPluginId(streamOf("")));
        assertEquals(0, MetricsManager.loadPluginId(null));
    }

    @Test
    void bundledBuildPropertiesIsFiltered() throws Exception {
        try (InputStream stream = MetricsManagerTest.class.getClassLoader()
                .getResourceAsStream(MetricsManager.BUILD_PROPERTIES_RESOURCE)) {
            assertNotNull(stream);
            String content = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            assertFalse(content.contains("${bstats.plugin.id}"));
            int parsed = MetricsManager.loadPluginId(streamOf(content));
            assertTrue(parsed >= 0);
        }
    }

    @Test
    void skipsInitializationWhenPluginIdIsZero() {
        JavaPlugin plugin = mock(JavaPlugin.class);
        MetricsManager manager = new MetricsManager(plugin, 0);

        manager.start();
        manager.shutdown();

        verifyNoInteractions(plugin);
    }

    private static InputStream streamOf(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
