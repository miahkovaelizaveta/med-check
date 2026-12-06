package by.bsuir.medcheck.server.domain.entity;

import by.bsuir.medcheck.common.model.CheckStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "checks")
public class InteractionCheck extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "new_drug_id", nullable = false)
    private Drug newDrug;

    @Column(name = "new_drug_name_snapshot", nullable = false, length = 255)
    private String newDrugNameSnapshot;

    @Column(name = "checked_at", nullable = false, updatable = false)
    private Instant checkedAt;

    @Column(name = "catalog_version", nullable = false, length = 64)
    private String catalogVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private CheckStatus status;

    @OneToMany(mappedBy = "check", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CheckItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "check", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CheckResult> results = new ArrayList<>();

    @PrePersist
    protected void onPrePersist() {
        if (checkedAt == null) {
            checkedAt = Instant.now();
        }
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Drug getNewDrug() {
        return newDrug;
    }

    public void setNewDrug(Drug newDrug) {
        this.newDrug = newDrug;
    }

    public String getNewDrugNameSnapshot() {
        return newDrugNameSnapshot;
    }

    public void setNewDrugNameSnapshot(String newDrugNameSnapshot) {
        this.newDrugNameSnapshot = newDrugNameSnapshot;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }

    public void setCheckedAt(Instant checkedAt) {
        this.checkedAt = checkedAt;
    }

    public String getCatalogVersion() {
        return catalogVersion;
    }

    public void setCatalogVersion(String catalogVersion) {
        this.catalogVersion = catalogVersion;
    }

    public CheckStatus getStatus() {
        return status;
    }

    public void setStatus(CheckStatus status) {
        this.status = status;
    }

    public List<CheckItem> getItems() {
        return items;
    }

    public void addItem(CheckItem item) {
        item.setCheck(this);
        this.items.add(item);
    }

    public List<CheckResult> getResults() {
        return results;
    }

    public void addResult(CheckResult result) {
        result.setCheck(this);
        this.results.add(result);
    }
}