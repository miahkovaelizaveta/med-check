package by.bsuir.medcheck.common.protocol;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class ProtocolRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String requestId;
    private final CommandType command;
    private final String authToken;
    private final JsonNode payload;
    private final Instant timestamp;

    @JsonCreator
    public ProtocolRequest(
            @JsonProperty("requestId") String requestId,
            @JsonProperty("command") CommandType command,
            @JsonProperty("authToken") String authToken,
            @JsonProperty("payload") JsonNode payload,
            @JsonProperty("timestamp") Instant timestamp) {
        this.requestId = (requestId == null || requestId.isBlank())
                ? UUID.randomUUID().toString()
                : requestId;
        this.command = Objects.requireNonNull(command, "command must not be null");
        this.authToken = authToken;
        this.payload = payload;
        this.timestamp = timestamp != null ? timestamp : Instant.now();
    }

    public String getRequestId() {
        return requestId;
    }

    public CommandType getCommand() {
        return command;
    }

    public String getAuthToken() {
        return authToken;
    }

    public JsonNode getPayload() {
        return payload;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public <T> T payloadAs(Class<T> type) {
        return JsonCodec.treeToValue(payload, type);
    }

    public static Builder builder(CommandType command) {
        return new Builder(command);
    }

    public static final class Builder {
        private String requestId = UUID.randomUUID().toString();
        private final CommandType command;
        private String authToken;
        private JsonNode payload;
        private Instant timestamp = Instant.now();

        private Builder(CommandType command) {
            this.command = Objects.requireNonNull(command, "command must not be null");
        }

        public Builder requestId(String requestId) {
            this.requestId = requestId;
            return this;
        }

        public Builder authToken(String authToken) {
            this.authToken = authToken;
            return this;
        }

        public Builder payload(Object payloadObject) {
            this.payload = JsonCodec.toJsonNode(payloadObject);
            return this;
        }

        public Builder payloadNode(JsonNode payloadNode) {
            this.payload = payloadNode;
            return this;
        }

        public Builder timestamp(Instant timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public ProtocolRequest build() {
            return new ProtocolRequest(requestId, command, authToken, payload, timestamp);
        }
    }
}