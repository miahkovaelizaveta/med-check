package by.bsuir.medcheck.server.handler;

import by.bsuir.medcheck.common.protocol.ProtocolRequest;
import by.bsuir.medcheck.server.security.UserPrincipal;

@FunctionalInterface
public interface CommandHandler {

    Object handle(ProtocolRequest request, UserPrincipal principal);
}