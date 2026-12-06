package by.bsuir.medcheck.common.dto;

import by.bsuir.medcheck.common.exception.ErrorCode;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class ErrorResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ErrorCode code;
    private final String message;
    private final List<String> details;
    private final Instant timestamp;

    @JsonCreator
    public ErrorResponse(
            @JsonProperty("code") ErrorCode code,
            @JsonProperty("message") String message,
            @JsonProperty("details") List<String> details,
            @JsonProperty("timestamp") Instant timestamp) {
        this.code = Objects.requireNonNull(code, "code must not be null");
        this.message = message != null ? message : "";
        this.details = details != null ? List.copyOf(details) : List.of();
        this.timestamp = timestamp != null ? timestamp : Instant.now();
    }

    public static ErrorResponse of(ErrorCode code, String message) {
        return new ErrorResponse(code, message, List.of(), Instant.now());
    }

    public static ErrorResponse of(ErrorCode code, String message, List<String> details) {
        return new ErrorResponse(code, message, details, Instant.now());
    }

    public ErrorCode getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public List<String> getDetails() {
        return details;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}