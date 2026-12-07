package by.bsuir.medcheck.common.dto;

import by.bsuir.medcheck.common.model.CheckStatus;
import by.bsuir.medcheck.common.model.SeverityLevel;

import java.io.Serializable;
import java.time.Instant;

public record CheckSummaryDto(
        Long checkId,
        Long newDrugId,
        String newDrugName,
        Instant checkedAt,
        String catalogVersion,
        CheckStatus status,
        int findingsCount,
        SeverityLevel highestSeverity,
        boolean hasDuplicates
) implements Serializable {
}