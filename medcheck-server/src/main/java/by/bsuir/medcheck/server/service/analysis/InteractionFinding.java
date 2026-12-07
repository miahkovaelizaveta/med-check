package by.bsuir.medcheck.server.service.analysis;

import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.SeverityLevel;
import by.bsuir.medcheck.server.domain.entity.CheckResult;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.domain.entity.Interaction;

public class InteractionFinding extends AnalysisFinding {

    private final Interaction interaction;
    private final String sourceSummary;

    public InteractionFinding(
            Interaction interaction,
            Drug relatedDrug,
            String relatedDrugName,
            String substancesSummary,
            String sourceSummary) {
        super(
                AnalysisResultType.INTERACTION,
                relatedDrug,
                relatedDrugName,
                substancesSummary,
                interaction.getDescription(),
                interaction.getRecommendation()
        );
        this.interaction = interaction;
        this.sourceSummary = sourceSummary;
    }

    public Interaction getInteraction() {
        return interaction;
    }

    @Override
    protected SeverityLevel getSeverity() {
        return interaction.getSeverity();
    }

    @Override
    protected String getSourceSummary() {
        return sourceSummary;
    }

    @Override
    public CheckResult toCheckResultEntity() {
        CheckResult result = super.toCheckResultEntity();
        result.setInteraction(interaction);
        return result;
    }
}