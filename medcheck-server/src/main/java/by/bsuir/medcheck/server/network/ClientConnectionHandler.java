package by.bsuir.medcheck.server.network;

import by.bsuir.medcheck.common.dto.ErrorResponse;
import by.bsuir.medcheck.common.exception.ErrorCode;
import by.bsuir.medcheck.common.exception.ProtocolException;
import by.bsuir.medcheck.common.protocol.FramedSocketChannel;
import by.bsuir.medcheck.common.protocol.ProtocolRequest;
import by.bsuir.medcheck.common.protocol.ProtocolResponse;
import by.bsuir.medcheck.server.handler.RequestDispatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class ClientConnectionHandler implements Runnable, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(ClientConnectionHandler.class);

    private final FramedSocketChannel channel;
    private final RequestDispatcher dispatcher;
    private final BooleanSupplier serverRunning;
    private final Consumer<ClientConnectionHandler> onCloseCallback;

    public ClientConnectionHandler(
            Socket socket,
            int socketTimeoutMs,
            int maxFrameSizeBytes,
            RequestDispatcher dispatcher,
            BooleanSupplier serverRunning,
            Consumer<ClientConnectionHandler> onCloseCallback) throws IOException {
        this.channel = new FramedSocketChannel(socket, socketTimeoutMs, maxFrameSizeBytes);
        this.dispatcher = Objects.requireNonNull(dispatcher);
        this.serverRunning = Objects.requireNonNull(serverRunning);
        this.onCloseCallback = Objects.requireNonNull(onCloseCallback);
    }

    @Override
    public void run() {
        String remote = channel.getRemoteAddress();
        log.info("Client connected: {}", remote);
        try {
            while (serverRunning.getAsBoolean() && !channel.isClosed()) {
                try {
                    ProtocolRequest request = channel.receive(ProtocolRequest.class);
                    ProtocolResponse<Object> response = dispatcher.dispatch(request);
                    channel.send(response);
                } catch (ProtocolException e) {
                    log.warn("Protocol violation from {}: {}", remote, e.getMessage());
                    sendProtocolErrorSafely(e.getMessage());
                    break;
                } catch (SocketTimeoutException e) {
                    log.debug("Socket read timeout for client {}, closing idle connection", remote);
                    break;
                } catch (EOFException e) {
                    log.info("Client disconnected gracefully: {}", remote);
                    break;
                } catch (SocketException e) {
                    if (serverRunning.getAsBoolean()) {
                        log.info("Client connection reset ({}): {}", remote, e.getMessage());
                    }
                    break;
                }
            }
        } catch (IOException e) {
            if (serverRunning.getAsBoolean()) {
                log.warn("I/O error on connection {}: {}", remote, e.getMessage());
            }
        } catch (Throwable t) {
            log.error("Unexpected fatal error on connection {}", remote, t);
        } finally {
            close();
            onCloseCallback.accept(this);
            log.info("Connection resources released for {}", remote);
        }
    }

    private void sendProtocolErrorSafely(String message) {
        try {
            if (!channel.isClosed()) {
                channel.send(ProtocolResponse.fail(
                        "unknown",
                        ErrorResponse.of(ErrorCode.PROTOCOL_ERROR, message)
                ));
            }
        } catch (IOException ignored) {
        }
    }

    @Override
    public void close() {
        try {
            channel.close();
        } catch (IOException e) {
            log.debug("Error closing client channel {}: {}", channel.getRemoteAddress(), e.getMessage());
        }
    }
}