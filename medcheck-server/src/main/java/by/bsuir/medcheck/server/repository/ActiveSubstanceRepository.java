package by.bsuir.medcheck.server.repository;

import by.bsuir.medcheck.server.domain.entity.ActiveSubstance;

import java.util.List;
import java.util.Optional;

public interface ActiveSubstanceRepository extends GenericRepository<ActiveSubstance, Long> {

    Optional<ActiveSubstance> findByInnNameIgnoreCase(String innName);

    List<ActiveSubstance> searchByInn(String query);
}