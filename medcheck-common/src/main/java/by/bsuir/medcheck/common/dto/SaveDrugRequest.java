package by.bsuir.medcheck.common.dto;

import by.bsuir.medcheck.common.model.EntityStatus;

import java.io.Serializable;
import java.util.List;

public record SaveDrugRequest(
        Long id,
        String brandName,
        String dosageForm,
        String strength,
        String description,
        EntityStatus status,
        List<DrugSubstanceInputDto> substances
) implements Serializable {
}