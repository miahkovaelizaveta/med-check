package by.bsuir.medcheck.server.repository;

import by.bsuir.medcheck.server.domain.entity.UserProfile;

import java.util.Optional;

public interface UserProfileRepository extends GenericRepository<UserProfile, Long> {

    Optional<UserProfile> findByUserId(Long userId);
}