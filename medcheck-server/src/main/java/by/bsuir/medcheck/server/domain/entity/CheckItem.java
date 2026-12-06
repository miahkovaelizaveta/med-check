package by.bsuir.medcheck.server.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "check_items")
public class CheckItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "check_id", nullable = false)
    private InteractionCheck check;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "drug_id", nullable = false)
    private Drug drug;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_role", nullable = false, length = 32)
    private CheckItemRole itemRole;

    @Column(name = "drug_name_snapshot", nullable = false, length = 255)
    private String drugNameSnapshot;

    public InteractionCheck getCheck() {
        return check;
    }

    public void setCheck(InteractionCheck check) {
        this.check = check;
    }

    public Drug getDrug() {
        return drug;
    }

    public void setDrug(Drug drug) {
        this.drug = drug;
    }

    public CheckItemRole getItemRole() {
        return itemRole;
    }

    public void setItemRole(CheckItemRole itemRole) {
        this.itemRole = itemRole;
    }

    public String getDrugNameSnapshot() {
        return drugNameSnapshot;
    }

    public void setDrugNameSnapshot(String drugNameSnapshot) {
        this.drugNameSnapshot = drugNameSnapshot;
    }
}