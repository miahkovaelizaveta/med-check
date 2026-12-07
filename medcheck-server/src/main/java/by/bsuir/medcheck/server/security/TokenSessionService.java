package by.bsuir.medcheck.server.security;

import java.util.Optional;

public interface TokenSessionService {

    String issueToken(UserPrincipal principal);

    Optional<UserPrincipal> resolve(String token);

    void invalidate(String token);

    void invalidateAllForUser(Long userId);
}