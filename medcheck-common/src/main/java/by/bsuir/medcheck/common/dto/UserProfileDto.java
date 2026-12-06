package by.bsuir.medcheck.common.dto;

import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.common.model.RoleCode;

import java.io.Serializable;
import java.time.Instant;

public record UserProfileDto(
        Long userId,
        String login,
        String displayName,
        RoleCode role,
        EntityStatus status,
        Instant createdAt
) implements Serializable {
}