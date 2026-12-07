package by.bsuir.medcheck.server.service.analysis;

import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.SeverityLevel;
import by.bsuir.medcheck.server.domain.entity.ActiveSubstance;
import by.bsuir.medcheck.server.domain.entity.Drug;

public class DuplicateSubstanceFinding extends AnalysisFinding {

    public DuplicateSubstanceFinding(Drug newDrug, Drug currentDrug, ActiveSubstance matchedSubstance) {
        super(
                AnalysisResultType.DUPLICATE_SUBSTANCE,
                currentDrug,
                currentDrug.getBrandName(),
                matchedSubstance.getInnName(),
                "Обнаружено дублирование действующего вещества (МНН): '"
                        + matchedSubstance.getInnName()
                        + "' присутствует как в проверяемом препарате '"
                        + newDrug.getBrandName()
                        + "', так и в принимаемом препарате '"
                        + currentDrug.getBrandName()
                        + "'.",
                "Уточните у врача или фармацевта целесообразность одновременного приёма препаратов с одинаковым МНН и суммарную дозировку."
        );
    }

    @Override
    protected SeverityLevel getSeverity() {
        return null;
    }

    @Override
    protected String getSourceSummary() {
        return "Сопоставление состава по МНН";
    }
}