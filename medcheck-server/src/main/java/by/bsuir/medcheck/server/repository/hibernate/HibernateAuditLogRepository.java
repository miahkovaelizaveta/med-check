package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.server.domain.entity.AuditLog;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.AuditLogRepository;

import java.util.List;

public class HibernateAuditLogRepository extends AbstractHibernateRepository<AuditLog, Long>
        implements AuditLogRepository {

    public HibernateAuditLogRepository(HibernateSessionManager sessionManager) {
        super(AuditLog.class, sessionManager);
    }

    @Override
    public List<AuditLog> findRecent(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 500));
        return session()
                .createQuery("FROM AuditLog a LEFT JOIN FETCH a.actorUser ORDER BY a.createdAt DESC", AuditLog.class)
                .setMaxResults(safeLimit)
                .getResultList();
    }
}