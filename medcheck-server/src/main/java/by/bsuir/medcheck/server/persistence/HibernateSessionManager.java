package by.bsuir.medcheck.server.persistence;

import by.bsuir.medcheck.server.config.ServerConfig;
import by.bsuir.medcheck.server.domain.entity.ActiveSubstance;
import by.bsuir.medcheck.server.domain.entity.AuditLog;
import by.bsuir.medcheck.server.domain.entity.CheckItem;
import by.bsuir.medcheck.server.domain.entity.CheckResult;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.domain.entity.DrugSubstance;
import by.bsuir.medcheck.server.domain.entity.Interaction;
import by.bsuir.medcheck.server.domain.entity.InteractionCheck;
import by.bsuir.medcheck.server.domain.entity.InteractionSource;
import by.bsuir.medcheck.server.domain.entity.Role;
import by.bsuir.medcheck.server.domain.entity.User;
import by.bsuir.medcheck.server.domain.entity.UserMedication;
import by.bsuir.medcheck.server.domain.entity.UserProfile;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.hibernate.cfg.Environment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Properties;
import java.util.function.Supplier;

public class HibernateSessionManager implements TransactionManager, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(HibernateSessionManager.class);

    private final SessionFactory sessionFactory;
    private final ThreadLocal<Session> currentSession = new ThreadLocal<>();

    public HibernateSessionManager(ServerConfig config) {
        Objects.requireNonNull(config, "config must not be null");
        this.sessionFactory = buildSessionFactory(config);
    }

    private SessionFactory buildSessionFactory(ServerConfig config) {
        Properties settings = new Properties();
        settings.put(Environment.JAKARTA_JDBC_DRIVER, "org.postgresql.Driver");
        settings.put(Environment.JAKARTA_JDBC_URL, config.getDbUrl());
        settings.put(Environment.JAKARTA_JDBC_USER, config.getDbUsername());
        settings.put(Environment.JAKARTA_JDBC_PASSWORD, config.getDbPassword());
        settings.put(Environment.POOL_SIZE, String.valueOf(config.getDbPoolSize()));
        settings.put(Environment.SHOW_SQL, String.valueOf(config.isHibernateShowSql()));
        settings.put(Environment.FORMAT_SQL, String.valueOf(config.isHibernateShowSql()));
        settings.put(Environment.HBM2DDL_AUTO, config.getHibernateHbm2ddlAuto());

        Configuration configuration = new Configuration();
        configuration.setProperties(settings);
        configuration.addAnnotatedClass(Role.class);
        configuration.addAnnotatedClass(User.class);
        configuration.addAnnotatedClass(UserProfile.class);
        configuration.addAnnotatedClass(ActiveSubstance.class);
        configuration.addAnnotatedClass(Drug.class);
        configuration.addAnnotatedClass(DrugSubstance.class);
        configuration.addAnnotatedClass(UserMedication.class);
        configuration.addAnnotatedClass(InteractionSource.class);
        configuration.addAnnotatedClass(Interaction.class);
        configuration.addAnnotatedClass(InteractionCheck.class);
        configuration.addAnnotatedClass(CheckItem.class);
        configuration.addAnnotatedClass(CheckResult.class);
        configuration.addAnnotatedClass(AuditLog.class);

        log.info("Initializing Hibernate SessionFactory for URL {}", config.getDbUrl());
        return configuration.buildSessionFactory();
    }

    public Session getCurrentSession() {
        Session session = currentSession.get();
        if (session == null || !session.isOpen()) {
            throw new IllegalStateException("No active Hibernate session bound to current thread. Call inside TransactionManager.");
        }
        return session;
    }

    @Override
    public <T> T inTransaction(Supplier<T> action) {
        return execute(action, false);
    }

    @Override
    public void inTransaction(Runnable action) {
        execute(() -> {
            action.run();
            return null;
        }, false);
    }

    @Override
    public <T> T inReadOnlyTransaction(Supplier<T> action) {
        return execute(action, true);
    }

    private <T> T execute(Supplier<T> action, boolean readOnly) {
        Session existing = currentSession.get();
        if (existing != null && existing.isOpen()) {
            return action.get();
        }

        try (Session session = sessionFactory.openSession()) {
            session.setDefaultReadOnly(readOnly);
            currentSession.set(session);
            Transaction tx = session.beginTransaction();
            try {
                T result = action.get();
                if (!readOnly) {
                    tx.commit();
                } else {
                    tx.rollback();
                }
                return result;
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            } finally {
                currentSession.remove();
            }
        }
    }

    @Override
    public void close() {
        if (!sessionFactory.isClosed()) {
            sessionFactory.close();
        }
    }
}