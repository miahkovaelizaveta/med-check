package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.common.dto.ErrorResponse;
import by.bsuir.medcheck.common.dto.IdRequest;
import by.bsuir.medcheck.common.dto.SaveSubstanceRequest;
import by.bsuir.medcheck.common.exception.AccessDeniedException;
import by.bsuir.medcheck.common.exception.EntityNotFoundException;
import by.bsuir.medcheck.common.exception.ErrorCode;
import by.bsuir.medcheck.common.model.RoleCode;
import by.bsuir.medcheck.common.protocol.CommandType;
import by.bsuir.medcheck.common.protocol.ProtocolRequest;
import by.bsuir.medcheck.common.protocol.ProtocolResponse;
import by.bsuir.medcheck.server.domain.entity.InteractionCheck;
import by.bsuir.medcheck.server.domain.entity.User;
import by.bsuir.medcheck.server.domain.entity.UserMedication;
import by.bsuir.medcheck.server.handler.CommandHandlerFactory;
import by.bsuir.medcheck.server.handler.RequestDispatcher;
import by.bsuir.medcheck.server.repository.ActiveSubstanceRepository;
import by.bsuir.medcheck.server.repository.AuditLogRepository;
import by.bsuir.medcheck.server.repository.CheckRepository;
import by.bsuir.medcheck.server.repository.DrugRepository;
import by.bsuir.medcheck.server.repository.InteractionRepository;
import by.bsuir.medcheck.server.repository.InteractionSourceRepository;
import by.bsuir.medcheck.server.repository.UserMedicationRepository;
import by.bsuir.medcheck.server.repository.UserRepository;
import by.bsuir.medcheck.server.security.InMemoryTokenSessionService;
import by.bsuir.medcheck.server.security.TokenSessionService;
import by.bsuir.medcheck.server.security.UserPrincipal;
import by.bsuir.medcheck.server.testutil.DirectTransactionManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthorizationAndAccessControlTest {

    @Mock
    private UserMedicationRepository userMedicationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DrugRepository drugRepository;
    @Mock
    private CheckRepository checkRepository;
    @Mock
    private ActiveSubstanceRepository substanceRepository;
    @Mock
    private InteractionRepository interactionRepository;
    @Mock
    private InteractionSourceRepository sourceRepository;
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private AuditService auditService;

    @Test
    void userCannotDeleteAnotherUsersMedication() {
        User owner = new User();
        owner.setId(2L);

        UserMedication med = new UserMedication();
        med.setId(50L);
        med.setUser(owner);

        when(userMedicationRepository.findById(50L)).thenReturn(Optional.of(med));

        UserMedicationService service = new UserMedicationService(
                new DirectTransactionManager(), userMedicationRepository, userRepository, drugRepository
        );

        assertThrows(AccessDeniedException.class, () -> service.removeMedication(1L, 50L));
        verify(userMedicationRepository, never()).delete(any());
    }

    @Test
    void userCannotReadAnotherUsersCheckDetails() {
        when(checkRepository.findByIdAndUserIdWithDetails(77L, 1L)).thenReturn(Optional.empty());
        when(checkRepository.findById(77L)).thenReturn(Optional.of(new InteractionCheck()));

        CheckHistoryService historyService = new CheckHistoryService(new DirectTransactionManager(), checkRepository);

        assertThrows(AccessDeniedException.class, () -> historyService.getCheckDetails(1L, 77L));

        when(checkRepository.findByIdAndUserIdWithDetails(88L, 1L)).thenReturn(Optional.empty());
        when(checkRepository.findById(88L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> historyService.getCheckDetails(1L, 88L));
    }

    @Test
    void userRoleCannotInvokeAdminService() {
        AdminService adminService = new AdminService(
                new DirectTransactionManager(),
                substanceRepository,
                drugRepository,
                interactionRepository,
                sourceRepository,
                auditLogRepository,
                auditService
        );

        UserPrincipal regularUser = new UserPrincipal(1L, "demo", RoleCode.USER);

        assertThrows(AccessDeniedException.class, () ->
                adminService.saveSubstance(regularUser, new SaveSubstanceRequest(null, "Тест", null)));
        assertThrows(AccessDeniedException.class, () ->
                adminService.deactivateInteraction(regularUser, 1L));
        assertThrows(AccessDeniedException.class, () ->
                adminService.getAuditLog(regularUser, 50));
    }

    @Test
    void requestDispatcherEnforcesAuthenticationAndAdminRole() {
        TokenSessionService sessionService = new InMemoryTokenSessionService();
        String userToken = sessionService.issueToken(new UserPrincipal(1L, "demo", RoleCode.USER));

        CommandHandlerFactory factory = new CommandHandlerFactory(
                "v1.0-edu-test",
                mock(UserService.class),
                mock(DrugCatalogService.class),
                mock(UserMedicationService.class),
                mock(InteractionAnalysisService.class),
                mock(CheckHistoryService.class),
                mock(AdminService.class)
        );
        RequestDispatcher dispatcher = new RequestDispatcher(factory, sessionService);

        ProtocolRequest unauthenticated = ProtocolRequest.builder(CommandType.GET_USER_MEDICATIONS)
                .requestId("r1")
                .build();
        ProtocolResponse<Object> unauthResp = dispatcher.dispatch(unauthenticated);
        assertFalse(unauthResp.isSuccess());
        ErrorResponse unauthErr = unauthResp.getError();
        assertEquals(ErrorCode.AUTHENTICATION_FAILED, unauthErr.getCode());

        ProtocolRequest userCallingAdmin = ProtocolRequest.builder(CommandType.ADMIN_LIST_DRUGS)
                .requestId("r2")
                .authToken(userToken)
                .payload(new IdRequest(1L))
                .build();
        ProtocolResponse<Object> forbiddenResp = dispatcher.dispatch(userCallingAdmin);
        assertFalse(forbiddenResp.isSuccess());
        assertEquals(ErrorCode.ACCESS_DENIED, forbiddenResp.getError().getCode());
    }
}