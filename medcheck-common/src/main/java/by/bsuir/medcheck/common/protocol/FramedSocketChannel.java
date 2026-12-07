package by.bsuir.medcheck.common.protocol;

import by.bsuir.medcheck.common.exception.ProtocolException;
import com.fasterxml.jackson.databind.JavaType;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.Objects;

public class FramedSocketChannel implements AutoCloseable {

    public static final int DEFAULT_MAX_FRAME_SIZE_BYTES = 2 * 1024 * 1024;

    private final Socket socket;
    private final DataInputStream input;
    private final DataOutputStream output;
    private final int maxFrameSizeBytes;
    private final Object sendLock = new Object();
    private final Object receiveLock = new Object();

    public FramedSocketChannel(Socket socket, int socketTimeoutMs, int maxFrameSizeBytes) throws IOException {
        this.socket = Objects.requireNonNull(socket, "socket must not be null");
        if (maxFrameSizeBytes <= 0) {
            throw new IllegalArgumentException("maxFrameSizeBytes must be positive");
        }
        this.maxFrameSizeBytes = maxFrameSizeBytes;
        if (socketTimeoutMs >= 0) {
            this.socket.setSoTimeout(socketTimeoutMs);
        }
        this.socket.setTcpNoDelay(true);
        this.input = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        this.output = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
    }

    public FramedSocketChannel(Socket socket, int socketTimeoutMs) throws IOException {
        this(socket, socketTimeoutMs, DEFAULT_MAX_FRAME_SIZE_BYTES);
    }

    public void send(Object message) throws IOException {
        Objects.requireNonNull(message, "message must not be null");
        byte[] payload = JsonCodec.toJsonBytes(message);
        if (payload.length > maxFrameSizeBytes) {
            throw new ProtocolException("Outgoing frame exceeds max size: " + payload.length + " bytes");
        }
        synchronized (sendLock) {
            output.writeInt(payload.length);
            output.write(payload);
            output.flush();
        }
    }

    public <T> T receive(Class<T> type) throws IOException {
        byte[] payload = readFrameBytes();
        return JsonCodec.fromJsonBytes(payload, type);
    }

    public <T> T receive(JavaType javaType) throws IOException {
        byte[] payload = readFrameBytes();
        return JsonCodec.fromJsonBytes(payload, javaType);
    }

    public <T> T receiveResponse(Class<T> dataType) throws IOException {
        byte[] payload = readFrameBytes();
        JavaType responseType = JsonCodec.mapper()
                .getTypeFactory()
                .constructParametricType(ProtocolResponse.class, dataType);
        return JsonCodec.fromJsonBytes(payload, responseType);
    }

    @SuppressWarnings("unchecked")
    public <T> ProtocolResponse<T> receiveTypedResponse(Class<T> dataType) throws IOException {
        return (ProtocolResponse<T>) receiveResponse(dataType);
    }

    private byte[] readFrameBytes() throws IOException {
        synchronized (receiveLock) {
            int length;
            try {
                length = input.readInt();
            } catch (EOFException e) {
                throw e;
            } catch (SocketTimeoutException e) {
                throw e;
            }

            if (length <= 0 || length > maxFrameSizeBytes) {
                throw new ProtocolException("Invalid incoming frame length: " + length);
            }

            byte[] payload = new byte[length];
            input.readFully(payload);
            return payload;
        }
    }

    public String getRemoteAddress() {
        return socket.getRemoteSocketAddress() != null
                ? socket.getRemoteSocketAddress().toString()
                : "unknown";
    }

    public boolean isClosed() {
        return socket.isClosed();
    }

    @Override
    public void close() throws IOException {
        IOException firstError = null;
        try {
            input.close();
        } catch (IOException e) {
            firstError = e;
        }
        try {
            output.close();
        } catch (IOException e) {
            if (firstError == null) {
                firstError = e;
            }
        }
        try {
            if (!socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            if (firstError == null) {
                firstError = e;
            }
        }
        if (firstError != null) {
            throw firstError;
        }
    }
}