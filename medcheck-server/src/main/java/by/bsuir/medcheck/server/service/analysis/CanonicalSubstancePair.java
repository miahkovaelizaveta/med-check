package by.bsuir.medcheck.server.service.analysis;

public record CanonicalSubstancePair(long firstId, long secondId) {

    public static CanonicalSubstancePair of(long idA, long idB) {
        return idA <= idB
                ? new CanonicalSubstancePair(idA, idB)
                : new CanonicalSubstancePair(idB, idA);
    }
}