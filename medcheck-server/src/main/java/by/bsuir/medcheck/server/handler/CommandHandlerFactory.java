package by.bsuir.medcheck.server.handler;

import by.bsuir.medcheck.common.dto.AddUserMedicationRequest;
import by.bsuir.medcheck.common.dto.ChangePasswordRequest;
import by.bsuir.medcheck.common.dto.CheckDrugRequest;
import by.bsuir.medcheck.common.dto.IdRequest;
import by.bsuir.medcheck.common.dto.LoginRequest;
import by.bsuir.medcheck.common.dto.PingResponse;
import by.bsuir.medcheck.common.dto.RegisterRequest;
import by.bsuir.medcheck.common.dto.SaveDrugRequest;
import by.bsuir.medcheck.common.dto.SaveInteractionRequest;
import by.bsuir.medcheck.common.dto.SaveSourceRequest;
import by.bsuir.medcheck.common.dto.SaveSubstanceRequest;
import by.bsuir.medcheck.common.dto.SearchRequest;
import by.bsuir.medcheck.common.dto.UpdateProfileRequest;
import by.bsuir.medcheck.common.exception.ProtocolException;
import by.bsuir.medcheck.common.exception.ValidationException;
import by.bsuir.medcheck.common.protocol.CommandType;
import by.bsuir.medcheck.common.protocol.ProtocolRequest;
import by.bsuir.medcheck.server.security.AuthorizationGuard;
import by.bsuir.medcheck.server.service.AdminService;
import by.bsuir.medcheck.server.service.CheckHistoryService;
import by.bsuir.medcheck.server.service.DrugCatalogService;
import by.bsuir.medcheck.server.service.InteractionAnalysisService;
import by.bsuir.medcheck.server.service.UserMedicationService;
import by.bsuir.medcheck.server.service.UserService;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Паттерн Factory Method: создаёт и регистрирует маршруты обработчиков команд
 * для всех высокоуровневых сценариев системы.
 */
public class CommandHandlerFactory {

    private final Map<CommandType, CommandHandler> handlers = new EnumMap<>(CommandType.class);

    public CommandHandlerFactory(
            String catalogVersion,
            UserService userService,
            DrugCatalogService drugCatalogService,
            UserMedicationService userMedicationService,
            InteractionAnalysisService interactionAnalysisService,
            CheckHistoryService checkHistoryService,
            AdminService adminService) {
        Objects.requireNonNull(catalogVersion);
        Objects.requireNonNull(userService);
        Objects.requireNonNull(drugCatalogService);
        Objects.requireNonNull(userMedicationService);
        Objects.requireNonNull(interactionAnalysisService);
        Objects.requireNonNull(checkHistoryService);
        Objects.requireNonNull(adminService);

        registerPublicHandlers(catalogVersion, userService);
        registerUserHandlers(userService, drugCatalogService, userMedicationService,
                interactionAnalysisService, checkHistoryService);
        registerAdminHandlers(adminService);
        verifyAllCommandsRegistered();
    }

    private void registerPublicHandlers(String catalogVersion, UserService userService) {
        handlers.put(CommandType.PING, (req, principal) ->
                new PingResponse("OK", catalogVersion, Instant.now()));

        handlers.put(CommandType.REGISTER, (req, principal) ->
                userService.register(requirePayload(req, RegisterRequest.class)));

        handlers.put(CommandType.LOGIN, (req, principal) ->
                userService.login(requirePayload(req, LoginRequest.class)));

        handlers.put(CommandType.LOGOUT, (req, principal) -> {
            userService.logout(req.getAuthToken());
            return "OK";
        });
    }

    private void registerUserHandlers(
            UserService userService,
            DrugCatalogService drugCatalogService,
            UserMedicationService userMedicationService,
            InteractionAnalysisService interactionAnalysisService,
            CheckHistoryService checkHistoryService) {

        handlers.put(CommandType.GET_PROFILE, authenticated((req, principal) ->
                userService.getProfile(principal.userId())));

        handlers.put(CommandType.UPDATE_PROFILE, authenticated((req, principal) ->
                userService.updateProfile(principal.userId(), requirePayload(req, UpdateProfileRequest.class))));

        handlers.put(CommandType.CHANGE_PASSWORD, authenticated((req, principal) -> {
            userService.changePassword(principal.userId(), requirePayload(req, ChangePasswordRequest.class));
            return "OK";
        }));

        handlers.put(CommandType.SEARCH_DRUGS, authenticated((req, principal) -> {
            SearchRequest search = optionalPayload(req, SearchRequest.class);
            return drugCatalogService.searchActiveDrugs(search != null ? search.query() : "");
        }));

        handlers.put(CommandType.GET_DRUG_DETAILS, authenticated((req, principal) ->
                drugCatalogService.getDrugDetails(requirePayload(req, IdRequest.class).id())));

        handlers.put(CommandType.GET_USER_MEDICATIONS, authenticated((req, principal) ->
                userMedicationService.getUserMedications(principal.userId())));

        handlers.put(CommandType.ADD_USER_MEDICATION, authenticated((req, principal) ->
                userMedicationService.addMedication(principal.userId(), requirePayload(req, AddUserMedicationRequest.class))));

        handlers.put(CommandType.REMOVE_USER_MEDICATION, authenticated((req, principal) -> {
            userMedicationService.removeMedication(principal.userId(), requirePayload(req, IdRequest.class).id());
            return "OK";
        }));

        handlers.put(CommandType.CHECK_DRUG_INTERACTION, authenticated((req, principal) ->
                interactionAnalysisService.checkNewDrug(principal.userId(), requirePayload(req, CheckDrugRequest.class).newDrugId())));

        handlers.put(CommandType.GET_CHECK_HISTORY, authenticated((req, principal) ->
                checkHistoryService.getHistory(principal.userId())));

        handlers.put(CommandType.GET_CHECK_DETAILS, authenticated((req, principal) ->
                checkHistoryService.getCheckDetails(principal.userId(), requirePayload(req, IdRequest.class).id())));
    }

    private void registerAdminHandlers(AdminService adminService) {
        handlers.put(CommandType.ADMIN_LIST_SUBSTANCES, adminOnly((req, principal) -> {
            SearchRequest search = optionalPayload(req, SearchRequest.class);
            return adminService.listSubstances(principal, search != null ? search.query() : "");
        }));

        handlers.put(CommandType.ADMIN_SAVE_SUBSTANCE, adminOnly((req, principal) ->
                adminService.saveSubstance(principal, requirePayload(req, SaveSubstanceRequest.class))));

        handlers.put(CommandType.ADMIN_LIST_DRUGS, adminOnly((req, principal) ->
                adminService.listAllDrugs(principal)));

        handlers.put(CommandType.ADMIN_SAVE_DRUG, adminOnly((req, principal) ->
                adminService.saveDrug(principal, requirePayload(req, SaveDrugRequest.class))));

        handlers.put(CommandType.ADMIN_LIST_INTERACTIONS, adminOnly((req, principal) ->
                adminService.listInteractions(principal)));

        handlers.put(CommandType.ADMIN_SAVE_INTERACTION, adminOnly((req, principal) ->
                adminService.saveInteraction(principal, requirePayload(req, SaveInteractionRequest.class))));

        handlers.put(CommandType.ADMIN_DEACTIVATE_INTERACTION, adminOnly((req, principal) ->
                adminService.deactivateInteraction(principal, requirePayload(req, IdRequest.class).id())));

        handlers.put(CommandType.ADMIN_LIST_SOURCES, adminOnly((req, principal) ->
                adminService.listSources(principal)));

        handlers.put(CommandType.ADMIN_SAVE_SOURCE, adminOnly((req, principal) ->
                adminService.saveSource(principal, requirePayload(req, SaveSourceRequest.class))));

        handlers.put(CommandType.ADMIN_GET_AUDIT_LOG, adminOnly((req, principal) ->
                adminService.getAuditLog(principal, 100)));
    }

    public CommandHandler getHandler(CommandType commandType) {
        if (commandType == null) {
            throw new ProtocolException("CommandType must not be null");
        }
        CommandHandler handler = handlers.get(commandType);
        if (handler == null) {
            throw new ProtocolException("Unsupported command: " + commandType);
        }
        return handler;
    }

    private static CommandHandler authenticated(CommandHandler delegate) {
        return (req, principal) -> delegate.handle(req, AuthorizationGuard.requireAuthenticated(principal));
    }

    private static CommandHandler adminOnly(CommandHandler delegate) {
        return (req, principal) -> delegate.handle(req, AuthorizationGuard.requireAdmin(principal));
    }

    private static <T> T requirePayload(ProtocolRequest request, Class<T> payloadType) {
        T payload = request.payloadAs(payloadType);
        if (payload == null) {
            throw new ValidationException("Тело запроса (" + payloadType.getSimpleName() + ") не должно быть пустым");
        }
        return payload;
    }

    private static <T> T optionalPayload(ProtocolRequest request, Class<T> payloadType) {
        return request.payloadAs(payloadType);
    }

    private void verifyAllCommandsRegistered() {
        for (CommandType type : CommandType.values()) {
            if (!handlers.containsKey(type)) {
                throw new IllegalStateException("Missing handler registration for command: " + type);
            }
        }
    }
}