package by.bsuir.medcheck.server.repository;

import by.bsuir.medcheck.server.domain.entity.User;

import java.util.Optional;

public interface UserRepository extends GenericRepository<User, Long> {

    Optional<User> findByLoginIgnoreCase(String login);

    boolean existsByLoginIgnoreCase(String login);
}