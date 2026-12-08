package by.bsuir.medcheck.server.service.analysis;

import by.bsuir.medcheck.server.domain.entity.ActiveSubstance;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.domain.entity.DrugSubstance;
import by.bsuir.medcheck.server.domain.entity.UserMedication;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Стратегия выявления дублирующихся действующих веществ (МНН)
 * между проверяемым новым препаратом и текущим списком пользователя.
 */
public class DuplicateSubstanceStrategy implements AnalysisStrategy {

    @Override
    public List<AnalysisFinding> analyze(AnalysisContext context) {
        Drug newDrug = context.getNewDrug();
        Set<Long> newSubstanceIds = newDrug.getSubstances().stream()
                .map(ds -> ds.getSubstance().getId())
                .collect(Collectors.toSet());

        List<AnalysisFinding> findings = new ArrayList<>();
        for (UserMedication medication : context.getCurrentMedications()) {
            Drug currentDrug = medication.getDrug();
            for (DrugSubstance ds : currentDrug.getSubstances()) {
                ActiveSubstance substance = ds.getSubstance();
                if (newSubstanceIds.contains(substance.getId())) {
                    findings.add(new DuplicateSubstanceFinding(newDrug, currentDrug, substance));
                }
            }
        }
        return findings;
    }
}