package by.bsuir.medcheck.server.config;

import by.bsuir.medcheck.common.exception.ConfigurationException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public final class ServerConfigLoader {

    private static final String DEFAULT_EXTERNAL_CONFIG = "config/server.properties";
    private static final String DEFAULT_CLASSPATH_CONFIG = "/server.properties";

    private ServerConfigLoader() {
    }

    public static ServerConfig load(String[] args) {
        return load(args, System.getenv());
    }

    public static ServerConfig load(String[] args, Map<String, String> env) {
        Map<String, String> cliMap = parseCliArgs(args);
        String configPath = resolveConfigPath(cliMap, env);

        Properties fileProps = loadProperties(configPath);
        Map<String, String> merged = new HashMap<>();

        fileProps.stringPropertyNames()
                .forEach(key -> merged.put(key, fileProps.getProperty(key).trim()));

        applyEnvOverrides(merged, env);
        merged.putAll(cliMap);

        return buildConfig(merged);
    }

    private static String resolveConfigPath(Map<String, String> cliMap, Map<String, String> env) {
        if (cliMap.containsKey("config")) {
            return cliMap.get("config");
        }
        String envPath = env.get("MEDCHECK_CONFIG_FILE");
        if (envPath != null && !envPath.isBlank()) {
            return envPath.trim();
        }
        Path defaultExternal = Path.of(DEFAULT_EXTERNAL_CONFIG);
        return Files.exists(defaultExternal) ? defaultExternal.toString() : null;
    }

    private static Properties loadProperties(String externalPath) {
        Properties props = new Properties();
        try (InputStream cpStream = ServerConfigLoader.class.getResourceAsStream(DEFAULT_CLASSPATH_CONFIG)) {
            if (cpStream != null) {
                props.load(new InputStreamReader(cpStream, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new ConfigurationException("Failed to read classpath server.properties", e);
        }

        if (externalPath != null && !externalPath.isBlank()) {
            Path path = Path.of(externalPath);
            if (!Files.exists(path) || !Files.isRegularFile(path)) {
                throw new ConfigurationException("External config file not found: " + externalPath);
            }
            try (InputStream fsStream = Files.newInputStream(path)) {
                props.load(new InputStreamReader(fsStream, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new ConfigurationException("Failed to read external config file: " + externalPath, e);
            }
        }
        return props;
    }

    private static Map<String, String> parseCliArgs(String[] args) {
        Map<String, String> result = new HashMap<>();
        if (args == null) {
            return result;
        }
        for (String arg : args) {
            if (arg == null || !arg.startsWith("--")) {
                continue;
            }
            int eqIndex = arg.indexOf('=');
            if (eqIndex <= 2 || eqIndex == arg.length() - 1) {
                throw new ConfigurationException("Invalid CLI argument format (expected --key=value): " + arg);
            }
            String key = arg.substring(2, eqIndex).trim();
            String value = arg.substring(eqIndex + 1).trim();
            result.put(key, value);
        }
        return result;
    }

    private static void applyEnvOverrides(Map<String, String> target, Map<String, String> env) {
        if (env == null || env.isEmpty()) {
            return;
        }
        Map<String, String> envMapping = Map.ofEntries(
                Map.entry("MEDCHECK_SERVER_HOST", "server.host"),
                Map.entry("MEDCHECK_SERVER_PORT", "server.port"),
                Map.entry("MEDCHECK_SERVER_THREAD_POOL_SIZE", "server.threadPoolSize"),
                Map.entry("MEDCHECK_SERVER_SOCKET_TIMEOUT_MS", "server.socketTimeoutMs"),
                Map.entry("MEDCHECK_SERVER_MAX_FRAME_SIZE_BYTES", "server.maxFrameSizeBytes"),
                Map.entry("MEDCHECK_CATALOG_VERSION", "server.catalogVersion"),
                Map.entry("MEDCHECK_DB_URL", "db.url"),
                Map.entry("MEDCHECK_DB_USERNAME", "db.username"),
                Map.entry("MEDCHECK_DB_PASSWORD", "db.password"),
                Map.entry("MEDCHECK_DB_POOL_SIZE", "db.poolSize"),
                Map.entry("MEDCHECK_HIBERNATE_SHOW_SQL", "hibernate.showSql"),
                Map.entry("MEDCHECK_HIBERNATE_HBM2DDL_AUTO", "hibernate.hbm2ddlAuto")
        );

        envMapping.forEach((envKey, propKey) -> {
            String value = env.get(envKey);
            if (value != null) {
                target.put(propKey, value.trim());
            }
        });
    }

    private static ServerConfig buildConfig(Map<String, String> values) {
        ServerConfig.Builder builder = ServerConfig.builder();

        if (values.containsKey("server.host")) {
            builder.host(values.get("server.host"));
        }
        if (values.containsKey("server.port")) {
            builder.port(parseInt(values, "server.port"));
        }
        if (values.containsKey("server.threadPoolSize")) {
            builder.threadPoolSize(parseInt(values, "server.threadPoolSize"));
        }
        if (values.containsKey("server.socketTimeoutMs")) {
            builder.socketTimeoutMs(parseInt(values, "server.socketTimeoutMs"));
        }
        if (values.containsKey("server.maxFrameSizeBytes")) {
            builder.maxFrameSizeBytes(parseInt(values, "server.maxFrameSizeBytes"));
        }
        if (values.containsKey("server.catalogVersion")) {
            builder.catalogVersion(values.get("server.catalogVersion"));
        }
        if (values.containsKey("db.url")) {
            builder.dbUrl(values.get("db.url"));
        }
        if (values.containsKey("db.username")) {
            builder.dbUsername(values.get("db.username"));
        }
        if (values.containsKey("db.password")) {
            builder.dbPassword(values.get("db.password"));
        }
        if (values.containsKey("db.poolSize")) {
            builder.dbPoolSize(parseInt(values, "db.poolSize"));
        }
        if (values.containsKey("hibernate.showSql")) {
            builder.hibernateShowSql(Boolean.parseBoolean(values.get("hibernate.showSql")));
        }
        if (values.containsKey("hibernate.hbm2ddlAuto")) {
            builder.hibernateHbm2ddlAuto(values.get("hibernate.hbm2ddlAuto"));
        }

        return builder.build();
    }

    private static int parseInt(Map<String, String> values, String key) {
        String raw = values.get(key);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new ConfigurationException("Invalid integer value for " + key + ": " + raw, e);
        }
    }
}