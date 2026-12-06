package by.bsuir.medcheck.server.domain.entity;

import by.bsuir.medcheck.common.model.SeverityLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(
        name = "interactions",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_interactions_substance_pair",
                columnNames = {"substance_a_id", "substance_b_id"}
        )
)
public class Interaction extends CatalogEntity {

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "substance_a_id", nullable = false)
    private ActiveSubstance substanceA;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "substance_b_id", nullable = false)
    private ActiveSubstance substanceB;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 32)
    private SeverityLevel severity;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "recommendation", nullable = false, columnDefinition = "TEXT")
    private String recommendation;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "interaction_source_links",
            joinColumns = @JoinColumn(name = "interaction_id"),
            inverseJoinColumns = @JoinColumn(name = "source_id")
    )
    private Set<InteractionSource> sources = new LinkedHashSet<>();

    public ActiveSubstance getSubstanceA() {
        return substanceA;
    }

    public void setSubstanceA(ActiveSubstance substanceA) {
        this.substanceA = substanceA;
    }

    public ActiveSubstance getSubstanceB() {
        return substanceB;
    }

    public void setSubstanceB(ActiveSubstance substanceB) {
        this.substanceB = substanceB;
    }

    public SeverityLevel getSeverity() {
        return severity;
    }

    public void setSeverity(SeverityLevel severity) {
        this.severity = severity;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
    }

    public Set<InteractionSource> getSources() {
        return sources;
    }

    public void setSources(Set<InteractionSource> sources) {
        this.sources = sources;
    }
}