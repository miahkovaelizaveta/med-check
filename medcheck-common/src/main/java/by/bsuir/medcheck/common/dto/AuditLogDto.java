package by.bsuir.medcheck.common.dto;

import java.io.Serializable;
import java.time.Instant;

public record AuditLogDto(
        Long id,
        String actorLogin,
        String action,
        String entityType,
        Long entityId,
        Instant createdAt,
        String details
) implements Serializable {
}