package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.server.domain.entity.User;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.UserRepository;

import java.util.Optional;

public class HibernateUserRepository extends AbstractHibernateRepository<User, Long> implements UserRepository {

    public HibernateUserRepository(HibernateSessionManager sessionManager) {
        super(User.class, sessionManager);
    }

    @Override
    public Optional<User> findByLoginIgnoreCase(String login) {
        if (login == null || login.isBlank()) {
            return Optional.empty();
        }
        return session()
                .createQuery("FROM User u JOIN FETCH u.role LEFT JOIN FETCH u.profile WHERE LOWER(u.login) = LOWER(:login)", User.class)
                .setParameter("login", login.trim())
                .uniqueResultOptional();
    }

    @Override
    public boolean existsByLoginIgnoreCase(String login) {
        if (login == null || login.isBlank()) {
            return false;
        }
        Long count = session()
                .createQuery("SELECT COUNT(u.id) FROM User u WHERE LOWER(u.login) = LOWER(:login)", Long.class)
                .setParameter("login", login.trim())
                .uniqueResult();
        return count != null && count > 0;
    }
}