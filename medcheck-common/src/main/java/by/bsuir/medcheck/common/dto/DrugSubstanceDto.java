package by.bsuir.medcheck.common.dto;

import java.io.Serializable;
import java.math.BigDecimal;

public record DrugSubstanceDto(
        Long substanceId,
        String innName,
        BigDecimal amount,
        String unit
) implements Serializable {
}