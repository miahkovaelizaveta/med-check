package by.bsuir.medcheck.common.dto;

import by.bsuir.medcheck.common.model.EntityStatus;

import java.io.Serializable;
import java.util.List;

public record DrugDto(
        Long id,
        String brandName,
        String dosageForm,
        String strength,
        String description,
        EntityStatus status,
        List<DrugSubstanceDto> substances
) implements Serializable {
}