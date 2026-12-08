package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.common.dto.DrugDto;
import by.bsuir.medcheck.common.exception.EntityNotFoundException;
import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.persistence.TransactionManager;
import by.bsuir.medcheck.server.repository.DrugRepository;
import by.bsuir.medcheck.server.service.mapper.DtoMapper;
import by.bsuir.medcheck.server.validation.InputValidator;

import java.util.List;
import java.util.Objects;

public class DrugCatalogService {

    private final TransactionManager txManager;
    private final DrugRepository drugRepository;

    public DrugCatalogService(TransactionManager txManager, DrugRepository drugRepository) {
        this.txManager = Objects.requireNonNull(txManager);
        this.drugRepository = Objects.requireNonNull(drugRepository);
    }

    public List<DrugDto> searchActiveDrugs(String query) {
        String normalized = query != null ? query.trim() : "";
        return txManager.inReadOnlyTransaction(() ->
                drugRepository.searchActiveByBrandOrInn(normalized).stream()
                        .map(DtoMapper::toDrugDto)
                        .toList()
        );
    }

    public DrugDto getDrugDetails(Long drugId) {
        InputValidator.requirePositiveId(drugId, "drugId");
        return txManager.inReadOnlyTransaction(() -> {
            Drug drug = drugRepository.findByIdWithSubstances(drugId)
                    .orElseThrow(() -> new EntityNotFoundException("Препарат не найден: id=" + drugId));
            if (drug.getStatus() != EntityStatus.ACTIVE) {
                throw new EntityNotFoundException("Препарат неактивен или удалён из каталога");
            }
            return DtoMapper.toDrugDto(drug);
        });
    }
}