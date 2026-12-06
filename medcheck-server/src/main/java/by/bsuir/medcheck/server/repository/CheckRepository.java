package by.bsuir.medcheck.server.repository;

import by.bsuir.medcheck.server.domain.entity.InteractionCheck;

import java.util.List;
import java.util.Optional;

public interface CheckRepository extends GenericRepository<InteractionCheck, Long> {

    List<InteractionCheck> findAllByUserIdOrderByCheckedAtDesc(Long userId);

    Optional<InteractionCheck> findByIdAndUserIdWithDetails(Long checkId, Long userId);
}