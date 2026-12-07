package by.bsuir.medcheck.server.config;

import by.bsuir.medcheck.common.exception.ConfigurationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerConfigLoaderTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldApplyPriorityCliOverEnvOverExternalFile() throws Exception {
        Path externalConfig = tempDir.resolve("custom.properties");
        Files.writeString(
                externalConfig,
                """
                server.port=9100
                server.threadPoolSize=8
                db.url=jdbc:postgresql://localhost:5432/from_file
                db.username=file_user
                db.password=file_pass
                """,
                StandardCharsets.UTF_8
        );

        Map<String, String> env = Map.of(
                "MEDCHECK_CONFIG_FILE", externalConfig.toString(),
                "MEDCHECK_SERVER_PORT", "9200",
                "MEDCHECK_DB_PASSWORD", "env_pass"
        );
        String[] cli = {"--server.port=9300"};

        ServerConfig config = ServerConfigLoader.load(cli, env);

        assertEquals(9300, config.getPort()); // CLI wins
        assertEquals("env_pass", config.getDbPassword()); // ENV overrides file
        assertEquals("file_user", config.getDbUsername()); // File overrides classpath
        assertEquals(8, config.getThreadPoolSize());
    }

    @Test
    void shouldRejectInvalidPort() {
        String[] cli = {"--server.port=70000"};
        assertThrows(ConfigurationException.class, () -> ServerConfigLoader.load(cli, Map.of()));
    }
}