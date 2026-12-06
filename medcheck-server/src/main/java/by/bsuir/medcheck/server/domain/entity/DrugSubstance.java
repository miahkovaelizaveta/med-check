package by.bsuir.medcheck.server.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.Objects;

@Entity
@Table(name = "drug_substances")
public class DrugSubstance {

    @EmbeddedId
    private DrugSubstanceId id = new DrugSubstanceId();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("drugId")
    @JoinColumn(name = "drug_id", nullable = false)
    private Drug drug;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @MapsId("substanceId")
    @JoinColumn(name = "substance_id", nullable = false)
    private ActiveSubstance substance;

    @Column(name = "amount", precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "unit", length = 32)
    private String unit;

    public DrugSubstance() {
    }

    public DrugSubstance(Drug drug, ActiveSubstance substance, BigDecimal amount, String unit) {
        this.drug = drug;
        this.substance = substance;
        this.amount = amount;
        this.unit = unit;
        if (drug != null && substance != null) {
            this.id = new DrugSubstanceId(drug.getId(), substance.getId());
        }
    }

    public DrugSubstanceId getId() {
        return id;
    }

    public void setId(DrugSubstanceId id) {
        this.id = id;
    }

    public Drug getDrug() {
        return drug;
    }

    public void setDrug(Drug drug) {
        this.drug = drug;
        if (drug != null && this.substance != null) {
            this.id = new DrugSubstanceId(drug.getId(), this.substance.getId());
        }
    }

    public ActiveSubstance getSubstance() {
        return substance;
    }

    public void setSubstance(ActiveSubstance substance) {
        this.substance = substance;
        if (this.drug != null && substance != null) {
            this.id = new DrugSubstanceId(this.drug.getId(), substance.getId());
        }
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DrugSubstance that)) {
            return false;
        }
        Long thisDrugId = drug != null ? drug.getId() : (id != null ? id.getDrugId() : null);
        Long thatDrugId = that.drug != null ? that.drug.getId() : (that.id != null ? that.id.getDrugId() : null);
        Long thisSubId = substance != null ? substance.getId() : (id != null ? id.getSubstanceId() : null);
        Long thatSubId = that.substance != null ? that.substance.getId() : (that.id != null ? that.id.getSubstanceId() : null);
        return Objects.equals(thisDrugId, thatDrugId) && Objects.equals(thisSubId, thatSubId);
    }

    @Override
    public int hashCode() {
        Long subId = substance != null ? substance.getId() : (id != null ? id.getSubstanceId() : null);
        return Objects.hash(subId);
    }
}