package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.common.dto.CheckReportDto;
import by.bsuir.medcheck.common.dto.CheckResultItemDto;
import by.bsuir.medcheck.common.exception.BusinessRuleException;
import by.bsuir.medcheck.common.exception.EntityNotFoundException;
import by.bsuir.medcheck.common.exception.ErrorCode;
import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.CheckStatus;
import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.common.model.RoleCode;
import by.bsuir.medcheck.common.model.SeverityLevel;
import by.bsuir.medcheck.server.domain.entity.ActiveSubstance;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.domain.entity.DrugSubstance;
import by.bsuir.medcheck.server.domain.entity.Interaction;
import by.bsuir.medcheck.server.domain.entity.InteractionCheck;
import by.bsuir.medcheck.server.domain.entity.InteractionSource;
import by.bsuir.medcheck.server.domain.entity.Role;
import by.bsuir.medcheck.server.domain.entity.User;
import by.bsuir.medcheck.server.domain.entity.UserMedication;
import by.bsuir.medcheck.server.repository.CheckRepository;
import by.bsuir.medcheck.server.repository.DrugRepository;
import by.bsuir.medcheck.server.repository.InteractionRepository;
import by.bsuir.medcheck.server.repository.UserMedicationRepository;
import by.bsuir.medcheck.server.repository.UserRepository;
import by.bsuir.medcheck.server.testutil.DirectTransactionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InteractionAnalysisServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private DrugRepository drugRepository;
    @Mock
    private UserMedicationRepository userMedicationRepository;
    @Mock
    private InteractionRepository interactionRepository;
    @Mock
    private CheckRepository checkRepository;

    private InteractionAnalysisService service;
    private User testUser;

    private ActiveSubstance asa;
    private ActiveSubstance warfarin;
    private ActiveSubstance paracetamol;
    private ActiveSubstance loratadine;

    @BeforeEach
    void setUp() {
        service = new InteractionAnalysisService(
                new DirectTransactionManager(),
                userRepository,
                drugRepository,
                userMedicationRepository,
                interactionRepository,
                checkRepository,
                "v1.0-edu-test"
        );

        Role role = new Role();
        role.setId(1L);
        role.setCode(RoleCode.USER);

        testUser = new User();
        testUser.setId(10L);
        testUser.setLogin("demo");
        testUser.setRole(role);
        testUser.setStatus(EntityStatus.ACTIVE);

        asa = substance(1L, "Ацетилсалициловая кислота");
        warfarin = substance(2L, "Варфарин");
        paracetamol = substance(4L, "Парацетамол");
        loratadine = substance(10L, "Лоратадин");
    }

    @Test
    void shouldFindInteractionRegardlessOfPairOrderAndNeverAutoAddDrug() {
        Drug aspirin = drug(1L, "Аспирин Кардио", EntityStatus.ACTIVE, asa);
        Drug warfarinDrug = drug(3L, "Варфарин Никомед", EntityStatus.ACTIVE, warfarin);
        UserMedication currentWarfarin = userMed(100L, testUser, warfarinDrug);

        Interaction rule = interaction(1L, asa, warfarin, SeverityLevel.CONTRAINDICATED,
                "Риск кровотечений", "Консультация врача");

        when(userRepository.findById(10L)).thenReturn(Optional.of(testUser));
        when(drugRepository.findByIdWithSubstances(1L)).thenReturn(Optional.of(aspirin));
        when(userMedicationRepository.findAllByUserIdWithDrugsAndSubstances(10L))
                .thenReturn(List.of(currentWarfarin));
        when(interactionRepository.findActiveBySubstanceIds(anyCollection()))
                .thenReturn(List.of(rule));
        stubSaveCheck();

        CheckReportDto report = service.checkNewDrug(10L, 1L);

        assertEquals(CheckStatus.COMPLETED, report.getStatus());
        assertEquals(1, report.getResults().size());
        CheckResultItemDto finding = report.getResults().get(0);
        assertEquals(AnalysisResultType.INTERACTION, finding.resultType());
        assertEquals(SeverityLevel.CONTRAINDICATED, finding.severity());
        assertEquals("Варфарин Никомед", finding.relatedDrugName());
        assertTrue(finding.source().contains("Учебный источник"));

        // Проверяем, что новый препарат НЕ добавляется автоматически в список пользователя
        verify(userMedicationRepository, never()).save(any());
        verify(checkRepository, times(1)).save(any(InteractionCheck.class));
    }

    @Test
    void shouldReturnNoInteractionNoticeWhenRuleNotFoundInsteadOfSafe() {
        Drug claritin = drug(11L, "Кларитин", EntityStatus.ACTIVE, loratadine);
        Drug panadol = drug(5L, "Панадол", EntityStatus.ACTIVE, paracetamol);

        when(userRepository.findById(10L)).thenReturn(Optional.of(testUser));
        when(drugRepository.findByIdWithSubstances(11L)).thenReturn(Optional.of(claritin));
        when(userMedicationRepository.findAllByUserIdWithDrugsAndSubstances(10L))
                .thenReturn(List.of(userMed(101L, testUser, panadol)));
        when(interactionRepository.findActiveBySubstanceIds(anyCollection()))
                .thenReturn(List.of());
        stubSaveCheck();

        CheckReportDto report = service.checkNewDrug(10L, 11L);

        assertEquals(1, report.getResults().size());
        CheckResultItemDto finding = report.getResults().get(0);
        assertEquals(AnalysisResultType.NO_INTERACTION_FOUND, finding.resultType());
        assertNull(finding.severity());
        assertTrue(finding.description().contains("не найдено"));
        assertTrue(finding.recommendation().contains("не является гарантией безопасности"));
    }

    @Test
    void shouldDetectDuplicateInnAcrossDifferentBrandNames() {
        Drug thromboAss = drug(2L, "Тромбо АСС", EntityStatus.ACTIVE, asa);
        Drug aspirinCardio = drug(1L, "Аспирин Кардио", EntityStatus.ACTIVE, asa);

        when(userRepository.findById(10L)).thenReturn(Optional.of(testUser));
        when(drugRepository.findByIdWithSubstances(2L)).thenReturn(Optional.of(thromboAss));
        when(userMedicationRepository.findAllByUserIdWithDrugsAndSubstances(10L))
                .thenReturn(List.of(userMed(102L, testUser, aspirinCardio)));
        when(interactionRepository.findActiveBySubstanceIds(anyCollection()))
                .thenReturn(List.of());
        stubSaveCheck();

        CheckReportDto report = service.checkNewDrug(10L, 2L);

        assertTrue(report.getResults().stream()
                .anyMatch(r -> r.resultType() == AnalysisResultType.DUPLICATE_SUBSTANCE
                        && "Ацетилсалициловая кислота".equals(r.substances())
                        && "Аспирин Кардио".equals(r.relatedDrugName())));
        assertTrue(report.getResults().stream()
                .anyMatch(r -> r.resultType() == AnalysisResultType.NO_INTERACTION_FOUND));
    }

    @Test
    void shouldCheckCombinedDrugAndDeduplicateSameInteractionAcrossMultipleMedications() {
        Drug citramon = drug(6L, "Цитрамон П", EntityStatus.ACTIVE, asa, paracetamol);
        Drug aspirinCardio = drug(1L, "Аспирин Кардио", EntityStatus.ACTIVE, asa);
        Drug warfarin1 = drug(3L, "Варфарин Никомед", EntityStatus.ACTIVE, warfarin);
        Drug warfarin2 = drug(30L, "Варфарин Тест-2", EntityStatus.ACTIVE, warfarin);

        Interaction asaWarfarin = interaction(1L, asa, warfarin, SeverityLevel.CONTRAINDICATED,
                "Кровотечение", "Врач");
        Interaction paraWarfarin = interaction(4L, warfarin, paracetamol, SeverityLevel.MODERATE,
                "Усиление МНО", "Контроль");

        when(userRepository.findById(10L)).thenReturn(Optional.of(testUser));
        when(drugRepository.findByIdWithSubstances(6L)).thenReturn(Optional.of(citramon));
        when(userMedicationRepository.findAllByUserIdWithDrugsAndSubstances(10L))
                .thenReturn(List.of(
                        userMed(101L, testUser, aspirinCardio),
                        userMed(102L, testUser, warfarin1),
                        userMed(103L, testUser, warfarin2)
                ));
        when(interactionRepository.findActiveBySubstanceIds(anyCollection()))
                .thenReturn(List.of(asaWarfarin, paraWarfarin));
        stubSaveCheck();

        CheckReportDto report = service.checkNewDrug(10L, 6L);

        long interactionCount = report.getResults().stream()
                .filter(r -> r.resultType() == AnalysisResultType.INTERACTION)
                .count();
        long duplicateCount = report.getResults().stream()
                .filter(r -> r.resultType() == AnalysisResultType.DUPLICATE_SUBSTANCE)
                .count();

        // Ровно 2 уникальных правила взаимодействия (без повтора через warfarin1 и warfarin2) + 1 дубль МНН с Аспирин Кардио
        assertEquals(2, interactionCount);
        assertEquals(1, duplicateCount);
    }

    @Test
    void shouldFailWhenUserMedicationListIsEmpty() {
        Drug aspirin = drug(1L, "Аспирин Кардио", EntityStatus.ACTIVE, asa);

        when(userRepository.findById(10L)).thenReturn(Optional.of(testUser));
        when(drugRepository.findByIdWithSubstances(1L)).thenReturn(Optional.of(aspirin));
        when(userMedicationRepository.findAllByUserIdWithDrugsAndSubstances(10L)).thenReturn(List.of());

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.checkNewDrug(10L, 1L));
        assertEquals(ErrorCode.EMPTY_MEDICATION_LIST, ex.getErrorCode());
        verify(checkRepository, never()).save(any());
    }

    @Test
    void shouldFailWhenNewDrugHasNoSubstances() {
        Drug noInn = drug(12L, "Тест-Препарат без МНН", EntityStatus.ACTIVE);

        when(userRepository.findById(10L)).thenReturn(Optional.of(testUser));
        when(drugRepository.findByIdWithSubstances(12L)).thenReturn(Optional.of(noInn));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.checkNewDrug(10L, 12L));
        assertEquals(ErrorCode.INSUFFICIENT_DATA, ex.getErrorCode());
        verify(checkRepository, never()).save(any());
    }

    @Test
    void shouldFailWhenNewDrugAlreadyInUserListWithoutCreatingCheck() {
        Drug aspirin = drug(1L, "Аспирин Кардио", EntityStatus.ACTIVE, asa);

        when(userRepository.findById(10L)).thenReturn(Optional.of(testUser));
        when(drugRepository.findByIdWithSubstances(1L)).thenReturn(Optional.of(aspirin));
        when(userMedicationRepository.findAllByUserIdWithDrugsAndSubstances(10L))
                .thenReturn(List.of(userMed(100L, testUser, aspirin)));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.checkNewDrug(10L, 1L));
        assertEquals(ErrorCode.ALREADY_IN_LIST, ex.getErrorCode());
        verify(checkRepository, never()).save(any());
    }

    @Test
    void shouldFailWhenNewDrugDoesNotExistOrIsInactive() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(testUser));
        when(drugRepository.findByIdWithSubstances(999L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.checkNewDrug(10L, 999L));

        Drug inactive = drug(50L, "Архивный", EntityStatus.INACTIVE, asa);
        when(drugRepository.findByIdWithSubstances(50L)).thenReturn(Optional.of(inactive));
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.checkNewDrug(10L, 50L));
        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
    }

    private void stubSaveCheck() {
        when(checkRepository.save(any(InteractionCheck.class))).thenAnswer(inv -> {
            InteractionCheck check = inv.getArgument(0);
            check.setId(777L);
            if (check.getCheckedAt() == null) {
                check.setCheckedAt(Instant.now());
            }
            return check;
        });
    }

    private ActiveSubstance substance(long id, String inn) {
        ActiveSubstance s = new ActiveSubstance();
        s.setId(id);
        s.setInnName(inn);
        return s;
    }

    private Drug drug(long id, String brand, EntityStatus status, ActiveSubstance... substances) {
        Drug d = new Drug();
        d.setId(id);
        d.setBrandName(brand);
        d.setDosageForm("Таблетки");
        d.setStrength("100 мг");
        d.setStatus(status);
        Set<DrugSubstance> links = new LinkedHashSet<>();
        for (ActiveSubstance s : substances) {
            links.add(new DrugSubstance(d, s, new BigDecimal("100.00"), "мг"));
        }
        d.clearAndAddSubstances(links);
        return d;
    }

    private UserMedication userMed(long id, User user, Drug drug) {
        UserMedication um = new UserMedication();
        um.setId(id);
        um.setUser(user);
        um.setDrug(drug);
        return um;
    }

    private Interaction interaction(
            long id,
            ActiveSubstance a,
            ActiveSubstance b,
            SeverityLevel severity,
            String desc,
            String rec) {
        InteractionSource src = new InteractionSource();
        src.setId(1L);
        src.setName("Учебный источник");
        src.setVersion("v1.0");

        Interaction i = new Interaction();
        i.setId(id);
        i.setSubstanceA(a.getId() < b.getId() ? a : b);
        i.setSubstanceB(a.getId() < b.getId() ? b : a);
        i.setSeverity(severity);
        i.setDescription(desc);
        i.setRecommendation(rec);
        i.setStatus(EntityStatus.ACTIVE);
        i.setSources(Set.of(src));
        return i;
    }
}