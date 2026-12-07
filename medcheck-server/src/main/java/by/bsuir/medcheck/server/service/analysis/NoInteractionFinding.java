package by.bsuir.medcheck.server.service.analysis;

import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.SeverityLevel;

public class NoInteractionFinding extends AnalysisFinding {

    public NoInteractionFinding(String catalogVersion) {
        super(
                AnalysisResultType.NO_INTERACTION_FOUND,
                null,
                null,
                null,
                "Известных межлекарственных взаимодействий между действующими веществами проверяемого препарата и вашим текущим списком в используемом справочнике не найдено.",
                "Отсутствие записи в справочнике (" + catalogVersion + ") не является гарантией безопасности комбинации. При сомнениях проконсультируйтесь со специалистом."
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