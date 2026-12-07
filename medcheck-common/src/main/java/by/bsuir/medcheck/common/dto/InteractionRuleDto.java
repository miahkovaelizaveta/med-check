package by.bsuir.medcheck.common.dto;

import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.common.model.SeverityLevel;

import java.io.Serializable;
import java.util.List;

public record InteractionRuleDto(
        Long id,
        Long substanceAId,
        String substanceAName,
        Long substanceBId,
        String substanceBName,
        SeverityLevel severity,
        String description,
        String recommendation,
        EntityStatus status,
        List<InteractionSourceDto> sources
) implements Serializable {
}