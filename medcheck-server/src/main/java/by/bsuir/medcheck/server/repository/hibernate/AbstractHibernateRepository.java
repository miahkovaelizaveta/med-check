package by.bsuir.medcheck.server.repository.hibernate;

import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.GenericRepository;
import org.hibernate.Session;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public abstract class AbstractHibernateRepository<T, ID> implements GenericRepository<T, ID> {

    private final Class<T> entityClass;
    private final HibernateSessionManager sessionManager;

    protected AbstractHibernateRepository(Class<T> entityClass, HibernateSessionManager sessionManager) {
        this.entityClass = Objects.requireNonNull(entityClass, "entityClass must not be null");
        this.sessionManager = Objects.requireNonNull(sessionManager, "sessionManager must not be null");
    }

    protected Session session() {
        return sessionManager.getCurrentSession();
    }

    @Override
    public Optional<T> findById(ID id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(session().get(entityClass, id));
    }

    @Override
    public List<T> findAll() {
        String hql = "FROM " + entityClass.getSimpleName() + " ORDER BY id ASC";
        return session().createQuery(hql, entityClass).getResultList();
    }

    @Override
    public T save(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        session().persist(entity);
        return entity;
    }

    @Override
    public T update(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        return session().merge(entity);
    }

    @Override
    public void delete(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        Session current = session();
        T managed = current.contains(entity) ? entity : current.merge(entity);
        current.remove(managed);
    }

    @Override
    public void deleteById(ID id) {
        findById(id).ifPresent(this::delete);
    }
}