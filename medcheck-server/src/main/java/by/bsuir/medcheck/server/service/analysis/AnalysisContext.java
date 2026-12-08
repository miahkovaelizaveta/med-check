package by.bsuir.medcheck.server.service.analysis;

import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.domain.entity.Interaction;
import by.bsuir.medcheck.server.domain.entity.UserMedication;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class AnalysisContext {

    private final Drug newDrug;
    private final List<UserMedication> currentMedications;
    private final Map<CanonicalSubstancePair, Interaction> activeRulesByPair;

    public AnalysisContext(
            Drug newDrug,
            List<UserMedication> currentMedications,
            List<Interaction> activeInteractions) {
        this.newDrug = newDrug;
        this.currentMedications = List.copyOf(currentMedications);
        this.activeRulesByPair = activeInteractions.stream()
                .collect(Collectors.toMap(
                        rule -> CanonicalSubstancePair.of(
                                rule.getSubstanceA().getId(),
                                rule.getSubstanceB().getId()
                        ),
                        Function.identity(),
                        (existing, duplicate) -> existing
                ));
    }

    public Drug getNewDrug() {
        return newDrug;
    }

    public List<UserMedication> getCurrentMedications() {
        return currentMedications;
    }

    public Map<CanonicalSubstancePair, Interaction> getActiveRulesByPair() {
        return activeRulesByPair;
    }
}