package by.bsuir.medcheck.common.dto;

import java.io.Serializable;

public record SubstanceDto(
        Long id,
        String innName,
        String description
) implements Serializable {
}