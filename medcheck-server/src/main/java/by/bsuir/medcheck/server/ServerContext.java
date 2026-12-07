package by.bsuir.medcheck.server;

import by.bsuir.medcheck.server.config.ServerConfig;
import by.bsuir.medcheck.server.handler.CommandHandlerFactory;
import by.bsuir.medcheck.server.handler.RequestDispatcher;
import by.bsuir.medcheck.server.persistence.HibernateSessionManager;
import by.bsuir.medcheck.server.repository.ActiveSubstanceRepository;
import by.bsuir.medcheck.server.repository.AuditLogRepository;
import by.bsuir.medcheck.server.repository.CheckRepository;
import by.bsuir.medcheck.server.repository.DrugRepository;
import by.bsuir.medcheck.server.repository.InteractionRepository;
import by.bsuir.medcheck.server.repository.InteractionSourceRepository;
import by.bsuir.medcheck.server.repository.RoleRepository;
import by.bsuir.medcheck.server.repository.UserMedicationRepository;
import by.bsuir.medcheck.server.repository.UserProfileRepository;
import by.bsuir.medcheck.server.repository.UserRepository;
import by.bsuir.medcheck.server.repository.hibernate.HibernateActiveSubstanceRepository;
import by.bsuir.medcheck.server.repository.hibernate.HibernateAuditLogRepository;
import by.bsuir.medcheck.server.repository.hibernate.HibernateCheckRepository;
import by.bsuir.medcheck.server.repository.hibernate.HibernateDrugRepository;
import by.bsuir.medcheck.server.repository.hibernate.HibernateInteractionRepository;
import by.bsuir.medcheck.server.repository.hibernate.HibernateInteractionSourceRepository;
import by.bsuir.medcheck.server.repository.hibernate.HibernateRoleRepository;
import by.bsuir.medcheck.server.repository.hibernate.HibernateUserMedicationRepository;
import by.bsuir.medcheck.server.repository.hibernate.HibernateUserProfileRepository;
import by.bsuir.medcheck.server.repository.hibernate.HibernateUserRepository;
import by.bsuir.medcheck.server.security.BCryptPasswordHasher;
import by.bsuir.medcheck.server.security.InMemoryTokenSessionService;
import by.bsuir.medcheck.server.security.PasswordHasher;
import by.bsuir.medcheck.server.security.TokenSessionService;
import by.bsuir.medcheck.server.service.AdminService;
import by.bsuir.medcheck.server.service.AuditService;
import by.bsuir.medcheck.server.service.CheckHistoryService;
import by.bsuir.medcheck.server.service.DemoDataBootstrapper;
import by.bsuir.medcheck.server.service.DrugCatalogService;
import by.bsuir.medcheck.server.service.InteractionAnalysisService;
import by.bsuir.medcheck.server.service.UserMedicationService;
import by.bsuir.medcheck.server.service.UserService;

public class ServerContext implements AutoCloseable {

    private final HibernateSessionManager sessionManager;
    private final TokenSessionService tokenSessionService;
    private final RequestDispatcher requestDispatcher;

    public ServerContext(ServerConfig config) {
        this.sessionManager = new HibernateSessionManager(config);

        RoleRepository roleRepository = new HibernateRoleRepository(sessionManager);
        UserRepository userRepository = new HibernateUserRepository(sessionManager);
        UserProfileRepository userProfileRepository = new HibernateUserProfileRepository(sessionManager);
        ActiveSubstanceRepository substanceRepository = new HibernateActiveSubstanceRepository(sessionManager);
        DrugRepository drugRepository = new HibernateDrugRepository(sessionManager);
        UserMedicationRepository userMedicationRepository = new HibernateUserMedicationRepository(sessionManager);
        InteractionRepository interactionRepository = new HibernateInteractionRepository(sessionManager);
        InteractionSourceRepository sourceRepository = new HibernateInteractionSourceRepository(sessionManager);
        CheckRepository checkRepository = new HibernateCheckRepository(sessionManager);
        AuditLogRepository auditLogRepository = new HibernateAuditLogRepository(sessionManager);

        PasswordHasher passwordHasher = new BCryptPasswordHasher();
        this.tokenSessionService = new InMemoryTokenSessionService();
        AuditService auditService = new AuditService(auditLogRepository, userRepository);

        DemoDataBootstrapper bootstrapper = new DemoDataBootstrapper(
                sessionManager, roleRepository, userRepository, userProfileRepository, passwordHasher
        );
        bootstrapper.ensureDemoAccountsExist();

        UserService userService = new UserService(
                sessionManager, userRepository, userProfileRepository, roleRepository,
                passwordHasher, tokenSessionService, auditService
        );
        DrugCatalogService drugCatalogService = new DrugCatalogService(sessionManager, drugRepository);
        UserMedicationService userMedicationService = new UserMedicationService(
                sessionManager, userMedicationRepository, userRepository, drugRepository
        );
        InteractionAnalysisService interactionAnalysisService = new InteractionAnalysisService(
                sessionManager, userRepository, drugRepository, userMedicationRepository,
                interactionRepository, checkRepository, config.getCatalogVersion()
        );
        CheckHistoryService checkHistoryService = new CheckHistoryService(sessionManager, checkRepository);
        AdminService adminService = new AdminService(
                sessionManager, substanceRepository, drugRepository, interactionRepository,
                sourceRepository, auditLogRepository, auditService
        );

        CommandHandlerFactory handlerFactory = new CommandHandlerFactory(
                config.getCatalogVersion(),
                userService,
                drugCatalogService,
                userMedicationService,
                interactionAnalysisService,
                checkHistoryService,
                adminService
        );

        this.requestDispatcher = new RequestDispatcher(handlerFactory, tokenSessionService);
    }

    public RequestDispatcher getRequestDispatcher() {
        return requestDispatcher;
    }

    public TokenSessionService getTokenSessionService() {
        return tokenSessionService;
    }

    @Override
    public void close() {
        sessionManager.close();
    }
}