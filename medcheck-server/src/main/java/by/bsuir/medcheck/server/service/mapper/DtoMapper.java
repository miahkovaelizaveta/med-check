package by.bsuir.medcheck.server.service.mapper;

import by.bsuir.medcheck.common.dto.AuditLogDto;
import by.bsuir.medcheck.common.dto.DrugDto;
import by.bsuir.medcheck.common.dto.DrugSubstanceDto;
import by.bsuir.medcheck.common.dto.InteractionRuleDto;
import by.bsuir.medcheck.common.dto.InteractionSourceDto;
import by.bsuir.medcheck.common.dto.SubstanceDto;
import by.bsuir.medcheck.common.dto.UserMedicationDto;
import by.bsuir.medcheck.common.dto.UserProfileDto;
import by.bsuir.medcheck.server.domain.entity.ActiveSubstance;
import by.bsuir.medcheck.server.domain.entity.AuditLog;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.domain.entity.DrugSubstance;
import by.bsuir.medcheck.server.domain.entity.Interaction;
import by.bsuir.medcheck.server.domain.entity.InteractionSource;
import by.bsuir.medcheck.server.domain.entity.User;
import by.bsuir.medcheck.server.domain.entity.UserMedication;

import java.util.Comparator;
import java.util.List;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static UserProfileDto toUserProfileDto(User user, String displayName) {
        return new UserProfileDto(
                user.getId(),
                user.getLogin(),
                displayName,
                user.getRole().getCode(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }

    public static SubstanceDto toSubstanceDto(ActiveSubstance substance) {
        return new SubstanceDto(
                substance.getId(),
                substance.getInnName(),
                substance.getDescription()
        );
    }

    public static DrugSubstanceDto toDrugSubstanceDto(DrugSubstance ds) {
        return new DrugSubstanceDto(
                ds.getSubstance().getId(),
                ds.getSubstance().getInnName(),
                ds.getAmount(),
                ds.getUnit()
        );
    }

    public static DrugDto toDrugDto(Drug drug) {
        List<DrugSubstanceDto> substances = drug.getSubstances().stream()
                .map(DtoMapper::toDrugSubstanceDto)
                .sorted(Comparator.comparing(DrugSubstanceDto::innName))
                .toList();
        return new DrugDto(
                drug.getId(),
                drug.getBrandName(),
                drug.getDosageForm(),
                drug.getStrength(),
                drug.getDescription(),
                drug.getStatus(),
                substances
        );
    }

    public static UserMedicationDto toUserMedicationDto(UserMedication um) {
        return new UserMedicationDto(
                um.getId(),
                toDrugDto(um.getDrug()),
                um.getDosageText(),
                um.getInstructionsText(),
                um.getAddedAt()
        );
    }

    public static InteractionSourceDto toSourceDto(InteractionSource source) {
        return new InteractionSourceDto(
                source.getId(),
                source.getName(),
                source.getReferenceUrl(),
                source.getPublicationDate(),
                source.getAccessedAt(),
                source.getVersion()
        );
    }

    public static InteractionRuleDto toInteractionRuleDto(Interaction interaction) {
        List<InteractionSourceDto> sources = interaction.getSources().stream()
                .map(DtoMapper::toSourceDto)
                .sorted(Comparator.comparing(InteractionSourceDto::name))
                .toList();
        return new InteractionRuleDto(
                interaction.getId(),
                interaction.getSubstanceA().getId(),
                interaction.getSubstanceA().getInnName(),
                interaction.getSubstanceB().getId(),
                interaction.getSubstanceB().getInnName(),
                interaction.getSeverity(),
                interaction.getDescription(),
                interaction.getRecommendation(),
                interaction.getStatus(),
                sources
        );
    }

    public static AuditLogDto toAuditLogDto(AuditLog logEntry) {
        return new AuditLogDto(
                logEntry.getId(),
                logEntry.getActorUser() != null ? logEntry.getActorUser().getLogin() : "SYSTEM",
                logEntry.getAction(),
                logEntry.getEntityType(),
                logEntry.getEntityId(),
                logEntry.getCreatedAt(),
                logEntry.getDetails()
        );
    }
}