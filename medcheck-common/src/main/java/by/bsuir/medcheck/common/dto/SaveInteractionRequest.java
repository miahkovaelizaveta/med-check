package by.bsuir.medcheck.common.dto;

import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.common.model.SeverityLevel;

import java.io.Serializable;
import java.util.List;

public record SaveInteractionRequest(
        Long id,
        Long substanceAId,
        Long substanceBId,
        SeverityLevel severity,
        String description,
        String recommendation,
        EntityStatus status,
        List<Long> sourceIds
) implements Serializable {
}