package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.server.domain.entity.ActiveSubstance;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.ActiveSubstanceRepository;

import java.util.List;
import java.util.Optional;

public class HibernateActiveSubstanceRepository extends AbstractHibernateRepository<ActiveSubstance, Long>
        implements ActiveSubstanceRepository {

    public HibernateActiveSubstanceRepository(HibernateSessionManager sessionManager) {
        super(ActiveSubstance.class, sessionManager);
    }

    @Override
    public Optional<ActiveSubstance> findByInnNameIgnoreCase(String innName) {
        if (innName == null || innName.isBlank()) {
            return Optional.empty();
        }
        return session()
                .createQuery("FROM ActiveSubstance s WHERE LOWER(s.innName) = LOWER(:inn)", ActiveSubstance.class)
                .setParameter("inn", innName.trim())
                .uniqueResultOptional();
    }

    @Override
    public List<ActiveSubstance> searchByInn(String query) {
        if (query == null || query.isBlank()) {
            return session()
                    .createQuery("FROM ActiveSubstance s ORDER BY s.innName ASC", ActiveSubstance.class)
                    .getResultList();
        }
        String pattern = "%" + query.trim().toLowerCase() + "%";
        return session()
                .createQuery("FROM ActiveSubstance s WHERE LOWER(s.innName) LIKE :pattern ORDER BY s.innName ASC", ActiveSubstance.class)
                .setParameter("pattern", pattern)
                .getResultList();
    }
}