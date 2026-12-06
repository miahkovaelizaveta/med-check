package by.bsuir.medcheck.server.repository;

import by.bsuir.medcheck.server.domain.entity.Interaction;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InteractionRepository extends GenericRepository<Interaction, Long> {

    Optional<Interaction> findByCanonicalPair(Long substanceAId, Long substanceBId);

    List<Interaction> findActiveBySubstanceIds(Collection<Long> substanceIds);

    List<Interaction> findAllWithDetails();

    Optional<Interaction> findByIdWithDetails(Long id);
}