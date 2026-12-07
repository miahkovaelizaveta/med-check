package by.bsuir.medcheck.common.dto;

import java.io.Serializable;

public record SaveSubstanceRequest(
        Long id,
        String innName,
        String description
) implements Serializable {
}