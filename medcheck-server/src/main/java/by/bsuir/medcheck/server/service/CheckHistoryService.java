package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.common.dto.CheckItemDto;
import by.bsuir.medcheck.common.dto.CheckReportDto;
import by.bsuir.medcheck.common.dto.CheckResultItemDto;
import by.bsuir.medcheck.common.dto.CheckSummaryDto;
import by.bsuir.medcheck.common.exception.AccessDeniedException;
import by.bsuir.medcheck.common.exception.EntityNotFoundException;
import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.SeverityLevel;
import by.bsuir.medcheck.server.domain.entity.CheckResult;
import by.bsuir.medcheck.server.domain.entity.InteractionCheck;
import by.bsuir.medcheck.server.persistence.TransactionManager;
import by.bsuir.medcheck.server.repository.CheckRepository;
import by.bsuir.medcheck.server.validation.InputValidator;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class CheckHistoryService {

    private final TransactionManager txManager;
    private final CheckRepository checkRepository;

    public CheckHistoryService(TransactionManager txManager, CheckRepository checkRepository) {
        this.txManager = Objects.requireNonNull(txManager);
        this.checkRepository = Objects.requireNonNull(checkRepository);
    }

    public List<CheckSummaryDto> getHistory(Long userId) {
        InputValidator.requirePositiveId(userId, "userId");
        return txManager.inReadOnlyTransaction(() -> {
            List<InteractionCheck> checks = checkRepository.findAllByUserIdOrderByCheckedAtDesc(userId);
            return checks.stream()
                    .map(check -> {
                        InteractionCheck full = checkRepository
                                .findByIdAndUserIdWithDetails(check.getId(), userId)
                                .orElse(check);
                        return toSummaryDto(full);
                    })
                    .toList();
        });
    }

    public CheckReportDto getCheckDetails(Long userId, Long checkId) {
        InputValidator.requirePositiveId(userId, "userId");
        InputValidator.requirePositiveId(checkId, "checkId");

        return txManager.inReadOnlyTransaction(() -> {
            Optional<InteractionCheck> ownedCheck = checkRepository.findByIdAndUserIdWithDetails(checkId, userId);
            if (ownedCheck.isEmpty()) {
                if (checkRepository.findById(checkId).isPresent()) {
                    throw new AccessDeniedException("Доступ к чужой истории проверок запрещён");
                }
                throw new EntityNotFoundException("Запись проверки не найдена: id=" + checkId);
            }
            return toReportDto(ownedCheck.get());
        });
    }

    private CheckSummaryDto toSummaryDto(InteractionCheck check) {
        List<CheckResult> results = check.getResults();
        int findingsCount = (int) results.stream()
                .filter(r -> r.getResultType() == AnalysisResultType.INTERACTION
                        || r.getResultType() == AnalysisResultType.DUPLICATE_SUBSTANCE)
                .count();

        SeverityLevel highestSeverity = results.stream()
                .map(CheckResult::getSeveritySnapshot)
                .filter(Objects::nonNull)
                .max(Comparator.comparingInt(Enum::ordinal))
                .orElse(null);

        boolean hasDuplicates = results.stream()
                .anyMatch(r -> r.getResultType() == AnalysisResultType.DUPLICATE_SUBSTANCE);

        return new CheckSummaryDto(
                check.getId(),
                check.getNewDrug().getId(),
                check.getNewDrugNameSnapshot(),
                check.getCheckedAt(),
                check.getCatalogVersion(),
                check.getStatus(),
                findingsCount,
                highestSeverity,
                hasDuplicates
        );
    }

    private CheckReportDto toReportDto(InteractionCheck check) {
        List<CheckItemDto> items = check.getItems().stream()
                .map(i -> new CheckItemDto(
                        i.getDrug().getId(),
                        i.getItemRole().name(),
                        i.getDrugNameSnapshot()
                ))
                .toList();

        List<CheckResultItemDto> results = check.getResults().stream()
                .map(r -> new CheckResultItemDto(
                        r.getResultType(),
                        r.getSeveritySnapshot(),
                        r.getRelatedDrug() != null ? r.getRelatedDrug().getId() : null,
                        r.getRelatedDrugNameSnapshot(),
                        r.getSubstancesSnapshot(),
                        r.getDescriptionSnapshot(),
                        r.getRecommendationSnapshot(),
                        r.getSourceSnapshot()
                ))
                .toList();

        return CheckReportDto.builder()
                .checkId(check.getId())
                .newDrugId(check.getNewDrug().getId())
                .newDrugName(check.getNewDrugNameSnapshot())
                .checkedAt(check.getCheckedAt())
                .catalogVersion(check.getCatalogVersion())
                .status(check.getStatus())
                .disclaimer(InteractionAnalysisService.INFORMATIONAL_DISCLAIMER)
                .items(items)
                .results(results)
                .groupedFindings(InteractionAnalysisService.groupFindingsByMedication(results))
                .build();
    }
}