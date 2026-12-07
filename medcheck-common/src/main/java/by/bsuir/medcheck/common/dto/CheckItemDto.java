package by.bsuir.medcheck.common.dto;

import java.io.Serializable;

public record CheckItemDto(
        Long drugId,
        String itemRole,
        String drugNameSnapshot
) implements Serializable {
}