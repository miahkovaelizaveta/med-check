package by.bsuir.medcheck.server.repository;

import by.bsuir.medcheck.server.domain.entity.InteractionSource;

import java.util.Optional;

public interface InteractionSourceRepository extends GenericRepository<InteractionSource, Long> {

    Optional<InteractionSource> findByNameIgnoreCase(String name);
}