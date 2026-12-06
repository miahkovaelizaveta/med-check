package by.bsuir.medcheck.server.domain.entity;

import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.SeverityLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "check_results")
public class CheckResult extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "check_id", nullable = false)
    private InteractionCheck check;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "interaction_id")
    private Interaction interaction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "related_drug_id")
    private Drug relatedDrug;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_type", nullable = false, length = 32)
    private AnalysisResultType resultType;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity_snapshot", length = 32)
    private SeverityLevel severitySnapshot;

    @Column(name = "related_drug_name_snapshot", length = 255)
    private String relatedDrugNameSnapshot;

    @Column(name = "substances_snapshot", length = 500)
    private String substancesSnapshot;

    @Column(name = "description_snapshot", nullable = false, columnDefinition = "TEXT")
    private String descriptionSnapshot;

    @Column(name = "recommendation_snapshot", columnDefinition = "TEXT")
    private String recommendationSnapshot;

    @Column(name = "source_snapshot", length = 500)
    private String sourceSnapshot;

    public InteractionCheck getCheck() {
        return check;
    }

    public void setCheck(InteractionCheck check) {
        this.check = check;
    }

    public Interaction getInteraction() {
        return interaction;
    }

    public void setInteraction(Interaction interaction) {
        this.interaction = interaction;
    }

    public Drug getRelatedDrug() {
        return relatedDrug;
    }

    public void setRelatedDrug(Drug relatedDrug) {
        this.relatedDrug = relatedDrug;
    }

    public AnalysisResultType getResultType() {
        return resultType;
    }

    public void setResultType(AnalysisResultType resultType) {
        this.resultType = resultType;
    }

    public SeverityLevel getSeveritySnapshot() {
        return severitySnapshot;
    }

    public void setSeveritySnapshot(SeverityLevel severitySnapshot) {
        this.severitySnapshot = severitySnapshot;
    }

    public String getRelatedDrugNameSnapshot() {
        return relatedDrugNameSnapshot;
    }

    public void setRelatedDrugNameSnapshot(String relatedDrugNameSnapshot) {
        this.relatedDrugNameSnapshot = relatedDrugNameSnapshot;
    }

    public String getSubstancesSnapshot() {
        return substancesSnapshot;
    }

    public void setSubstancesSnapshot(String substancesSnapshot) {
        this.substancesSnapshot = substancesSnapshot;
    }

    public String getDescriptionSnapshot() {
        return descriptionSnapshot;
    }

    public void setDescriptionSnapshot(String descriptionSnapshot) {
        this.descriptionSnapshot = descriptionSnapshot;
    }

    public String getRecommendationSnapshot() {
        return recommendationSnapshot;
    }

    public void setRecommendationSnapshot(String recommendationSnapshot) {
        this.recommendationSnapshot = recommendationSnapshot;
    }

    public String getSourceSnapshot() {
        return sourceSnapshot;
    }

    public void setSourceSnapshot(String sourceSnapshot) {
        this.sourceSnapshot = sourceSnapshot;
    }
}