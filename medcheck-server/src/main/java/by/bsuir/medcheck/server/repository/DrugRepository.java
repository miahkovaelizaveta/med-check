package by.bsuir.medcheck.server.repository;

import by.bsuir.medcheck.server.domain.entity.Drug;

import java.util.List;
import java.util.Optional;

public interface DrugRepository extends GenericRepository<Drug, Long> {

    Optional<Drug> findByIdWithSubstances(Long id);

    List<Drug> searchActiveByBrandOrInn(String query);

    List<Drug> findAllWithSubstances();
}