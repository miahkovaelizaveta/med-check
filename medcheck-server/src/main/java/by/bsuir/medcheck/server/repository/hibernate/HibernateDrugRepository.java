package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.DrugRepository;

import java.util.List;
import java.util.Optional;

public class HibernateDrugRepository extends AbstractHibernateRepository<Drug, Long> implements DrugRepository {

    public HibernateDrugRepository(HibernateSessionManager sessionManager) {
        super(Drug.class, sessionManager);
    }

    @Override
    public Optional<Drug> findByIdWithSubstances(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return session()
                .createQuery("""
                        SELECT DISTINCT d FROM Drug d
                        LEFT JOIN FETCH d.substances ds
                        LEFT JOIN FETCH ds.substance
                        WHERE d.id = :id
                        """, Drug.class)
                .setParameter("id", id)
                .uniqueResultOptional();
    }

    @Override
    public List<Drug> searchActiveByBrandOrInn(String query) {
        if (query == null || query.isBlank()) {
            return session()
                    .createQuery("""
                            SELECT DISTINCT d FROM Drug d
                            LEFT JOIN FETCH d.substances ds
                            LEFT JOIN FETCH ds.substance
                            WHERE d.status = :status
                            ORDER BY d.brandName ASC
                            """, Drug.class)
                    .setParameter("status", EntityStatus.ACTIVE)
                    .getResultList();
        }
        String pattern = "%" + query.trim().toLowerCase() + "%";
        return session()
                .createQuery("""
                        SELECT DISTINCT d FROM Drug d
                        LEFT JOIN FETCH d.substances ds
                        LEFT JOIN FETCH ds.substance s
                        WHERE d.status = :status
                          AND (LOWER(d.brandName) LIKE :pattern OR LOWER(s.innName) LIKE :pattern)
                        ORDER BY d.brandName ASC
                        """, Drug.class)
                .setParameter("status", EntityStatus.ACTIVE)
                .setParameter("pattern", pattern)
                .getResultList();
    }

    @Override
    public List<Drug> findAllWithSubstances() {
        return session()
                .createQuery("""
                        SELECT DISTINCT d FROM Drug d
                        LEFT JOIN FETCH d.substances ds
                        LEFT JOIN FETCH ds.substance
                        ORDER BY d.brandName ASC
                        """, Drug.class)
                .getResultList();
    }
}