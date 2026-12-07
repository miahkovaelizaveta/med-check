package by.bsuir.medcheck.common.dto;

import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.SeverityLevel;

import java.io.Serializable;

public record CheckResultItemDto(
        AnalysisResultType resultType,
        SeverityLevel severity,
        Long relatedDrugId,
        String relatedDrugName,
        String substances,
        String description,
        String recommendation,
        String source
) implements Serializable {
}