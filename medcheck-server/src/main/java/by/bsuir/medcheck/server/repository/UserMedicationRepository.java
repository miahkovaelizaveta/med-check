package by.bsuir.medcheck.server.repository;

import by.bsuir.medcheck.server.domain.entity.UserMedication;

import java.util.List;
import java.util.Optional;

public interface UserMedicationRepository extends GenericRepository<UserMedication, Long> {

    List<UserMedication> findAllByUserIdWithDrugsAndSubstances(Long userId);

    Optional<UserMedication> findByUserIdAndDrugId(Long userId, Long drugId);

    boolean existsByUserIdAndDrugId(Long userId, Long drugId);
}
