package by.bsuir.medcheck.common.dto;

import java.io.Serializable;
import java.util.List;

public record MedicationFindingGroupDto(
        Long drugId,
        String drugName,
        List<CheckResultItemDto> findings
) implements Serializable {
}