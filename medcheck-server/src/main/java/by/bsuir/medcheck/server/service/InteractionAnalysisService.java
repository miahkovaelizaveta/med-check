package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.common.dto.CheckItemDto;
import by.bsuir.medcheck.common.dto.CheckReportDto;
import by.bsuir.medcheck.common.dto.CheckResultItemDto;
import by.bsuir.medcheck.common.dto.MedicationFindingGroupDto;
import by.bsuir.medcheck.common.exception.BusinessRuleException;
import by.bsuir.medcheck.common.exception.EntityNotFoundException;
import by.bsuir.medcheck.common.exception.ErrorCode;
import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.CheckStatus;
import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.server.domain.entity.CheckItem;
import by.bsuir.medcheck.server.domain.entity.CheckItemRole;
import by.bsuir.medcheck.server.domain.entity.CheckResult;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.domain.entity.DrugSubstance;
import by.bsuir.medcheck.server.domain.entity.Interaction;
import by.bsuir.medcheck.server.domain.entity.InteractionCheck;
import by.bsuir.medcheck.server.domain.entity.User;
import by.bsuir.medcheck.server.domain.entity.UserMedication;
import by.bsuir.medcheck.server.persistence.TransactionManager;
import by.bsuir.medcheck.server.repository.CheckRepository;
import by.bsuir.medcheck.server.repository.DrugRepository;
import by.bsuir.medcheck.server.repository.InteractionRepository;
import by.bsuir.medcheck.server.repository.UserMedicationRepository;
import by.bsuir.medcheck.server.repository.UserRepository;
import by.bsuir.medcheck.server.service.analysis.AnalysisContext;
import by.bsuir.medcheck.server.service.analysis.AnalysisFinding;
import by.bsuir.medcheck.server.service.analysis.AnalysisStrategy;
import by.bsuir.medcheck.server.service.analysis.DuplicateSubstanceStrategy;
import by.bsuir.medcheck.server.service.analysis.InsufficientDataFinding;
import by.bsuir.medcheck.server.service.analysis.InteractionRuleMatchingStrategy;
import by.bsuir.medcheck.server.service.analysis.NoInteractionFinding;
import by.bsuir.medcheck.server.validation.InputValidator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class InteractionAnalysisService {

    public static final String INFORMATIONAL_DISCLAIMER =
            "Результат носит исключительно справочно-информационный характер и не заменяет консультацию врача. "
                    + "Отсутствие записи в справочнике не гарантирует безопасность комбинации.";

    private final TransactionManager txManager;
    private final UserRepository userRepository;
    private final DrugRepository drugRepository;
    private final UserMedicationRepository userMedicationRepository;
    private final InteractionRepository interactionRepository;
    private final CheckRepository checkRepository;
    private final String catalogVersion;
    private final List<AnalysisStrategy> strategies;

    public InteractionAnalysisService(
            TransactionManager txManager,
            UserRepository userRepository,
            DrugRepository drugRepository,
            UserMedicationRepository userMedicationRepository,
            InteractionRepository interactionRepository,
            CheckRepository checkRepository,
            String catalogVersion) {
        this(
                txManager,
                userRepository,
                drugRepository,
                userMedicationRepository,
                interactionRepository,
                checkRepository,
                catalogVersion,
                List.of(new InteractionRuleMatchingStrategy(), new DuplicateSubstanceStrategy())
        );
    }

    public InteractionAnalysisService(
            TransactionManager txManager,
            UserRepository userRepository,
            DrugRepository drugRepository,
            UserMedicationRepository userMedicationRepository,
            InteractionRepository interactionRepository,
            CheckRepository checkRepository,
            String catalogVersion,
            List<AnalysisStrategy> strategies) {
        this.txManager = Objects.requireNonNull(txManager);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.drugRepository = Objects.requireNonNull(drugRepository);
        this.userMedicationRepository = Objects.requireNonNull(userMedicationRepository);
        this.interactionRepository = Objects.requireNonNull(interactionRepository);
        this.checkRepository = Objects.requireNonNull(checkRepository);
        this.catalogVersion = Objects.requireNonNull(catalogVersion);
        this.strategies = List.copyOf(strategies);
    }

    public CheckReportDto checkNewDrug(Long userId, Long newDrugId) {
        InputValidator.requirePositiveId(userId, "userId");
        InputValidator.requirePositiveId(newDrugId, "newDrugId");

        return txManager.inTransaction(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new EntityNotFoundException("Пользователь не найден"));

            Drug newDrug = drugRepository.findByIdWithSubstances(newDrugId)
                    .orElseThrow(() -> new EntityNotFoundException("Выбранный препарат не найден в каталоге"));

            if (newDrug.getStatus() != EntityStatus.ACTIVE) {
                throw new BusinessRuleException(
                        ErrorCode.VALIDATION_ERROR,
                        "Выбранный препарат деактивирован и недоступен для проверки"
                );
            }

            if (newDrug.getSubstances().isEmpty()) {
                throw new BusinessRuleException(
                        ErrorCode.INSUFFICIENT_DATA,
                        "У препарата '" + newDrug.getBrandName()
                                + "' отсутствуют действующие вещества (МНН) в справочнике. Проверка не может быть выполнена."
                );
            }

            List<UserMedication> currentMedications =
                    userMedicationRepository.findAllByUserIdWithDrugsAndSubstances(userId);

            if (currentMedications.isEmpty()) {
                throw new BusinessRuleException(
                        ErrorCode.EMPTY_MEDICATION_LIST,
                        "Ваш текущий список принимаемых препаратов пуст. Сравнение невозможно; добавьте хотя бы один препарат."
                );
            }

            boolean alreadyInList = currentMedications.stream()
                    .anyMatch(um -> um.getDrug().getId().equals(newDrugId));
            if (alreadyInList) {
                throw new BusinessRuleException(
                        ErrorCode.ALREADY_IN_LIST,
                        "Препарат '" + newDrug.getBrandName()
                                + "' уже входит в ваш текущий список. Повторная проверка для уже принимаемого препарата не требуется."
                );
            }

            Set<Long> allSubstanceIds = collectAllSubstanceIds(newDrug, currentMedications);
            List<Interaction> candidateRules = interactionRepository.findActiveBySubstanceIds(allSubstanceIds);
            AnalysisContext context = new AnalysisContext(newDrug, currentMedications, candidateRules);

            List<AnalysisFinding> findings = new ArrayList<>();
            for (AnalysisStrategy strategy : strategies) {
                findings.addAll(strategy.analyze(context));
            }

            // Отмечаем препараты из списка пользователя, для которых в справочнике нет МНН
            for (UserMedication um : currentMedications) {
                if (um.getDrug().getSubstances().isEmpty()) {
                    findings.add(new InsufficientDataFinding(
                            um.getDrug(),
                            "У препарата '" + um.getDrug().getBrandName()
                                    + "' из вашего списка не указаны действующие вещества (МНН), сопоставление по нему неполное."
                    ));
                }
            }

            boolean hasInteraction = findings.stream()
                    .anyMatch(f -> f.getResultType() == AnalysisResultType.INTERACTION);
            if (!hasInteraction) {
                findings.add(new NoInteractionFinding(catalogVersion));
            }

            InteractionCheck check = persistCheckSnapshot(user, newDrug, currentMedications, findings);
            return buildReportDto(check, findings);
        });
    }

    private Set<Long> collectAllSubstanceIds(Drug newDrug, List<UserMedication> currentMedications) {
        Set<Long> ids = new LinkedHashSet<>();
        for (DrugSubstance ds : newDrug.getSubstances()) {
            ids.add(ds.getSubstance().getId());
        }
        for (UserMedication um : currentMedications) {
            for (DrugSubstance ds : um.getDrug().getSubstances()) {
                ids.add(ds.getSubstance().getId());
            }
        }
        return ids;
    }

    private InteractionCheck persistCheckSnapshot(
            User user,
            Drug newDrug,
            List<UserMedication> currentMedications,
            List<AnalysisFinding> findings) {
        InteractionCheck check = new InteractionCheck();
        check.setUser(user);
        check.setNewDrug(newDrug);
        check.setNewDrugNameSnapshot(formatDrugTitle(newDrug));
        check.setCatalogVersion(catalogVersion);
        check.setStatus(CheckStatus.COMPLETED);

        CheckItem newDrugItem = new CheckItem();
        newDrugItem.setDrug(newDrug);
        newDrugItem.setItemRole(CheckItemRole.NEW_DRUG);
        newDrugItem.setDrugNameSnapshot(formatDrugTitle(newDrug));
        check.addItem(newDrugItem);

        for (UserMedication um : currentMedications) {
            CheckItem item = new CheckItem();
            item.setDrug(um.getDrug());
            item.setItemRole(CheckItemRole.CURRENT_MEDICATION);
            item.setDrugNameSnapshot(formatDrugTitle(um.getDrug()));
            check.addItem(item);
        }

        for (AnalysisFinding finding : findings) {
            check.addResult(finding.toCheckResultEntity());
        }

        return checkRepository.save(check);
    }

    private CheckReportDto buildReportDto(InteractionCheck check, List<AnalysisFinding> findings) {
        List<CheckItemDto> itemDtos = check.getItems().stream()
                .map(i -> new CheckItemDto(i.getDrug().getId(), i.getItemRole().name(), i.getDrugNameSnapshot()))
                .toList();

        List<CheckResultItemDto> resultDtos = findings.stream()
                .map(AnalysisFinding::toDto)
                .toList();

        List<MedicationFindingGroupDto> grouped = groupFindingsByMedication(resultDtos);

        return CheckReportDto.builder()
                .checkId(check.getId())
                .newDrugId(check.getNewDrug().getId())
                .newDrugName(check.getNewDrugNameSnapshot())
                .checkedAt(check.getCheckedAt())
                .catalogVersion(check.getCatalogVersion())
                .status(check.getStatus())
                .disclaimer(INFORMATIONAL_DISCLAIMER)
                .items(itemDtos)
                .results(resultDtos)
                .groupedFindings(grouped)
                .build();
    }

    public static List<MedicationFindingGroupDto> groupFindingsByMedication(List<CheckResultItemDto> results) {
        Map<String, List<CheckResultItemDto>> byMedName = new LinkedHashMap<>();
        Map<String, Long> medIds = new LinkedHashMap<>();

        for (CheckResultItemDto dto : results) {
            String key = dto.relatedDrugName() != null && !dto.relatedDrugName().isBlank()
                    ? dto.relatedDrugName()
                    : "Общий итог проверки";
            byMedName.computeIfAbsent(key, k -> new ArrayList<>()).add(dto);
            medIds.putIfAbsent(key, dto.relatedDrugId());
        }

        return byMedName.entrySet().stream()
                .map(entry -> new MedicationFindingGroupDto(
                        medIds.get(entry.getKey()),
                        entry.getKey(),
                        List.copyOf(entry.getValue())
                ))
                .collect(Collectors.toList());
    }

    private String formatDrugTitle(Drug drug) {
        return drug.getBrandName() + " (" + drug.getDosageForm() + ", " + drug.getStrength() + ")";
    }
}