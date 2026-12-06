package by.bsuir.medcheck.common.protocol;

import by.bsuir.medcheck.common.dto.ErrorResponse;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

public final class ProtocolResponse<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String requestId;
    private final boolean success;
    private final T data;
    private final ErrorResponse error;
    private final Instant timestamp;

    @JsonCreator
    public ProtocolResponse(
            @JsonProperty("requestId") String requestId,
            @JsonProperty("success") boolean success,
            @JsonProperty("data") T data,
            @JsonProperty("error") ErrorResponse error,
            @JsonProperty("timestamp") Instant timestamp) {
        this.requestId = Objects.requireNonNull(requestId, "requestId must not be null");
        this.success = success;
        this.data = data;
        this.error = error;
        this.timestamp = timestamp != null ? timestamp : Instant.now();
    }

    public static <T> ProtocolResponse<T> ok(String requestId, T data) {
        return new Builder<T>(requestId)
                .success(true)
                .data(data)
                .build();
    }

    public static <T> ProtocolResponse<T> fail(String requestId, ErrorResponse error) {
        return new Builder<T>(requestId)
                .success(false)
                .error(Objects.requireNonNull(error, "error must not be null"))
                .build();
    }

    public String getRequestId() {
        return requestId;
    }

    public boolean isSuccess() {
        return success;
    }

    public T getData() {
        return data;
    }

    public ErrorResponse getError() {
        return error;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public static <T> Builder<T> builder(String requestId) {
        return new Builder<>(requestId);
    }

    public static final class Builder<T> {
        private final String requestId;
        private boolean success;
        private T data;
        private ErrorResponse error;
        private Instant timestamp = Instant.now();

        private Builder(String requestId) {
            this.requestId = Objects.requireNonNull(requestId, "requestId must not be null");
        }

        public Builder<T> success(boolean success) {
            this.success = success;
            return this;
        }

        public Builder<T> data(T data) {
            this.data = data;
            return this;
        }

        public Builder<T> error(ErrorResponse error) {
            this.error = error;
            return this;
        }

        public Builder<T> timestamp(Instant timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public ProtocolResponse<T> build() {
            return new ProtocolResponse<>(requestId, success, data, error, timestamp);
        }
    }
}