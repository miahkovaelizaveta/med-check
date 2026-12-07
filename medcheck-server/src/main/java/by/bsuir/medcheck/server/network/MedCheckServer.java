package by.bsuir.medcheck.server.network;

import by.bsuir.medcheck.server.config.ServerConfig;
import by.bsuir.medcheck.server.handler.RequestDispatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class MedCheckServer implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(MedCheckServer.class);

    private final ServerConfig config;
    private final RequestDispatcher dispatcher;
    private final ExecutorService executorService;
    private final Set<ClientConnectionHandler> activeConnections = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean running = new AtomicBoolean(false);

    private volatile ServerSocket serverSocket;

    public MedCheckServer(ServerConfig config, RequestDispatcher dispatcher) {
        this.config = Objects.requireNonNull(config);
        this.dispatcher = Objects.requireNonNull(dispatcher);
        this.executorService = Executors.newFixedThreadPool(
                config.getThreadPoolSize(),
                new NamedThreadFactory("medcheck-worker")
        );
    }

    public void start() throws IOException {
        if (!running.compareAndSet(false, true)) {
            throw new IllegalStateException("Server is already running");
        }

        InetAddress bindAddress = InetAddress.getByName(config.getHost());
        serverSocket = new ServerSocket(config.getPort(), 50, bindAddress);
        log.info("MedCheck TCP server listening on {}:{} (workers={}, catalogVersion={})",
                config.getHost(), serverSocket.getLocalPort(),
                config.getThreadPoolSize(), config.getCatalogVersion());

        try {
            while (running.get()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    ClientConnectionHandler handler = new ClientConnectionHandler(
                            clientSocket,
                            config.getSocketTimeoutMs(),
                            config.getMaxFrameSizeBytes(),
                            dispatcher,
                            running::get,
                            activeConnections::remove
                    );
                    activeConnections.add(handler);
                    executorService.submit(handler);
                } catch (SocketException e) {
                    if (!running.get()) {
                        log.info("ServerSocket closed, stopping accept loop");
                        break;
                    }
                    log.warn("Socket error while accepting client connection: {}", e.getMessage());
                } catch (IOException e) {
                    if (running.get()) {
                        log.error("Failed to accept or initialize client connection", e);
                    }
                }
            }
        } finally {
            stop();
        }
    }

    public void startInBackground() throws IOException {
        if (!running.compareAndSet(false, true)) {
            throw new IllegalStateException("Server is already running");
        }
        InetAddress bindAddress = InetAddress.getByName(config.getHost());
        serverSocket = new ServerSocket(config.getPort(), 50, bindAddress);
        log.info("MedCheck TCP server (background) listening on {}:{}", config.getHost(), serverSocket.getLocalPort());

        Thread acceptThread = new Thread(() -> {
            try {
                while (running.get()) {
                    try {
                        Socket clientSocket = serverSocket.accept();
                        ClientConnectionHandler handler = new ClientConnectionHandler(
                                clientSocket,
                                config.getSocketTimeoutMs(),
                                config.getMaxFrameSizeBytes(),
                                dispatcher,
                                running::get,
                                activeConnections::remove
                        );
                        activeConnections.add(handler);
                        executorService.submit(handler);
                    } catch (SocketException e) {
                        if (!running.get()) {
                            break;
                        }
                        log.warn("Socket error while accepting client connection: {}", e.getMessage());
                    } catch (IOException e) {
                        if (running.get()) {
                            log.error("Failed to accept client connection", e);
                        }
                    }
                }
            } finally {
                stop();
            }
        }, "medcheck-acceptor");
        acceptThread.start();
    }

    public int getBoundPort() {
        return serverSocket != null ? serverSocket.getLocalPort() : -1;
    }

    public boolean isRunning() {
        return running.get();
    }

    public void stop() {
        boolean wasRunning = running.getAndSet(false);
        if (!wasRunning && serverSocket == null) {
            return;
        }
        log.info("Shutting down MedCheck TCP server...");

        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                log.warn("Error closing ServerSocket: {}", e.getMessage());
            }
        }

        for (ClientConnectionHandler connection : activeConnections) {
            connection.close();
        }
        activeConnections.clear();

        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("MedCheck TCP server stopped");
    }

    @Override
    public void close() {
        stop();
    }
}