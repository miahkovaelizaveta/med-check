package by.bsuir.medcheck.server.handler;

import by.bsuir.medcheck.common.dto.ErrorResponse;
import by.bsuir.medcheck.common.exception.AppException;
import by.bsuir.medcheck.common.exception.ErrorCode;
import by.bsuir.medcheck.common.protocol.ProtocolRequest;
import by.bsuir.medcheck.common.protocol.ProtocolResponse;
import by.bsuir.medcheck.server.security.TokenSessionService;
import by.bsuir.medcheck.server.security.UserPrincipal;
import jakarta.persistence.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public class RequestDispatcher {

    private static final Logger log = LoggerFactory.getLogger(RequestDispatcher.class);

    private final CommandHandlerFactory handlerFactory;
    private final TokenSessionService tokenSessionService;

    public RequestDispatcher(CommandHandlerFactory handlerFactory, TokenSessionService tokenSessionService) {
        this.handlerFactory = Objects.requireNonNull(handlerFactory);
        this.tokenSessionService = Objects.requireNonNull(tokenSessionService);
    }

    public ProtocolResponse<Object> dispatch(ProtocolRequest request) {
        if (request == null) {
            return ProtocolResponse.fail(
                    "unknown",
                    ErrorResponse.of(ErrorCode.PROTOCOL_ERROR, "Получен пустой запрос")
            );
        }

        String requestId = request.getRequestId();
        try {
            UserPrincipal principal = tokenSessionService.resolve(request.getAuthToken()).orElse(null);
            CommandHandler handler = handlerFactory.getHandler(request.getCommand());
            Object result = handler.handle(request, principal);
            log.debug("Handled command={} requestId={} userId={}",
                    request.getCommand(), requestId, principal != null ? principal.userId() : "anonymous");
            return ProtocolResponse.ok(requestId, result);
        } catch (AppException e) {
            log.warn("Application error for command={} requestId={}: [{}] {}",
                    request.getCommand(), requestId, e.getErrorCode(), e.getMessage());
            return ProtocolResponse.fail(requestId, ErrorResponse.of(e.getErrorCode(), e.getMessage()));
        } catch (PersistenceException e) {
            log.error("Database error while handling command={} requestId={}",
                    request.getCommand(), requestId, e);
            return ProtocolResponse.fail(
                    requestId,
                    ErrorResponse.of(ErrorCode.DATABASE_ERROR, "Ошибка базы данных при обработке запроса")
            );
        } catch (Exception e) {
            log.error("Unexpected server error while handling command={} requestId={}",
                    request.getCommand(), requestId, e);
            return ProtocolResponse.fail(
                    requestId,
                    ErrorResponse.of(ErrorCode.INTERNAL_ERROR, "Внутренняя ошибка сервера")
            );
        }
    }
}
