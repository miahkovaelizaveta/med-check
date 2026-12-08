package by.bsuir.medcheck.server.service.analysis;

import by.bsuir.medcheck.server.domain.entity.ActiveSubstance;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.domain.entity.DrugSubstance;
import by.bsuir.medcheck.server.domain.entity.Interaction;
import by.bsuir.medcheck.server.domain.entity.InteractionSource;
import by.bsuir.medcheck.server.domain.entity.UserMedication;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Стратегия сопоставления пар действующих веществ (МНН)
 * с активными правилами взаимодействий и устранением дублирования
 * одного и того же правила через разные торговые комбинации.
 */
public class InteractionRuleMatchingStrategy implements AnalysisStrategy {

    @Override
    public List<AnalysisFinding> analyze(AnalysisContext context) {
        Set<ActiveSubstance> newSubstances = context.getNewDrug().getSubstances().stream()
                .map(DrugSubstance::getSubstance)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<Long, MatchedInteractionAccumulator> deduplicated = new LinkedHashMap<>();

        for (UserMedication medication : context.getCurrentMedications()) {
            Drug currentDrug = medication.getDrug();
            Set<ActiveSubstance> currentSubstances = currentDrug.getSubstances().stream()
                    .map(DrugSubstance::getSubstance)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            for (ActiveSubstance newSub : newSubstances) {
                for (ActiveSubstance curSub : currentSubstances) {
                    if (newSub.getId().equals(curSub.getId())) {
                        continue;
                    }
                    CanonicalSubstancePair pair = CanonicalSubstancePair.of(newSub.getId(), curSub.getId());
                    Interaction rule = context.getActiveRulesByPair().get(pair);
                    if (rule != null) {
                        deduplicated.computeIfAbsent(rule.getId(), id -> new MatchedInteractionAccumulator(rule))
                                .addInvolvedDrug(currentDrug);
                    }
                }
            }
        }

        List<AnalysisFinding> findings = new ArrayList<>();
        for (MatchedInteractionAccumulator acc : deduplicated.values()) {
            findings.add(acc.toFinding());
        }
        return findings;
    }

    private static final class MatchedInteractionAccumulator {
        private final Interaction rule;
        private final List<Drug> involvedDrugs = new ArrayList<>();
        private final Set<Long> involvedDrugIds = new LinkedHashSet<>();

        private MatchedInteractionAccumulator(Interaction rule) {
            this.rule = rule;
        }

        private void addInvolvedDrug(Drug drug) {
            if (involvedDrugIds.add(drug.getId())) {
                involvedDrugs.add(drug);
            }
        }

        private InteractionFinding toFinding() {
            Drug primaryDrug = involvedDrugs.get(0);
            String drugNames = involvedDrugs.stream()
                    .map(Drug::getBrandName)
                    .collect(Collectors.joining(", "));

            String substancesSummary = rule.getSubstanceA().getInnName()
                    + " + "
                    + rule.getSubstanceB().getInnName();

            String sourceSummary = rule.getSources().stream()
                    .map(InteractionSource::getName)
                    .collect(Collectors.joining("; "));
            if (sourceSummary.isBlank()) {
                sourceSummary = "Источник не указан";
            }

            return new InteractionFinding(
                    rule,
                    involvedDrugs.size() == 1 ? primaryDrug : null,
                    drugNames,
                    substancesSummary,
                    sourceSummary
            );
        }
    }
}