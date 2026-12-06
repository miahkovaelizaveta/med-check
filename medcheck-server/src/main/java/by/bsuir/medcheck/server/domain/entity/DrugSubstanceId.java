package by.bsuir.medcheck.server.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class DrugSubstanceId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "drug_id", nullable = false)
    private Long drugId;

    @Column(name = "substance_id", nullable = false)
    private Long substanceId;

    public DrugSubstanceId() {
    }

    public DrugSubstanceId(Long drugId, Long substanceId) {
        this.drugId = drugId;
        this.substanceId = substanceId;
    }

    public Long getDrugId() {
        return drugId;
    }

    public void setDrugId(Long drugId) {
        this.drugId = drugId;
    }

    public Long getSubstanceId() {
        return substanceId;
    }

    public void setSubstanceId(Long substanceId) {
        this.substanceId = substanceId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DrugSubstanceId that)) {
            return false;
        }
        return Objects.equals(drugId, that.drugId)
                && Objects.equals(substanceId, that.substanceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(drugId, substanceId);
    }
}