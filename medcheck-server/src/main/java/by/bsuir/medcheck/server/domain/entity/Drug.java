package by.bsuir.medcheck.server.domain.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "drugs")
public class Drug extends CatalogEntity {

    @Column(name = "brand_name", nullable = false, length = 200)
    private String brandName;

    @Column(name = "dosage_form", nullable = false, length = 100)
    private String dosageForm;

    @Column(name = "strength", nullable = false, length = 100)
    private String strength;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @OneToMany(mappedBy = "drug", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<DrugSubstance> substances = new LinkedHashSet<>();

    public String getBrandName() {
        return brandName;
    }

    public void setBrandName(String brandName) {
        this.brandName = brandName;
    }

    public String getDosageForm() {
        return dosageForm;
    }

    public void setDosageForm(String dosageForm) {
        this.dosageForm = dosageForm;
    }

    public String getStrength() {
        return strength;
    }

    public void setStrength(String strength) {
        this.strength = strength;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<DrugSubstance> getSubstances() {
        return substances;
    }

    public void setSubstances(Set<DrugSubstance> substances) {
        this.substances = substances;
    }

    public void clearAndAddSubstances(Set<DrugSubstance> newSubstances) {
        this.substances.clear();
        for (DrugSubstance item : newSubstances) {
            item.setDrug(this);
            this.substances.add(item);
        }
    }
}