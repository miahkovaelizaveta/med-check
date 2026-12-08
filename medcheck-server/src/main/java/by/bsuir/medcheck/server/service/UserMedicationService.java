package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.common.dto.AddUserMedicationRequest;
import by.bsuir.medcheck.common.dto.UserMedicationDto;
import by.bsuir.medcheck.common.exception.AccessDeniedException;
import by.bsuir.medcheck.common.exception.BusinessRuleException;
import by.bsuir.medcheck.common.exception.EntityNotFoundException;
import by.bsuir.medcheck.common.exception.ErrorCode;
import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.domain.entity.User;
import by.bsuir.medcheck.server.domain.entity.UserMedication;
import by.bsuir.medcheck.server.persistence.TransactionManager;
import by.bsuir.medcheck.server.repository.DrugRepository;
import by.bsuir.medcheck.server.repository.UserMedicationRepository;
import by.bsuir.medcheck.server.repository.UserRepository;
import by.bsuir.medcheck.server.service.mapper.DtoMapper;
import by.bsuir.medcheck.server.validation.InputValidator;

import java.util.List;
import java.util.Objects;

public class UserMedicationService {

    private final TransactionManager txManager;
    private final UserMedicationRepository userMedicationRepository;
    private final UserRepository userRepository;
    private final DrugRepository drugRepository;

    public UserMedicationService(
            TransactionManager txManager,
            UserMedicationRepository userMedicationRepository,
            UserRepository userRepository,
            DrugRepository drugRepository) {
        this.txManager = Objects.requireNonNull(txManager);
        this.userMedicationRepository = Objects.requireNonNull(userMedicationRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.drugRepository = Objects.requireNonNull(drugRepository);
    }

    public List<UserMedicationDto> getUserMedications(Long userId) {
        InputValidator.requirePositiveId(userId, "userId");
        return txManager.inReadOnlyTransaction(() ->
                userMedicationRepository.findAllByUserIdWithDrugsAndSubstances(userId).stream()
                        .map(DtoMapper::toUserMedicationDto)
                        .toList()
        );
    }

    public UserMedicationDto addMedication(Long userId, AddUserMedicationRequest request) {
        InputValidator.requirePositiveId(userId, "userId");
        InputValidator.requireNonNull(request, "request");
        Long drugId = InputValidator.requirePositiveId(request.drugId(), "drugId");

        return txManager.inTransaction(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new EntityNotFoundException("Пользователь не найден"));
            Drug drug = drugRepository.findByIdWithSubstances(drugId)
                    .orElseThrow(() -> new EntityNotFoundException("Препарат не найден в каталоге"));
            if (drug.getStatus() != EntityStatus.ACTIVE) {
                throw new BusinessRuleException(ErrorCode.VALIDATION_ERROR, "Нельзя добавить неактивный препарат");
            }
            if (userMedicationRepository.existsByUserIdAndDrugId(userId, drugId)) {
                throw new BusinessRuleException(
                        ErrorCode.ALREADY_IN_LIST,
                        "Препарат '" + drug.getBrandName() + "' уже находится в вашем текущем списке"
                );
            }

            UserMedication medication = new UserMedication();
            medication.setUser(user);
            medication.setDrug(drug);
            medication.setDosageText(InputValidator.trimToNull(request.dosageText()));
            medication.setInstructionsText(InputValidator.trimToNull(request.instructionsText()));

            userMedicationRepository.save(medication);
            return DtoMapper.toUserMedicationDto(medication);
        });
    }

    public void removeMedication(Long userId, Long userMedicationId) {
        InputValidator.requirePositiveId(userId, "userId");
        InputValidator.requirePositiveId(userMedicationId, "userMedicationId");

        txManager.inTransaction(() -> {
            UserMedication medication = userMedicationRepository.findById(userMedicationId)
                    .orElseThrow(() -> new EntityNotFoundException("Запись в списке препаратов не найдена"));
            if (!medication.getUser().getId().equals(userId)) {
                throw new AccessDeniedException("Недостаточно прав для удаления чужой записи списка препаратов");
            }
            userMedicationRepository.delete(medication);
        });
    }
}