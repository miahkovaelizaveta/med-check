package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.server.domain.entity.UserMedication;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.UserMedicationRepository;

import java.util.List;
import java.util.Optional;

public class HibernateUserMedicationRepository extends AbstractHibernateRepository<UserMedication, Long>
        implements UserMedicationRepository {

    public HibernateUserMedicationRepository(HibernateSessionManager sessionManager) {
        super(UserMedication.class, sessionManager);
    }

    @Override
    public List<UserMedication> findAllByUserIdWithDrugsAndSubstances(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return session()
                .createQuery("""
                        SELECT DISTINCT um FROM UserMedication um
                        JOIN FETCH um.drug d
                        LEFT JOIN FETCH d.substances ds
                        LEFT JOIN FETCH ds.substance
                        WHERE um.user.id = :userId
                        ORDER BY um.addedAt DESC
                        """, UserMedication.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public Optional<UserMedication> findByUserIdAndDrugId(Long userId, Long drugId) {
        if (userId == null || drugId == null) {
            return Optional.empty();
        }
        return session()
                .createQuery("""
                        FROM UserMedication um
                        JOIN FETCH um.drug d
                        WHERE um.user.id = :userId AND d.id = :drugId
                        """, UserMedication.class)
                .setParameter("userId", userId)
                .setParameter("drugId", drugId)
                .uniqueResultOptional();
    }

    @Override
    public boolean existsByUserIdAndDrugId(Long userId, Long drugId) {
        if (userId == null || drugId == null) {
            return false;
        }
        Long count = session()
                .createQuery("SELECT COUNT(um.id) FROM UserMedication um WHERE um.user.id = :userId AND um.drug.id = :drugId", Long.class)
                .setParameter("userId", userId)
                .setParameter("drugId", drugId)
                .uniqueResult();
        return count != null && count > 0;
    }
}