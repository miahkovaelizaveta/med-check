package by.bsuir.medcheck.common.protocol;

import by.bsuir.medcheck.common.dto.PingResponse;
import by.bsuir.medcheck.common.exception.ProtocolException;
import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class FramedSocketChannelTest {

    @Test
    void shouldFrameWith4ByteBigEndianLengthAndUtf8Json() throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            CompletableFuture<byte[]> rawServerFrame = CompletableFuture.supplyAsync(() -> {
                try (Socket accepted = server.accept();
                     DataInputStream in = new DataInputStream(accepted.getInputStream())) {
                    int length = in.readInt(); // 4-byte big-endian
                    byte[] payload = new byte[length];
                    in.readFully(payload);
                    return payload;
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });

            try (Socket clientSocket = new Socket(InetAddress.getLoopbackAddress(), server.getLocalPort());
                 FramedSocketChannel channel = new FramedSocketChannel(clientSocket, 5000)) {
                ProtocolRequest request = ProtocolRequest.builder(CommandType.PING)
                        .requestId("ping-1")
                        .build();
                channel.send(request);
            }

            byte[] received = rawServerFrame.get(5, TimeUnit.SECONDS);
            String json = new String(received, StandardCharsets.UTF_8);
            assertTrue(json.contains("\"command\":\"PING\""));
            assertTrue(json.contains("\"requestId\":\"ping-1\""));
        }
    }

    @Test
    void shouldReceiveTypedProtocolResponseOverTcp() throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            CompletableFuture<Void> serverTask = CompletableFuture.runAsync(() -> {
                try (Socket accepted = server.accept();
                     FramedSocketChannel serverChannel = new FramedSocketChannel(accepted, 5000)) {
                    ProtocolRequest req = serverChannel.receive(ProtocolRequest.class);
                    ProtocolResponse<PingResponse> resp = ProtocolResponse.ok(
                            req.getRequestId(),
                            new PingResponse("OK", "v1.0-edu-test", Instant.now())
                    );
                    serverChannel.send(resp);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });

            try (Socket clientSocket = new Socket(InetAddress.getLoopbackAddress(), server.getLocalPort());
                 FramedSocketChannel clientChannel = new FramedSocketChannel(clientSocket, 5000)) {
                clientChannel.send(ProtocolRequest.builder(CommandType.PING).requestId("p-42").build());
                ProtocolResponse<PingResponse> response = clientChannel.receiveTypedResponse(PingResponse.class);

                assertTrue(response.isSuccess());
                assertEquals("p-42", response.getRequestId());
                assertEquals("OK", response.getData().status());
                assertEquals("v1.0-edu-test", response.getData().catalogVersion());
            }

            serverTask.get(5, TimeUnit.SECONDS);
        }
    }

    @Test
    void shouldRejectOversizedIncomingFrame() throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            CompletableFuture<Void> serverTask = CompletableFuture.runAsync(() -> {
                try (Socket accepted = server.accept();
                     DataOutputStream out = new DataOutputStream(accepted.getOutputStream())) {
                    out.writeInt(5_000_000); // > 1024 limit below
                    out.flush();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });

            try (Socket clientSocket = new Socket(InetAddress.getLoopbackAddress(), server.getLocalPort());
                 FramedSocketChannel clientChannel = new FramedSocketChannel(clientSocket, 5000, 1024)) {
                assertThrows(ProtocolException.class, () -> clientChannel.receive(ProtocolRequest.class));
            }

            serverTask.get(5, TimeUnit.SECONDS);
        }
    }

    @Test
    void shouldThrowEofExceptionWhenPeerClosesConnection() throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            CompletableFuture<Void> serverTask = CompletableFuture.runAsync(() -> {
                try (Socket accepted = server.accept()) {
                    accepted.close();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });

            try (Socket clientSocket = new Socket(InetAddress.getLoopbackAddress(), server.getLocalPort());
                 FramedSocketChannel clientChannel = new FramedSocketChannel(clientSocket, 5000)) {
                assertThrows(EOFException.class, () -> clientChannel.receive(ProtocolRequest.class));
            }

            serverTask.get(5, TimeUnit.SECONDS);
        }
    }
}