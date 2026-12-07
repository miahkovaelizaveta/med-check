package by.bsuir.medcheck.common.dto;

import java.io.Serializable;
import java.time.Instant;

public record UserMedicationDto(
        Long id,
        DrugDto drug,
        String dosageText,
        String instructionsText,
        Instant addedAt
) implements Serializable {
}