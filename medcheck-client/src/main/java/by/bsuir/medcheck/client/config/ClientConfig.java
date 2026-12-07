package by.bsuir.medcheck.client.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class ClientConfig {

    private volatile String host;
    private volatile int port;
    private final int connectTimeoutMs;
    private final int socketTimeoutMs;
    private final int reconnectDelayMs;

    public ClientConfig(String host, int port, int connectTimeoutMs, int socketTimeoutMs, int reconnectDelayMs) {
        this.host = host;
        this.port = port;
        this.connectTimeoutMs = connectTimeoutMs;
        this.socketTimeoutMs = socketTimeoutMs;
        this.reconnectDelayMs = reconnectDelayMs;
    }

    public static ClientConfig load() {
        Properties props = new Properties();
        try (InputStream in = ClientConfig.class.getResourceAsStream("/client.properties")) {
            if (in != null) {
                props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException ignored) {
        }

        Path external = Path.of("config/client.properties");
        if (Files.exists(external)) {
            try (InputStream in = Files.newInputStream(external)) {
                props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (IOException ignored) {
            }
        }

        String host = System.getProperty("medcheck.server.host", props.getProperty("server.host", "127.0.0.1")).trim();
        int port = Integer.parseInt(System.getProperty("medcheck.server.port", props.getProperty("server.port", "9090")).trim());
        int connectTimeout = Integer.parseInt(props.getProperty("network.connectTimeoutMs", "5000").trim());
        int socketTimeout = Integer.parseInt(props.getProperty("network.socketTimeoutMs", "30000").trim());
        int reconnectDelay = Integer.parseInt(props.getProperty("network.reconnectDelayMs", "500").trim());

        return new ClientConfig(host, port, connectTimeout, socketTimeout, reconnectDelay);
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public int getSocketTimeoutMs() {
        return socketTimeoutMs;
    }

    public int getReconnectDelayMs() {
        return reconnectDelayMs;
    }
}