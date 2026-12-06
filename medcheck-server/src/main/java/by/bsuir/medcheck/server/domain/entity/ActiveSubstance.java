package by.bsuir.medcheck.server.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "active_substances")
public class ActiveSubstance extends BaseEntity {

    @Column(name = "inn_name", nullable = false, unique = true, length = 200)
    private String innName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    public String getInnName() {
        return innName;
    }

    public void setInnName(String innName) {
        this.innName = innName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}