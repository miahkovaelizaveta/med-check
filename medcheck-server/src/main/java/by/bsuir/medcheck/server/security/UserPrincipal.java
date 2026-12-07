package by.bsuir.medcheck.server.security;

import by.bsuir.medcheck.common.model.RoleCode;

public record UserPrincipal(
        Long userId,
        String login,
        RoleCode role
) {
}