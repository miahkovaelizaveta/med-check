package by.bsuir.medcheck.common.dto;

import java.io.Serializable;
import java.time.LocalDate;

public record SaveSourceRequest(
        Long id,
        String name,
        String referenceUrl,
        LocalDate publicationDate,
        String version
) implements Serializable {
}