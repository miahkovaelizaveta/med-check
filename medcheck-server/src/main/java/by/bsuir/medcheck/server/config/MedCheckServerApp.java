package by.bsuir.medcheck.server.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MedCheckServerApp {

    private static final Logger log = LoggerFactory.getLogger(MedCheckServerApp.class);

    public static void main(String[] args) {
        log.info("Starting MedCheck Server...");

        // 1. Загружаем конфигурацию (тут сработает вся магия приоритетов)
        ServerConfig config;
        try {
            config = ServerConfigLoader.load(args);
        } catch (Exception e) {
            log.error("Failed to load configuration. Server cannot start.", e);
            System.exit(1);
            return;
        }

        // 2. Выводим загруженные настройки в лог (без пароля!)
        log.info("--- Configuration loaded ---");
        log.info("Host: {}", config.getHost());
        log.info("Port: {}", config.getPort());
        log.info("Thread Pool Size: {}", config.getThreadPoolSize());
        log.info("Socket Timeout: {} ms", config.getSocketTimeoutMs());
        log.info("Max Frame Size: {} bytes", config.getMaxFrameSizeBytes());
        log.info("Catalog Version: {}", config.getCatalogVersion());
        log.info("DB URL: {}", config.getDbUrl());
        log.info("DB Username: {}", config.getDbUsername());
        log.info("DB Password: {}", config.getDbPassword().isEmpty() ? "<empty>" : "********");
        log.info("DB Pool Size: {}", config.getDbPoolSize());
        log.info("Hibernate Show SQL: {}", config.isHibernateShowSql());
        log.info("Hibernate DDL Auto: {}", config.getHibernateHbm2ddlAuto());
        log.info("----------------------------");

        // 3. Запускаем простой TCP-сервер, чтобы проверить, что порт слушается
        ExecutorService executor = Executors.newFixedThreadPool(config.getThreadPoolSize());

        try (ServerSocket serverSocket = new ServerSocket(config.getPort())) {
            log.info("Server started successfully on {}:{}", config.getHost(), config.getPort());
            log.info("Waiting for connections... (Press Ctrl+C to stop)");

            // Бесконечный цикл принятия подключений
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    log.info("New client connected from: {}", clientSocket.getRemoteSocketAddress());

                    // Пока просто закрываем сокет, так как реальной логики еще нет
                    // В будущем здесь будет обработка запросов через protocol
                    executor.submit(() -> {
                        try {
                            clientSocket.close();
                        } catch (IOException e) {
                            log.warn("Error closing client socket", e);
                        }
                    });
                } catch (IOException e) {
                    log.error("Error accepting client connection", e);
                }
            }
        } catch (IOException e) {
            log.error("Failed to start server on port {}. Is the port already in use?", config.getPort(), e);
            System.exit(1);
        } finally {
            executor.shutdown();
        }
    }
}