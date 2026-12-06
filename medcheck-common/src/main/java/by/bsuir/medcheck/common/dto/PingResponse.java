package by.bsuir.medcheck.common.dto;

import java.io.Serializable;
import java.time.Instant;

public record PingResponse(
        String status,
        String catalogVersion,
        Instant serverTime
) implements Serializable {
}