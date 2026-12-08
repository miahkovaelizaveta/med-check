package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.common.dto.AuthResponse;
import by.bsuir.medcheck.common.dto.ChangePasswordRequest;
import by.bsuir.medcheck.common.dto.LoginRequest;
import by.bsuir.medcheck.common.dto.RegisterRequest;
import by.bsuir.medcheck.common.dto.UpdateProfileRequest;
import by.bsuir.medcheck.common.dto.UserProfileDto;
import by.bsuir.medcheck.common.exception.AuthenticationException;
import by.bsuir.medcheck.common.exception.DuplicateEntityException;
import by.bsuir.medcheck.common.exception.EntityNotFoundException;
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
import by.bsuir.medcheck.server.security.TokenSessionService;
import by.bsuir.medcheck.server.security.UserPrincipal;
import by.bsuir.medcheck.server.service.mapper.DtoMapper;
import by.bsuir.medcheck.server.validation.InputValidator;

import java.util.Objects;

public class UserService {

    private final TransactionManager txManager;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final RoleRepository roleRepository;
    private final PasswordHasher passwordHasher;
    private final TokenSessionService tokenSessionService;
    private final AuditService auditService;

    public UserService(
            TransactionManager txManager,
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            RoleRepository roleRepository,
            PasswordHasher passwordHasher,
            TokenSessionService tokenSessionService,
            AuditService auditService) {
        this.txManager = Objects.requireNonNull(txManager);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.userProfileRepository = Objects.requireNonNull(userProfileRepository);
        this.roleRepository = Objects.requireNonNull(roleRepository);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.tokenSessionService = Objects.requireNonNull(tokenSessionService);
        this.auditService = Objects.requireNonNull(auditService);
    }

    public AuthResponse register(RegisterRequest request) {
        InputValidator.requireNonNull(request, "request");
        String login = InputValidator.requireLength(request.login(), "login", 3, 100);
        InputValidator.requirePassword(request.password(), "password");
        String displayName = InputValidator.requireLength(request.displayName(), "displayName", 2, 120);

        UserProfileDto profileDto = txManager.inTransaction(() -> {
            if (userRepository.existsByLoginIgnoreCase(login)) {
                throw new DuplicateEntityException("Пользователь с таким логином уже зарегистрирован");
            }
            Role userRole = roleRepository.findByCode(RoleCode.USER)
                    .orElseThrow(() -> new IllegalStateException("Default USER role not found in database"));

            User user = new User();
            user.setLogin(login);
            user.setPasswordHash(passwordHasher.hash(request.password()));
            user.setRole(userRole);
            user.setStatus(EntityStatus.ACTIVE);
            userRepository.save(user);

            UserProfile profile = new UserProfile();
            profile.setUser(user);
            profile.setDisplayName(displayName);
            userProfileRepository.save(profile);

            auditService.log(user.getId(), "USER_REGISTER", "USER", user.getId(), "Registered account " + login);
            return DtoMapper.toUserProfileDto(user, displayName);
        });

        UserPrincipal principal = new UserPrincipal(profileDto.userId(), profileDto.login(), profileDto.role());
        String token = tokenSessionService.issueToken(principal);
        return new AuthResponse(token, profileDto);
    }

    public AuthResponse login(LoginRequest request) {
        InputValidator.requireNonNull(request, "request");
        String login = InputValidator.requireNonBlank(request.login(), "login");
        String rawPassword = InputValidator.requireNonBlank(request.password(), "password");

        UserProfileDto profileDto = txManager.inReadOnlyTransaction(() -> {
            User user = userRepository.findByLoginIgnoreCase(login)
                    .orElseThrow(() -> new AuthenticationException("Неверный логин или пароль"));

            if (user.getStatus() != EntityStatus.ACTIVE) {
                throw new AuthenticationException("Учётная запись деактивирована");
            }
            if (!passwordHasher.matches(rawPassword, user.getPasswordHash())) {
                throw new AuthenticationException("Неверный логин или пароль");
            }

            String displayName = user.getProfile() != null ? user.getProfile().getDisplayName() : user.getLogin();
            return DtoMapper.toUserProfileDto(user, displayName);
        });

        UserPrincipal principal = new UserPrincipal(profileDto.userId(), profileDto.login(), profileDto.role());
        String token = tokenSessionService.issueToken(principal);
        return new AuthResponse(token, profileDto);
    }

    public void logout(String token) {
        tokenSessionService.invalidate(token);
    }

    public UserProfileDto getProfile(Long userId) {
        InputValidator.requirePositiveId(userId, "userId");
        return txManager.inReadOnlyTransaction(() -> {
            UserProfile profile = userProfileRepository.findByUserId(userId)
                    .orElseThrow(() -> new EntityNotFoundException("Профиль пользователя не найден"));
            return DtoMapper.toUserProfileDto(profile.getUser(), profile.getDisplayName());
        });
    }

    public UserProfileDto updateProfile(Long userId, UpdateProfileRequest request) {
        InputValidator.requirePositiveId(userId, "userId");
        InputValidator.requireNonNull(request, "request");
        String displayName = InputValidator.requireLength(request.displayName(), "displayName", 2, 120);

        return txManager.inTransaction(() -> {
            UserProfile profile = userProfileRepository.findByUserId(userId)
                    .orElseThrow(() -> new EntityNotFoundException("Профиль пользователя не найден"));
            profile.setDisplayName(displayName);
            userProfileRepository.update(profile);
            return DtoMapper.toUserProfileDto(profile.getUser(), profile.getDisplayName());
        });
    }

    public void changePassword(Long userId, ChangePasswordRequest request) {
        InputValidator.requirePositiveId(userId, "userId");
        InputValidator.requireNonNull(request, "request");
        String currentPassword = InputValidator.requireNonBlank(request.currentPassword(), "currentPassword");
        InputValidator.requirePassword(request.newPassword(), "newPassword");

        txManager.inTransaction(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new EntityNotFoundException("Пользователь не найден"));
            if (!passwordHasher.matches(currentPassword, user.getPasswordHash())) {
                throw new AuthenticationException("Текущий пароль указан неверно");
            }
            user.setPasswordHash(passwordHasher.hash(request.newPassword()));
            userRepository.update(user);
            auditService.log(userId, "USER_PASSWORD_CHANGE", "USER", userId, "Password updated by owner");
        });
    }
}