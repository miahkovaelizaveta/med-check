package by.bsuir.medcheck.server.repository;

import by.bsuir.medcheck.server.domain.entity.AuditLog;

import java.util.List;

public interface AuditLogRepository extends GenericRepository<AuditLog, Long> {

    List<AuditLog> findRecent(int limit);
}