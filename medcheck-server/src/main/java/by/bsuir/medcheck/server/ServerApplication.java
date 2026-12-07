package by.bsuir.medcheck.server;

import by.bsuir.medcheck.server.config.ServerConfig;
import by.bsuir.medcheck.server.config.ServerConfigLoader;
import by.bsuir.medcheck.server.network.MedCheckServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ServerApplication {

    private static final Logger log = LoggerFactory.getLogger(ServerApplication.class);

    private ServerApplication() {
    }

    public static void main(String[] args) {
        ServerConfig config = ServerConfigLoader.load(args);
        try (ServerContext context = new ServerContext(config);
             MedCheckServer server = new MedCheckServer(config, context.getRequestDispatcher())) {

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                log.info("Shutdown signal received");
                server.stop();
                context.close();
            }, "medcheck-shutdown"));

            server.start();
        } catch (Exception e) {
            log.error("MedCheck server terminated with error: {}", e.getMessage(), e);
            System.exit(1);
        }
    }
}