package by.bsuir.medcheck.server.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryTokenSessionService implements TokenSessionService {

    private static final Duration DEFAULT_TTL = Duration.ofHours(12);

    private final Map<String, SessionEntry> sessions = new ConcurrentHashMap<>();
    private final Duration sessionTtl;

    public InMemoryTokenSessionService() {
        this(DEFAULT_TTL);
    }

    public InMemoryTokenSessionService(Duration sessionTtl) {
        this.sessionTtl = Objects.requireNonNull(sessionTtl, "sessionTtl must not be null");
    }

    @Override
    public String issueToken(UserPrincipal principal) {
        Objects.requireNonNull(principal, "principal must not be null");
        String token = UUID.randomUUID().toString();
        sessions.put(token, new SessionEntry(principal, Instant.now().plus(sessionTtl)));
        return token;
    }

    @Override
    public Optional<UserPrincipal> resolve(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        SessionEntry entry = sessions.get(token);
        if (entry == null) {
            return Optional.empty();
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            sessions.remove(token);
            return Optional.empty();
        }
        return Optional.of(entry.principal());
    }

    @Override
    public void invalidate(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    @Override
    public void invalidateAllForUser(Long userId) {
        if (userId == null) {
            return;
        }
        sessions.entrySet().removeIf(e -> userId.equals(e.getValue().principal().userId()));
    }

    private record SessionEntry(UserPrincipal principal, Instant expiresAt) {
    }
}