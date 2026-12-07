package by.bsuir.medcheck.common.dto;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;

public record InteractionSourceDto(
        Long id,
        String name,
        String referenceUrl,
        LocalDate publicationDate,
        Instant accessedAt,
        String version
) implements Serializable {
}