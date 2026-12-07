package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.common.dto.InteractionRuleDto;
import by.bsuir.medcheck.common.dto.SaveInteractionRequest;
import by.bsuir.medcheck.common.exception.ValidationException;
import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.common.model.RoleCode;
import by.bsuir.medcheck.common.model.SeverityLevel;
import by.bsuir.medcheck.server.domain.entity.ActiveSubstance;
import by.bsuir.medcheck.server.domain.entity.Interaction;
import by.bsuir.medcheck.server.domain.entity.InteractionSource;
import by.bsuir.medcheck.server.repository.ActiveSubstanceRepository;
import by.bsuir.medcheck.server.repository.AuditLogRepository;
import by.bsuir.medcheck.server.repository.DrugRepository;
import by.bsuir.medcheck.server.repository.InteractionRepository;
import by.bsuir.medcheck.server.repository.InteractionSourceRepository;
import by.bsuir.medcheck.server.security.UserPrincipal;
import by.bsuir.medcheck.server.testutil.DirectTransactionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private ActiveSubstanceRepository substanceRepository;
    @Mock
    private DrugRepository drugRepository;
    @Mock
    private InteractionRepository interactionRepository;
    @Mock
    private InteractionSourceRepository sourceRepository;
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private AuditService auditService;

    private AdminService adminService;
    private UserPrincipal admin;

    @BeforeEach
    void setUp() {
        adminService = new AdminService(
                new DirectTransactionManager(),
                substanceRepository,
                drugRepository,
                interactionRepository,
                sourceRepository,
                auditLogRepository,
                auditService
        );
        admin = new UserPrincipal(99L, "admin", RoleCode.ADMIN);
    }

    @Test
    void shouldStoreInteractionInCanonicalOrderAndWriteAuditLog() {
        ActiveSubstance sub2 = new ActiveSubstance();
        sub2.setId(2L);
        sub2.setInnName("Варфарин");

        ActiveSubstance sub8 = new ActiveSubstance();
        sub8.setId(8L);
        sub8.setInnName("Клопидогрел");

        InteractionSource src = new InteractionSource();
        src.setId(1L);
        src.setName("Тестовый источник");
        src.setVersion("v1.0");

        when(substanceRepository.findById(2L)).thenReturn(Optional.of(sub2));
        when(substanceRepository.findById(8L)).thenReturn(Optional.of(sub8));
        when(interactionRepository.findByCanonicalPair(2L, 8L)).thenReturn(Optional.empty());
        when(sourceRepository.findById(1L)).thenReturn(Optional.of(src));
        when(interactionRepository.save(any(Interaction.class))).thenAnswer(inv -> {
            Interaction i = inv.getArgument(0);
            i.setId(15L);
            return i;
        });

        // Передаём substanceAId=8 > substanceBId=2 специально для проверки нормализации порядка
        SaveInteractionRequest req = new SaveInteractionRequest(
                null,
                8L,
                2L,
                SeverityLevel.MAJOR,
                "Повышенный риск кровотечений",
                "Необходим контроль специалиста",
                EntityStatus.ACTIVE,
                List.of(1L)
        );

        InteractionRuleDto saved = adminService.saveInteraction(admin, req);

        assertEquals(2L, saved.substanceAId());
        assertEquals(8L, saved.substanceBId());

        ArgumentCaptor<Interaction> captor = ArgumentCaptor.forClass(Interaction.class);
        verify(interactionRepository).save(captor.capture());
        assertTrue(captor.getValue().getSubstanceA().getId() < captor.getValue().getSubstanceB().getId());

        verify(auditService).log(eq(99L), eq("ADMIN_CREATE_INTERACTION"), eq("INTERACTION"), eq(15L), anyString());
    }

    @Test
    void shouldRejectSelfInteractionRule() {
        SaveInteractionRequest req = new SaveInteractionRequest(
                null, 5L, 5L, SeverityLevel.MINOR, "Desc", "Rec", EntityStatus.ACTIVE, List.of()
        );
        assertThrows(ValidationException.class, () -> adminService.saveInteraction(admin, req));
    }
}