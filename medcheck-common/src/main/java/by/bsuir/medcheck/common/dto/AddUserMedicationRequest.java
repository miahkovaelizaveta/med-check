package by.bsuir.medcheck.common.dto;

import java.io.Serializable;

public record AddUserMedicationRequest(
        Long drugId,
        String dosageText,
        String instructionsText
) implements Serializable {
}