package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.server.domain.entity.InteractionSource;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.InteractionSourceRepository;

import java.util.Optional;

public class HibernateInteractionSourceRepository extends AbstractHibernateRepository<InteractionSource, Long>
        implements InteractionSourceRepository {

    public HibernateInteractionSourceRepository(HibernateSessionManager sessionManager) {
        super(InteractionSource.class, sessionManager);
    }

    @Override
    public Optional<InteractionSource> findByNameIgnoreCase(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return session()
                .createQuery("FROM InteractionSource s WHERE LOWER(s.name) = LOWER(:name)", InteractionSource.class)
                .setParameter("name", name.trim())
                .uniqueResultOptional();
    }
}