package by.bsuir.medcheck.server.service.analysis;

import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.SeverityLevel;
import by.bsuir.medcheck.server.domain.entity.Drug;

public class InsufficientDataFinding extends AnalysisFinding {

    public InsufficientDataFinding(Drug relatedDrug, String description) {
        super(
                AnalysisResultType.INSUFFICIENT_DATA,
                relatedDrug,
                relatedDrug != null ? relatedDrug.getBrandName() : null,
                null,
                description,
                "Дополните сведения о действующих веществах (МНН) через администратора справочника."
        );
    }

    @Override
    protected SeverityLevel getSeverity() {
        return null;
    }

    @Override
    protected String getSourceSummary() {
        return null;
    }
}