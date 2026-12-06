package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.common.model.RoleCode;
import by.bsuir.medcheck.server.domain.entity.Role;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.RoleRepository;

import java.util.Optional;

public class HibernateRoleRepository extends AbstractHibernateRepository<Role, Long> implements RoleRepository {

    public HibernateRoleRepository(HibernateSessionManager sessionManager) {
        super(Role.class, sessionManager);
    }

    @Override
    public Optional<Role> findByCode(RoleCode code) {
        if (code == null) {
            return Optional.empty();
        }
        return session()
                .createQuery("FROM Role r WHERE r.code = :code", Role.class)
                .setParameter("code", code)
                .uniqueResultOptional();
    }
}