package by.bsuir.medcheck.server.service;

import by.bsuir.medcheck.common.dto.AuditLogDto;
import by.bsuir.medcheck.common.dto.DrugDto;
import by.bsuir.medcheck.common.dto.DrugSubstanceInputDto;
import by.bsuir.medcheck.common.dto.InteractionRuleDto;
import by.bsuir.medcheck.common.dto.InteractionSourceDto;
import by.bsuir.medcheck.common.dto.SaveDrugRequest;
import by.bsuir.medcheck.common.dto.SaveInteractionRequest;
import by.bsuir.medcheck.common.dto.SaveSourceRequest;
import by.bsuir.medcheck.common.dto.SaveSubstanceRequest;
import by.bsuir.medcheck.common.dto.SubstanceDto;
import by.bsuir.medcheck.common.exception.DuplicateEntityException;
import by.bsuir.medcheck.common.exception.EntityNotFoundException;
import by.bsuir.medcheck.common.exception.ValidationException;
import by.bsuir.medcheck.common.model.EntityStatus;
import by.bsuir.medcheck.server.domain.entity.ActiveSubstance;
import by.bsuir.medcheck.server.domain.entity.Drug;
import by.bsuir.medcheck.server.domain.entity.DrugSubstance;
import by.bsuir.medcheck.server.domain.entity.Interaction;
import by.bsuir.medcheck.server.domain.entity.InteractionSource;
import by.bsuir.medcheck.server.persistence.TransactionManager;
import by.bsuir.medcheck.server.repository.ActiveSubstanceRepository;
import by.bsuir.medcheck.server.repository.AuditLogRepository;
import by.bsuir.medcheck.server.repository.DrugRepository;
import by.bsuir.medcheck.server.repository.InteractionRepository;
import by.bsuir.medcheck.server.repository.InteractionSourceRepository;
import by.bsuir.medcheck.server.security.AuthorizationGuard;
import by.bsuir.medcheck.server.security.UserPrincipal;
import by.bsuir.medcheck.server.service.mapper.DtoMapper;
import by.bsuir.medcheck.server.validation.InputValidator;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class AdminService {

    private final TransactionManager txManager;
    private final ActiveSubstanceRepository substanceRepository;
    private final DrugRepository drugRepository;
    private final InteractionRepository interactionRepository;
    private final InteractionSourceRepository sourceRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;

    public AdminService(
            TransactionManager txManager,
            ActiveSubstanceRepository substanceRepository,
            DrugRepository drugRepository,
            InteractionRepository interactionRepository,
            InteractionSourceRepository sourceRepository,
            AuditLogRepository auditLogRepository,
            AuditService auditService) {
        this.txManager = Objects.requireNonNull(txManager);
        this.substanceRepository = Objects.requireNonNull(substanceRepository);
        this.drugRepository = Objects.requireNonNull(drugRepository);
        this.interactionRepository = Objects.requireNonNull(interactionRepository);
        this.sourceRepository = Objects.requireNonNull(sourceRepository);
        this.auditLogRepository = Objects.requireNonNull(auditLogRepository);
        this.auditService = Objects.requireNonNull(auditService);
    }

    public List<SubstanceDto> listSubstances(UserPrincipal actor, String query) {
        AuthorizationGuard.requireAdmin(actor);
        return txManager.inReadOnlyTransaction(() ->
                substanceRepository.searchByInn(query).stream()
                        .map(DtoMapper::toSubstanceDto)
                        .toList()
        );
    }

    public SubstanceDto saveSubstance(UserPrincipal actor, SaveSubstanceRequest request) {
        AuthorizationGuard.requireAdmin(actor);
        InputValidator.requireNonNull(request, "request");
        String innName = InputValidator.requireLength(request.innName(), "innName", 2, 200);
        String description = InputValidator.trimToNull(request.description());

        return txManager.inTransaction(() -> {
            ActiveSubstance substance;
            boolean isNew = request.id() == null;
            if (isNew) {
                substanceRepository.findByInnNameIgnoreCase(innName).ifPresent(existing -> {
                    throw new DuplicateEntityException("МНН '" + innName + "' уже существует");
                });
                substance = new ActiveSubstance();
            } else {
                substance = substanceRepository.findById(request.id())
                        .orElseThrow(() -> new EntityNotFoundException("МНН не найдено: id=" + request.id()));
                substanceRepository.findByInnNameIgnoreCase(innName)
                        .filter(existing -> !existing.getId().equals(substance.getId()))
                        .ifPresent(existing -> {
                            throw new DuplicateEntityException("МНН '" + innName + "' уже занято другим веществом");
                        });
            }
            substance.setInnName(innName);
            substance.setDescription(description);

            ActiveSubstance saved = isNew ? substanceRepository.save(substance) : substanceRepository.update(substance);
            auditService.log(
                    actor.userId(),
                    isNew ? "ADMIN_CREATE_SUBSTANCE" : "ADMIN_UPDATE_SUBSTANCE",
                    "ACTIVE_SUBSTANCE",
                    saved.getId(),
                    "INN=" + saved.getInnName()
            );
            return DtoMapper.toSubstanceDto(saved);
        });
    }

    public List<DrugDto> listAllDrugs(UserPrincipal actor) {
        AuthorizationGuard.requireAdmin(actor);
        return txManager.inReadOnlyTransaction(() ->
                drugRepository.findAllWithSubstances().stream()
                        .map(DtoMapper::toDrugDto)
                        .toList()
        );
    }

    public DrugDto saveDrug(UserPrincipal actor, SaveDrugRequest request) {
        AuthorizationGuard.requireAdmin(actor);
        InputValidator.requireNonNull(request, "request");
        String brandName = InputValidator.requireLength(request.brandName(), "brandName", 2, 200);
        String dosageForm = InputValidator.requireLength(request.dosageForm(), "dosageForm", 2, 100);
        String strength = InputValidator.requireLength(request.strength(), "strength", 1, 100);
        String description = InputValidator.trimToNull(request.description());
        EntityStatus status = request.status() != null ? request.status() : EntityStatus.ACTIVE;

        return txManager.inTransaction(() -> {
            boolean isNew = request.id() == null;
            Drug drug;
            if (isNew) {
                drug = new Drug();
            } else {
                drug = drugRepository.findByIdWithSubstances(request.id())
                        .orElseThrow(() -> new EntityNotFoundException("Препарат не найден: id=" + request.id()));
            }
            drug.setBrandName(brandName);
            drug.setDosageForm(dosageForm);
            drug.setStrength(strength);
            drug.setDescription(description);
            drug.setStatus(status);

            if (isNew) {
                drugRepository.save(drug);
            }

            Set<DrugSubstance> links = new LinkedHashSet<>();
            if (request.substances() != null) {
                for (DrugSubstanceInputDto item : request.substances()) {
                    Long subId = InputValidator.requirePositiveId(item.substanceId(), "substanceId");
                    ActiveSubstance substance = substanceRepository.findById(subId)
                            .orElseThrow(() -> new EntityNotFoundException("МНН не найдено: id=" + subId));
                    links.add(new DrugSubstance(drug, substance, item.amount(), InputValidator.trimToNull(item.unit())));
                }
            }
            drug.clearAndAddSubstances(links);
            Drug saved = drugRepository.update(drug);

            auditService.log(
                    actor.userId(),
                    isNew ? "ADMIN_CREATE_DRUG" : "ADMIN_UPDATE_DRUG",
                    "DRUG",
                    saved.getId(),
                    "brandName=" + saved.getBrandName() + ", status=" + saved.getStatus()
            );
            return DtoMapper.toDrugDto(saved);
        });
    }

    public List<InteractionSourceDto> listSources(UserPrincipal actor) {
        AuthorizationGuard.requireAdmin(actor);
        return txManager.inReadOnlyTransaction(() ->
                sourceRepository.findAll().stream()
                        .map(DtoMapper::toSourceDto)
                        .toList()
        );
    }

    public InteractionSourceDto saveSource(UserPrincipal actor, SaveSourceRequest request) {
        AuthorizationGuard.requireAdmin(actor);
        InputValidator.requireNonNull(request, "request");
        String name = InputValidator.requireLength(request.name(), "name", 2, 255);
        String version = InputValidator.requireLength(request.version(), "version", 1, 64);

        return txManager.inTransaction(() -> {
            boolean isNew = request.id() == null;
            InteractionSource source;
            if (isNew) {
                sourceRepository.findByNameIgnoreCase(name).ifPresent(existing -> {
                    throw new DuplicateEntityException("Источник '" + name + "' уже существует");
                });
                source = new InteractionSource();
            } else {
                source = sourceRepository.findById(request.id())
                        .orElseThrow(() -> new EntityNotFoundException("Источник не найден: id=" + request.id()));
                sourceRepository.findByNameIgnoreCase(name)
                        .filter(existing -> !existing.getId().equals(source.getId()))
                        .ifPresent(existing -> {
                            throw new DuplicateEntityException("Источник с таким названием уже существует");
                        });
            }

            source.setName(name);
            source.setReferenceUrl(InputValidator.trimToNull(request.referenceUrl()));
            source.setPublicationDate(request.publicationDate());
            source.setAccessedAt(Instant.now());
            source.setVersion(version);

            InteractionSource saved = isNew ? sourceRepository.save(source) : sourceRepository.update(source);
            auditService.log(
                    actor.userId(),
                    isNew ? "ADMIN_CREATE_SOURCE" : "ADMIN_UPDATE_SOURCE",
                    "INTERACTION_SOURCE",
                    saved.getId(),
                    "name=" + saved.getName()
            );
            return DtoMapper.toSourceDto(saved);
        });
    }

    public List<InteractionRuleDto> listInteractions(UserPrincipal actor) {
        AuthorizationGuard.requireAdmin(actor);
        return txManager.inReadOnlyTransaction(() ->
                interactionRepository.findAllWithDetails().stream()
                        .map(DtoMapper::toInteractionRuleDto)
                        .toList()
        );
    }

    public InteractionRuleDto saveInteraction(UserPrincipal actor, SaveInteractionRequest request) {
        AuthorizationGuard.requireAdmin(actor);
        InputValidator.requireNonNull(request, "request");
        Long id1 = InputValidator.requirePositiveId(request.substanceAId(), "substanceAId");
        Long id2 = InputValidator.requirePositiveId(request.substanceBId(), "substanceBId");
        if (id1.equals(id2)) {
            throw new ValidationException("Нельзя создать правило взаимодействия вещества с самим собой");
        }
        InputValidator.requireNonNull(request.severity(), "severity");
        String description = InputValidator.requireNonBlank(request.description(), "description");
        String recommendation = InputValidator.requireNonBlank(request.recommendation(), "recommendation");
        EntityStatus status = request.status() != null ? request.status() : EntityStatus.ACTIVE;

        long canonicalAId = Math.min(id1, id2);
        long canonicalBId = Math.max(id1, id2);

        return txManager.inTransaction(() -> {
            ActiveSubstance substanceA = substanceRepository.findById(canonicalAId)
                    .orElseThrow(() -> new EntityNotFoundException("МНН не найдено: id=" + canonicalAId));
            ActiveSubstance substanceB = substanceRepository.findById(canonicalBId)
                    .orElseThrow(() -> new EntityNotFoundException("МНН не найдено: id=" + canonicalBId));

            boolean isNew = request.id() == null;
            Interaction rule;
            if (isNew) {
                interactionRepository.findByCanonicalPair(canonicalAId, canonicalBId).ifPresent(existing -> {
                    throw new DuplicateEntityException("Правило для данной пары МНН уже существует (id=" + existing.getId() + ")");
                });
                rule = new Interaction();
            } else {
                rule = interactionRepository.findByIdWithDetails(request.id())
                        .orElseThrow(() -> new EntityNotFoundException("Правило не найдено: id=" + request.id()));
                interactionRepository.findByCanonicalPair(canonicalAId, canonicalBId)
                        .filter(existing -> !existing.getId().equals(rule.getId()))
                        .ifPresent(existing -> {
                            throw new DuplicateEntityException("Правило для данной пары МНН уже существует (id=" + existing.getId() + ")");
                        });
            }

            rule.setSubstanceA(substanceA);
            rule.setSubstanceB(substanceB);
            rule.setSeverity(request.severity());
            rule.setDescription(description);
            rule.setRecommendation(recommendation);
            rule.setStatus(status);

            Set<InteractionSource> sources = new LinkedHashSet<>();
            if (request.sourceIds() != null) {
                for (Long sourceId : request.sourceIds()) {
                    Long validSourceId = InputValidator.requirePositiveId(sourceId, "sourceId");
                    InteractionSource source = sourceRepository.findById(validSourceId)
                            .orElseThrow(() -> new EntityNotFoundException("Источник не найден: id=" + validSourceId));
                    sources.add(source);
                }
            }
            rule.setSources(sources);

            Interaction saved = isNew ? interactionRepository.save(rule) : interactionRepository.update(rule);
            auditService.log(
                    actor.userId(),
                    isNew ? "ADMIN_CREATE_INTERACTION" : "ADMIN_UPDATE_INTERACTION",
                    "INTERACTION",
                    saved.getId(),
                    substanceA.getInnName() + " + " + substanceB.getInnName() + " -> " + saved.getSeverity()
            );
            return DtoMapper.toInteractionRuleDto(saved);
        });
    }

    public InteractionRuleDto deactivateInteraction(UserPrincipal actor, Long interactionId) {
        AuthorizationGuard.requireAdmin(actor);
        InputValidator.requirePositiveId(interactionId, "interactionId");

        return txManager.inTransaction(() -> {
            Interaction rule = interactionRepository.findByIdWithDetails(interactionId)
                    .orElseThrow(() -> new EntityNotFoundException("Правило не найдено: id=" + interactionId));
            rule.setStatus(EntityStatus.INACTIVE);
            Interaction saved = interactionRepository.update(rule);

            auditService.log(
                    actor.userId(),
                    "ADMIN_DEACTIVATE_INTERACTION",
                    "INTERACTION",
                    saved.getId(),
                    "Deactivated rule for " + saved.getSubstanceA().getInnName()
                            + " + " + saved.getSubstanceB().getInnName()
            );
            return DtoMapper.toInteractionRuleDto(saved);
        });
    }

    public List<AuditLogDto> getAuditLog(UserPrincipal actor, int limit) {
        AuthorizationGuard.requireAdmin(actor);
        return txManager.inReadOnlyTransaction(() ->
                auditLogRepository.findRecent(limit).stream()
                        .map(DtoMapper::toAuditLogDto)
                        .toList()
        );
    }
}