package by.bsuir.medcheck.server.domain.entity;

import by.bsuir.medcheck.common.model.EntityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.MappedSuperclass;

@MappedSuperclass
public abstract class CatalogEntity extends AuditableEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private EntityStatus status = EntityStatus.ACTIVE;

    public EntityStatus getStatus() {
        return status;
    }

    public void setStatus(EntityStatus status) {
        this.status = status;
    }

    public boolean isActive() {
        return status == EntityStatus.ACTIVE;
    }
}