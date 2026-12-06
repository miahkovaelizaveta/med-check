package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.server.domain.entity.UserProfile;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.UserProfileRepository;

import java.util.Optional;

public class HibernateUserProfileRepository extends AbstractHibernateRepository<UserProfile, Long>
        implements UserProfileRepository {

    public HibernateUserProfileRepository(HibernateSessionManager sessionManager) {
        super(UserProfile.class, sessionManager);
    }

    @Override
    public Optional<UserProfile> findByUserId(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return session()
                .createQuery("FROM UserProfile p JOIN FETCH p.user u JOIN FETCH u.role WHERE u.id = :userId", UserProfile.class)
                .setParameter("userId", userId)
                .uniqueResultOptional();
    }
}