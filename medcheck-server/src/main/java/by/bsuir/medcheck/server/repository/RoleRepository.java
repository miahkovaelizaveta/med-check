package by.bsuir.medcheck.server.repository;

import by.bsuir.medcheck.common.model.RoleCode;
import by.bsuir.medcheck.server.domain.entity.Role;

import java.util.Optional;

public interface RoleRepository extends GenericRepository<Role, Long> {

    Optional<Role> findByCode(RoleCode code);
}