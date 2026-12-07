package by.bsuir.medcheck.server.service.analysis;

import by.bsuir.medcheck.common.dto.CheckResultItemDto;
import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.SeverityLevel;
import by.bsuir.medcheck.server.domain.entity.CheckResult;
import by.bsuir.medcheck.server.domain.entity.Drug;

public abstract class AnalysisFinding {

    private final AnalysisResultType resultType;
    private final Drug relatedDrug;
    private final String relatedDrugName;
    private final String substancesSummary;
    private final String description;
    private final String recommendation;

    protected AnalysisFinding(
            AnalysisResultType resultType,
            Drug relatedDrug,
            String relatedDrugName,
            String substancesSummary,
            String description,
            String recommendation) {
        this.resultType = resultType;
        this.relatedDrug = relatedDrug;
        this.relatedDrugName = relatedDrugName;
        this.substancesSummary = substancesSummary;
        this.description = description;
        this.recommendation = recommendation;
    }

    public AnalysisResultType getResultType() {
        return resultType;
    }

    public Drug getRelatedDrug() {
        return relatedDrug;
    }

    public String getRelatedDrugName() {
        return relatedDrugName;
    }

    public String getSubstancesSummary() {
        return substancesSummary;
    }

    public String getDescription() {
        return description;
    }

    public String getRecommendation() {
        return recommendation;
    }

    protected abstract SeverityLevel getSeverity();

    protected abstract String getSourceSummary();

    public CheckResult toCheckResultEntity() {
        CheckResult entity = new CheckResult();
        entity.setResultType(resultType);
        entity.setSeveritySnapshot(getSeverity());
        entity.setRelatedDrug(relatedDrug);
        entity.setRelatedDrugNameSnapshot(relatedDrugName);
        entity.setSubstancesSnapshot(substancesSummary);
        entity.setDescriptionSnapshot(description);
        entity.setRecommendationSnapshot(recommendation);
        entity.setSourceSnapshot(getSourceSummary());
        return entity;
    }

    public CheckResultItemDto toDto() {
        return new CheckResultItemDto(
                resultType,
                getSeverity(),
                relatedDrug != null ? relatedDrug.getId() : null,
                relatedDrugName,
                substancesSummary,
                description,
                recommendation,
                getSourceSummary()
        );
    }
}