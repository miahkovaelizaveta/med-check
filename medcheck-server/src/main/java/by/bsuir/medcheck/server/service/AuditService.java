package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.server.domain.entity.AuditLog;
import by.bsuir.medcheck.server.domain.entity.User;
import by.bsuir.medcheck.server.repository.AuditLogRepository;
import by.bsuir.medcheck.server.repository.UserRepository;

import java.util.Objects;

public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = Objects.requireNonNull(auditLogRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
    }

    public void log(Long actorUserId, String action, String entityType, Long entityId, String details) {
        AuditLog entry = new AuditLog();
        if (actorUserId != null) {
            User actor = userRepository.findById(actorUserId).orElse(null);
            entry.setActorUser(actor);
        }
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        auditLogRepository.save(entry);
    }
}