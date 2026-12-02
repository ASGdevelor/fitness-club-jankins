
package test;

import config.ApplicationConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldLoadDevConfiguration() {
        ApplicationConfig config =
                ApplicationConfig.load("config/dev.properties");

        assertEquals("dev", config.getEnvironment());
        assertEquals(3, config.getMaxTrainingParticipants());
        assertEquals(2, config.getMaxActiveBookingsPerClient());
    }

    @Test
    void shouldLoadTestConfiguration() {
        ApplicationConfig config =
                ApplicationConfig.load("config/test.properties");

        assertEquals("test", config.getEnvironment());
        assertEquals(5, config.getMaxTrainingParticipants());
        assertEquals(3, config.getMaxActiveBookingsPerClient());
    }

    @Test
    void shouldRejectMissingFile() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(
                        "config/missing.properties")
        );
    }

    @Test
    void shouldRejectNegativeLimit() throws Exception {
        Path file = tempDir.resolve("invalid.properties");

        Files.writeString(file,
                "app.environment=test\n" +
                        "max.training.participants=-5\n" +
                        "max.active.bookings.per.client=3\n");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(file.toString())
        );

        assertTrue(exception.getMessage().contains("от 1 до 1000"));
    }

    @Test
    void shouldRejectUnsupportedEnvironment() throws Exception {
        Path file = tempDir.resolve("unsupported.properties");

        Files.writeString(file,
                "app.environment=production\n" +
                        "max.training.participants=5\n" +
                        "max.active.bookings.per.client=3\n");

        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.load(file.toString())
        );
    }
}
