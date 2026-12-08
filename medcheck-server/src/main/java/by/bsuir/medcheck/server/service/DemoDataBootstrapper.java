package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.common.model.RoleCode;
import by.bsuir.medcheck.server.domain.entity.Role;
import by.bsuir.medcheck.server.domain.entity.User;
import by.bsuir.medcheck.server.domain.entity.UserProfile;
import by.bsuir.medcheck.server.persistence.TransactionManager;
import by.bsuir.medcheck.server.repository.RoleRepository;
import by.bsuir.medcheck.server.repository.UserProfileRepository;
import by.bsuir.medcheck.server.repository.UserRepository;
import by.bsuir.medcheck.server.security.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public class DemoDataBootstrapper {

    private static final Logger log = LoggerFactory.getLogger(DemoDataBootstrapper.class);

    private final TransactionManager txManager;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordHasher passwordHasher;

    public DemoDataBootstrapper(
            TransactionManager txManager,
            RoleRepository roleRepository,
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            PasswordHasher passwordHasher) {
        this.txManager = Objects.requireNonNull(txManager);
        this.roleRepository = Objects.requireNonNull(roleRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.userProfileRepository = Objects.requireNonNull(userProfileRepository);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
    }

    public void ensureDemoAccountsExist() {
        txManager.inTransaction(() -> {
            Role userRole = ensureRole(RoleCode.USER, "Пользователь");
            Role adminRole = ensureRole(RoleCode.ADMIN, "Администратор справочников");

            ensureAccount("admin", "admin123", "Администратор (тестовый)", adminRole);
            ensureAccount("demo", "demo123", "Демо Пользователь", userRole);
        });
    }

    private Role ensureRole(RoleCode code, String name) {
        return roleRepository.findByCode(code).orElseGet(() -> {
            Role role = new Role();
            role.setCode(code);
            role.setName(name);
            return roleRepository.save(role);
        });
    }

    private void ensureAccount(String login, String rawPassword, String displayName, Role role) {
        if (userRepository.existsByLoginIgnoreCase(login)) {
            return;
        }
        User user = new User();
        user.setLogin(login);
        user.setPasswordHash(passwordHasher.hash(rawPassword));
        user.setRole(role);
        user.setStatus(EntityStatus.ACTIVE);
        userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setDisplayName(displayName);
        userProfileRepository.save(profile);

        log.info("Bootstrapped test account '{}' with role {}", login, role.getCode());
    }
}