package by.bsuir.medcheck.server.security;

import by.bsuir.medcheck.common.exception.AccessDeniedException;
import by.bsuir.medcheck.common.exception.AuthenticationException;
import by.bsuir.medcheck.common.model.RoleCode;

public final class AuthorizationGuard {

    private AuthorizationGuard() {
    }

    public static UserPrincipal requireAuthenticated(UserPrincipal principal) {
        if (principal == null) {
            throw new AuthenticationException("Authentication is required");
        }
        return principal;
    }

    public static UserPrincipal requireAdmin(UserPrincipal principal) {
        UserPrincipal auth = requireAuthenticated(principal);
        if (auth.role() != RoleCode.ADMIN) {
            throw new AccessDeniedException("Administrator privileges are required for this operation");
        }
        return auth;
    }
}