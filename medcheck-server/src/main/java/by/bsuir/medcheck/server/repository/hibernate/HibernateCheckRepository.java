package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.server.domain.entity.InteractionCheck;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.CheckRepository;

import java.util.List;
import java.util.Optional;

public class HibernateCheckRepository extends AbstractHibernateRepository<InteractionCheck, Long>
        implements CheckRepository {

    public HibernateCheckRepository(HibernateSessionManager sessionManager) {
        super(InteractionCheck.class, sessionManager);
    }

    @Override
    public List<InteractionCheck> findAllByUserIdOrderByCheckedAtDesc(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return session()
                .createQuery("""
                        FROM InteractionCheck c
                        WHERE c.user.id = :userId
                        ORDER BY c.checkedAt DESC
                        """, InteractionCheck.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public Optional<InteractionCheck> findByIdAndUserIdWithDetails(Long checkId, Long userId) {
        if (checkId == null || userId == null) {
            return Optional.empty();
        }
        Optional<InteractionCheck> checkOpt = session()
                .createQuery("""
                        SELECT DISTINCT c FROM InteractionCheck c
                        LEFT JOIN FETCH c.items
                        WHERE c.id = :checkId AND c.user.id = :userId
                        """, InteractionCheck.class)
                .setParameter("checkId", checkId)
                .setParameter("userId", userId)
                .uniqueResultOptional();

        checkOpt.ifPresent(check -> session()
                .createQuery("FROM CheckResult r WHERE r.check.id = :checkId ORDER BY r.id ASC", by.bsuir.medcheck.server.domain.entity.CheckResult.class)
                .setParameter("checkId", checkId)
                .getResultList());

        return checkOpt;
    }
}