package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.server.domain.entity.Interaction;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.InteractionRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public class HibernateInteractionRepository extends AbstractHibernateRepository<Interaction, Long>
        implements InteractionRepository {

    public HibernateInteractionRepository(HibernateSessionManager sessionManager) {
        super(Interaction.class, sessionManager);
    }

    @Override
    public Optional<Interaction> findByCanonicalPair(Long substanceAId, Long substanceBId) {
        if (substanceAId == null || substanceBId == null) {
            return Optional.empty();
        }
        long minId = Math.min(substanceAId, substanceBId);
        long maxId = Math.max(substanceAId, substanceBId);
        return session()
                .createQuery("""
                        SELECT DISTINCT i FROM Interaction i
                        JOIN FETCH i.substanceA
                        JOIN FETCH i.substanceB
                        LEFT JOIN FETCH i.sources
                        WHERE i.substanceA.id = :minId AND i.substanceB.id = :maxId
                        """, Interaction.class)
                .setParameter("minId", minId)
                .setParameter("maxId", maxId)
                .uniqueResultOptional();
    }

    @Override
    public List<Interaction> findActiveBySubstanceIds(Collection<Long> substanceIds) {
        if (substanceIds == null || substanceIds.isEmpty()) {
            return List.of();
        }
        return session()
                .createQuery("""
                        SELECT DISTINCT i FROM Interaction i
                        JOIN FETCH i.substanceA sa
                        JOIN FETCH i.substanceB sb
                        LEFT JOIN FETCH i.sources
                        WHERE i.status = :status
                          AND (sa.id IN :ids AND sb.id IN :ids)
                        """, Interaction.class)
                .setParameter("status", EntityStatus.ACTIVE)
                .setParameter("ids", substanceIds)
                .getResultList();
    }

    @Override
    public List<Interaction> findAllWithDetails() {
        return session()
                .createQuery("""
                        SELECT DISTINCT i FROM Interaction i
                        JOIN FETCH i.substanceA
                        JOIN FETCH i.substanceB
                        LEFT JOIN FETCH i.sources
                        ORDER BY i.id ASC
                        """, Interaction.class)
                .getResultList();
    }

    @Override
    public Optional<Interaction> findByIdWithDetails(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return session()
                .createQuery("""
                        SELECT DISTINCT i FROM Interaction i
                        JOIN FETCH i.substanceA
                        JOIN FETCH i.substanceB
                        LEFT JOIN FETCH i.sources
                        WHERE i.id = :id
                        """, Interaction.class)
                .setParameter("id", id)
                .uniqueResultOptional();
    }
}